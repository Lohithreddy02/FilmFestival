package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmEntry;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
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
public class FilmEntryService {

    private final FilmEntryRepository entryRepo;
    private final FilmmakerProfileRepository profileRepo;

    public FilmEntryService(FilmEntryRepository entryRepo, FilmmakerProfileRepository profileRepo) {
        this.entryRepo = entryRepo;
        this.profileRepo = profileRepo;
    }

    @Transactional
    public FilmEntryResponse create(FilmEntryCreateRequest req) {
        FilmmakerProfile owner = requireOwner(req.ownerId());
        FilmEntry entity = new FilmEntry(
                requireText(req.title(), "Title must not be blank"),
                requireText(req.synopsis(), "Synopsis must not be blank"),
                normalizeTagSet(req.tags()),
                owner
        );
        return toDto(entryRepo.save(entity));
    }

    @Transactional(readOnly = true)
    public List<FilmEntryResponse> findAll() {
        return entryRepo.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public FilmEntryResponse findById(Long id) {
        return toDto(requireEntry(id));
    }

    @Transactional
    public FilmEntryResponse replace(Long id, FilmEntryReplaceRequest req) {
        FilmEntry existing = requireEntry(id);
        FilmmakerProfile owner = requireOwner(req.ownerId());

        existing.setTitle(requireText(req.title(), "Title must not be blank"));
        existing.setSynopsis(requireText(req.synopsis(), "Synopsis must not be blank"));
        existing.setTags(normalizeTagSet(req.tags()));
        existing.setOwner(owner);

        return toDto(entryRepo.save(existing));
    }

    @Transactional
    public FilmEntryResponse patch(Long id, FilmEntryPatchRequest req) {
        FilmEntry existing = requireEntry(id);

        if (req.title() != null) {
            existing.setTitle(requireText(req.title(), "Title must not be blank"));
        }
        if (req.synopsis() != null) {
            existing.setSynopsis(requireText(req.synopsis(), "Synopsis must not be blank"));
        }
        if (req.tags() != null) {
            existing.setTags(normalizeTagSet(req.tags()));
        }
        if (req.ownerId() != null) {
            existing.setOwner(requireOwner(req.ownerId()));
        }

        return toDto(entryRepo.save(existing));
    }

    @Transactional(readOnly = true)
    public List<FilmEntryResponse> searchByTag(String tag) {
        String queryTag = requireText(tag, "Search tag must not be blank");
        return entryRepo.findDistinctByTag(queryTag).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FilmEntryResponse> findByOwnerId(Long ownerId) {
        requireOwner(ownerId);
        return entryRepo.findByOwner_Id(ownerId).stream()
                .map(this::toDto)
                .toList();
    }

    private FilmEntry requireEntry(Long id) {
        return entryRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No film entry exists for id " + id
                ));
    }

    private FilmmakerProfile requireOwner(Long ownerId) {
        if (ownerId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Owner ID is required");
        }
        return profileRepo.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No filmmaker profile exists for owner id " + ownerId
                ));
    }

    private String requireText(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        return value.trim();
    }

    private Set<String> normalizeTagSet(List<String> input) {
        if (input == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tags list is required");
        }
        Map<String, String> unique = new LinkedHashMap<>();
        for (String item : input) {
            String trimmed = requireText(item, "Each tag must be non-blank");
            unique.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
        }
        return new LinkedHashSet<>(unique.values());
    }

    private FilmEntryResponse toDto(FilmEntry entry) {
        return new FilmEntryResponse(
                entry.getId(),
                entry.getTitle(),
                entry.getSynopsis(),
                new ArrayList<>(entry.getTags()),
                entry.getOwner().getId()
        );
    }
}
