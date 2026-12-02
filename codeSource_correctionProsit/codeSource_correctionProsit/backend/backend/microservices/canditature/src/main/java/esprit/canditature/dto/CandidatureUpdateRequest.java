package esprit.canditature.dto;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Corps de PUT /mic3/candidature/applications/{id} pour modifier la motivation ou la date. */
public record CandidatureUpdateRequest(
        @Size(max = 2000, message = "motivation must be at most 2000 characters") String motivation,
        LocalDate applicationDate
) {
}
