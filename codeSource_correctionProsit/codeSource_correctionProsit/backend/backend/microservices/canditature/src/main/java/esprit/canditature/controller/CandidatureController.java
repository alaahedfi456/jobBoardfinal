package esprit.canditature.controller;

import esprit.canditature.dto.Candidate;
import esprit.canditature.dto.CandidatureRequest;
import esprit.canditature.dto.CandidatureResponse;
import esprit.canditature.dto.CandidatureUpdateRequest;
import esprit.canditature.service.ApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping({"/mic3/candidature", "/candidature"})
@Tag(name = "Candidatures", description = "Manage job applications using OpenFeign (CANDIDAT & JOB)")
public class CandidatureController {

    private final ApplicationService applicationService;

    public CandidatureController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping("/candidat/{id}")
    @Operation(summary = "Demo endpoint: fetch a candidate by id via OpenFeign")
    @ApiResponse(responseCode = "200", description = "Candidate found")
    @ApiResponse(responseCode = "404", description = "Candidate not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "CANDIDAT service unavailable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public Candidate getCandidat(@Parameter(description = "Candidate id", example = "1") @PathVariable Long id) {
        return applicationService.getCandidate(id);
    }

    @GetMapping("/applications")
    @Operation(summary = "List applications", description = "Optional filters by candidateId and/or jobId")
    @ApiResponse(responseCode = "200", description = "List of applications")
    public List<CandidatureResponse> findAll(
            @Parameter(description = "Filter by candidate id") @RequestParam(required = false) Long candidateId,
            @Parameter(description = "Filter by job id") @RequestParam(required = false) Long jobId) {
        return applicationService.findAll(candidateId, jobId);
    }

    @GetMapping("/applications/{id}")
    @Operation(summary = "Get an application enriched with candidate and job details")
    @ApiResponse(responseCode = "200", description = "Application found")
    @ApiResponse(responseCode = "404", description = "Application, candidate, or job not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "Upstream service unavailable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public CandidatureResponse findById(@Parameter(description = "Application id", example = "1") @PathVariable Long id) {
        return applicationService.findById(id);
    }

    @PostMapping({"/applications", ""})
    @Operation(summary = "Apply to a job", description = "Validates candidate, job availability, uniqueness, and application date")
    @ApiResponse(responseCode = "201", description = "Application created")
    @ApiResponse(responseCode = "400", description = "Invalid input or future application date",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Candidate or job not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Job unavailable or duplicate application",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "Upstream service unavailable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<CandidatureResponse> create(@Valid @RequestBody CandidatureRequest request) {
        CandidatureResponse created = applicationService.create(request);
        ServletUriComponentsBuilder builder = ServletUriComponentsBuilder.fromCurrentRequest();
        String currentPath = builder.build().getPath();
        URI location = (currentPath != null && currentPath.endsWith("/applications")
                ? builder.path("/{id}")
                : builder.path("/applications/{id}"))
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/applications/{id}")
    @Operation(summary = "Update motivation or application date")
    @ApiResponse(responseCode = "200", description = "Application updated")
    @ApiResponse(responseCode = "400", description = "Invalid input or future application date",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Application not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public CandidatureResponse update(@Parameter(description = "Application id", example = "1") @PathVariable Long id,
                                      @Valid @RequestBody CandidatureUpdateRequest request) {
        return applicationService.update(id, request);
    }

    @DeleteMapping("/applications/{id}")
    @Operation(summary = "Withdraw/delete an application")
    @ApiResponse(responseCode = "204", description = "Application deleted")
    @ApiResponse(responseCode = "404", description = "Application not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> delete(@Parameter(description = "Application id", example = "1") @PathVariable Long id) {
        applicationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
