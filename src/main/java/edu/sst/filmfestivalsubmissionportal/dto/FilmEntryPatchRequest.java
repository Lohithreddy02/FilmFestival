package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

/**
 * Partial update DTO for FilmEntry.
 * Omitted or explicit null fields are ignored and preserve the existing value.
 */
public record FilmEntryPatchRequest(
        String title,
        String synopsis,
        List<@NotBlank(message = "Tags must not contain blank values") String> tags,
        Long ownerId
) {
}
