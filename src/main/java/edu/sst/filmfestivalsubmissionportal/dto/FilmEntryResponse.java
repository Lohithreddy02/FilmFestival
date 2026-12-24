package edu.sst.filmfestivalsubmissionportal.dto;

import java.util.List;

public record FilmEntryResponse(
        Long id,
        String title,
        String synopsis,
        List<String> tags,
        Long ownerId
) {
}
