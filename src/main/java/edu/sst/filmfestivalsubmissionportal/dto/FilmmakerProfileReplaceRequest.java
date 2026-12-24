package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record FilmmakerProfileReplaceRequest(
        @NotBlank(message = "Name is required")
        String name,
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        String email,
        @NotBlank(message = "Bio is required")
        String bio,
        @NotNull(message = "Tags are required")
        List<@NotBlank(message = "Tags must not contain blank values") String> tags
) {
}
