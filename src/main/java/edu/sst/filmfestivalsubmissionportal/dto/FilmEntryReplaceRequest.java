package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record FilmEntryReplaceRequest(
        @NotBlank(message = "Title is required")
        String title,
        @NotBlank(message = "Synopsis is required")
        String synopsis,
        @NotNull(message = "Tags are required")
        List<@NotBlank(message = "Tags must not contain blank values") String> tags,
        @NotNull(message = "Owner ID is required")
        Long ownerId
) {
}
