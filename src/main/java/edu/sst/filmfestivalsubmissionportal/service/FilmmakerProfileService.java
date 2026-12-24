package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class FilmmakerProfileService {

    private final FilmmakerProfileRepository profileRepo;

    public FilmmakerProfileService(FilmmakerProfileRepository profileRepo) {
        this.profileRepo = profileRepo;
    }

    @Transactional
    public FilmmakerProfileResponse create(FilmmakerProfileCreateRequest req) {
        String normalizedMail = cleanEmail(req.email());
        assertEmailAvailable(normalizedMail, null);

        FilmmakerProfile entity = new FilmmakerProfile(
                requireNonBlank(req.name(), "Filmmaker name must not be blank"),
                normalizedMail,
                requireNonBlank(req.bio(), "Bio must not be blank"),
                cleanTags(req.tags())
        );
        return toDto(profileRepo.save(entity));
    }

    @Transactional(readOnly = true)
    public List<FilmmakerProfileResponse> findAll() {
        return profileRepo.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public FilmmakerProfileResponse findById(Long id) {
        return toDto(loadOrThrow(id));
    }

    @Transactional
    public FilmmakerProfileResponse replace(Long id, FilmmakerProfileReplaceRequest req) {
        FilmmakerProfile existing = loadOrThrow(id);
        String normalizedMail = cleanEmail(req.email());
        assertEmailAvailable(normalizedMail, existing.getId());

        existing.setName(requireNonBlank(req.name(), "Filmmaker name must not be blank"));
        existing.setEmail(normalizedMail);
        existing.setBio(requireNonBlank(req.bio(), "Bio must not be blank"));
        existing.setTags(cleanTags(req.tags()));

        return toDto(profileRepo.save(existing));
    }

    @Transactional
    public FilmmakerProfileResponse patch(Long id, FilmmakerProfilePatchRequest req) {
        FilmmakerProfile existing = loadOrThrow(id);

        if (req.name() != null) {
            existing.setName(requireNonBlank(req.name(), "Filmmaker name must not be blank"));
        }
        if (req.email() != null) {
            String normalizedMail = cleanEmail(req.email());
            assertEmailAvailable(normalizedMail, existing.getId());
            existing.setEmail(normalizedMail);
        }
        if (req.bio() != null) {
            existing.setBio(requireNonBlank(req.bio(), "Bio must not be blank"));
        }
        if (req.tags() != null) {
            existing.setTags(cleanTags(req.tags()));
        }

        return toDto(profileRepo.save(existing));
    }

    @Transactional(readOnly = true)
    public List<FilmmakerProfileResponse> searchByTag(String tag) {
        String queryTag = requireNonBlank(tag, "Search tag must not be blank");
        return profileRepo.findDistinctByTag(queryTag).stream()
                .map(this::toDto)
                .toList();
    }

    private FilmmakerProfile loadOrThrow(Long id) {
        return profileRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No filmmaker profile exists for id " + id
                ));
    }

    private void assertEmailAvailable(String normalizedMail, Long currentId) {
        profileRepo.findByEmailIgnoreCase(normalizedMail).ifPresent(found -> {
            if (currentId == null || !found.getId().equals(currentId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A filmmaker profile already uses email " + normalizedMail
                );
            }
        });
    }

    private String cleanEmail(String raw) {
        String trimmed = requireNonBlank(raw, "Email must not be blank");
        int at = trimmed.indexOf('@');
        if (at <= 0 || at == trimmed.length() - 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email address is invalid");
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }

    private String requireNonBlank(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        return value.trim();
    }

    private Set<String> cleanTags(List<String> input) {
        if (input == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tags list is required");
        }
        Map<String, String> unique = new LinkedHashMap<>();
        for (String item : input) {
            String trimmed = requireNonBlank(item, "Each tag must be non-blank");
            unique.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
        }
        return new LinkedHashSet<>(unique.values());
    }

    private FilmmakerProfileResponse toDto(FilmmakerProfile p) {
        return new FilmmakerProfileResponse(
                p.getId(),
                p.getName(),
                p.getEmail(),
                p.getBio(),
                new ArrayList<>(p.getTags())
        );
    }
}
