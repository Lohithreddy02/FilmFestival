package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

/**
 * Partial update DTO for FilmmakerProfile.
 * Omitted or explicit null fields are ignored and preserve the existing value.
 */
public record FilmmakerProfilePatchRequest(
        String name,
        @Email(message = "Email must be valid")
        String email,
        String bio,
        List<@NotBlank(message = "Tags must not contain blank values") String> tags
) {
}
