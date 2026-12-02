package esprit.canditature.service;

import esprit.canditature.dto.*;
import esprit.canditature.entity.Application;
import esprit.canditature.exception.BadRequestException;
import esprit.canditature.exception.ConflictException;
import esprit.canditature.exception.ResourceNotFoundException;
import esprit.canditature.feignClient.CandidatClient;
import esprit.canditature.feignClient.JobClient;
import esprit.canditature.repository.ApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final CandidatClient candidatClient;
    private final JobClient jobClient;

    public ApplicationService(ApplicationRepository applicationRepository,
                              CandidatClient candidatClient,
                              JobClient jobClient) {
        this.applicationRepository = applicationRepository;
        this.candidatClient = candidatClient;
        this.jobClient = jobClient;
    }

    /** Guided demo helper: fetches a candidate directly from CANDIDAT via OpenFeign. */
    @Transactional(readOnly = true)
    public Candidate getCandidate(Long candidateId) {
        return candidatClient.findById(candidateId);
    }

    /** Lists applications with optional candidateId/jobId filters, enriched via OpenFeign. */
    @Transactional(readOnly = true)
    public List<CandidatureResponse> findAll(Long candidateId, Long jobId) {
        List<Application> applications = applicationRepository.search(candidateId, jobId);
        if (applications.isEmpty()) {
            return List.of();
        }
        Map<Long, Candidate> candidateCache = new HashMap<>();
        Map<Long, JobResponse> jobCache = new HashMap<>();
        return applications.stream()
                .map(app -> new CandidatureResponse(
                        app.getId(),
                        app.getMotivation(),
                        app.getApplicationDate(),
                        candidateCache.computeIfAbsent(app.getCandidateId(), candidatClient::findById),
                        jobCache.computeIfAbsent(app.getJobId(), jobClient::findById)
                ))
                .toList();
    }

    /** Returns one enriched application using 2 OpenFeign calls (CANDIDAT + JOB). */
    @Transactional(readOnly = true)
    public CandidatureResponse findById(Long id) {
        Application application = getApplication(id);
        return enrich(application);
    }

    /** Applies business rules 1-5 before persisting an application. */
    public CandidatureResponse create(CandidatureRequest request) {
        LocalDate effectiveDate = request.applicationDate() != null
                ? request.applicationDate()
                : LocalDate.now();
        validateDateNotInFuture(effectiveDate);

        // Rule 1 & Rule 2: remote entities must exist (throws 404 or 503 if service unreachable)
        Candidate candidate = candidatClient.findById(request.candidateId());
        JobResponse job = jobClient.findById(request.jobId());

        // Rule 3: job must be open/available
        if (!Boolean.TRUE.equals(job.available())) {
            throw new ConflictException("Job " + job.id() + " is not available");
        }

        // Rule 4: candidate cannot apply twice to the same job
        if (applicationRepository.existsByCandidateIdAndJobId(request.candidateId(), request.jobId())) {
            throw new ConflictException("Candidate " + request.candidateId()
                    + " has already applied to job " + request.jobId());
        }

        Application saved = applicationRepository.save(new Application(
                request.candidateId(),
                request.jobId(),
                request.motivation().trim(),
                effectiveDate
        ));

        return new CandidatureResponse(
                saved.getId(),
                saved.getMotivation(),
                saved.getApplicationDate(),
                candidate,
                job
        );
    }

    /** Updates motivation and/or applicationDate for an existing application. */
    public CandidatureResponse update(Long id, CandidatureUpdateRequest request) {
        Application application = getApplication(id);

        if (request.motivation() == null && request.applicationDate() == null) {
            throw new BadRequestException("At least one of motivation or applicationDate must be provided");
        }
        if (request.motivation() != null) {
            if (request.motivation().isBlank()) {
                throw new BadRequestException("motivation cannot be blank");
            }
            application.setMotivation(request.motivation().trim());
        }
        if (request.applicationDate() != null) {
            validateDateNotInFuture(request.applicationDate());
            application.setApplicationDate(request.applicationDate());
        }

        Application saved = applicationRepository.saveAndFlush(application);
        return enrich(saved);
    }

    public void delete(Long id) {
        applicationRepository.delete(getApplication(id));
    }

    private Application getApplication(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application", id));
    }

    private CandidatureResponse enrich(Application application) {
        Candidate candidate = candidatClient.findById(application.getCandidateId());
        JobResponse job = jobClient.findById(application.getJobId());
        return new CandidatureResponse(
                application.getId(),
                application.getMotivation(),
                application.getApplicationDate(),
                candidate,
                job
        );
    }

    private void validateDateNotInFuture(LocalDate date) {
        if (date.isAfter(LocalDate.now())) {
            throw new BadRequestException("applicationDate cannot be in the future");
        }
    }
}
