package edu.sst.filmfestivalsubmissionportal.dto;

import java.util.List;

public record FilmmakerProfileResponse(
        Long id,
        String name,
        String email,
        String bio,
        List<String> tags
) {
}
