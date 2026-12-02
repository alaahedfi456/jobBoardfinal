package esprit.canditature.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Corps de POST /mic3/candidature/applications. applicationDate est facultative (date du jour par défaut). */
public record CandidatureRequest(
        @NotNull(message = "candidateId is required") Long candidateId,
        @NotNull(message = "jobId is required") Long jobId,
        @NotBlank(message = "motivation is required")
        @Size(max = 2000, message = "motivation must be at most 2000 characters") String motivation,
        LocalDate applicationDate
) {
}
