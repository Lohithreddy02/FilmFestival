package edu.sst.filmfestivalsubmissionportal;

import com.jayway.jsonpath.JsonPath;
import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class FilmFestivalSubmissionPortalTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FilmEntryRepository filmEntryRepository;

    @Autowired
    private FilmmakerProfileRepository filmmakerProfileRepository;

    @BeforeEach
    void resetDatabase() {
        filmEntryRepository.deleteAll();
        filmmakerProfileRepository.deleteAll();
    }

    @Test
    void sampleWalkthroughAndTagAndOwnerLookups() throws Exception {
        long miraId = createProfile(
                "Mira Sen",
                "mira@example.test",
                "Independent documentary filmmaker",
                "[\"documentary\"]"
        );

        long nightMarketId = createListing(
                "Night Market",
                "Short documentary about an evening market",
                "[\"short-film\"]",
                miraId
        );

        mockMvc.perform(get("/api/profiles/search").param("tag", "DoCuMeNtArY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) miraId)))
                .andExpect(jsonPath("$[0].name", is("Mira Sen")))
                .andExpect(jsonPath("$[0].email", is("mira@example.test")))
                .andExpect(jsonPath("$[0].bio", is("Independent documentary filmmaker")))
                .andExpect(jsonPath("$[0].tags", contains("documentary")));

        mockMvc.perform(get("/api/listings/search").param("tag", "SHORT-FILM"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) nightMarketId)))
                .andExpect(jsonPath("$[0].title", is("Night Market")))
                .andExpect(jsonPath("$[0].ownerId", is((int) miraId)));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", miraId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) nightMarketId)))
                .andExpect(jsonPath("$[0].title", is("Night Market")));

        // Partial tag must NOT match
        mockMvc.perform(get("/api/profiles/search").param("tag", "doc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Unknown tag returns empty array
        mockMvc.perform(get("/api/listings/search").param("tag", "animation"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void profileReplacePatchAndExplicitNullHandling() throws Exception {
        long id = createProfile(
                "Mira Sen",
                "mira@example.test",
                "Independent documentary filmmaker",
                "[\"documentary\"]"
        );

        // PATCH single field + explicit null for bio & tags
        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Mira S.",
                                  "bio": null,
                                  "tags": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) id)))
                .andExpect(jsonPath("$.name", is("Mira S.")))
                .andExpect(jsonPath("$.email", is("mira@example.test")))
                .andExpect(jsonPath("$.bio", is("Independent documentary filmmaker")))
                .andExpect(jsonPath("$.tags", contains("documentary")));

        // PUT replaces full editable state and preserves ID (keeping same email with different casing succeeds)
        mockMvc.perform(put("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Mira Sen",
                                  "email": "MIRA@example.test",
                                  "bio": "Director and cinematographer",
                                  "tags": ["documentary", "feature"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) id)))
                .andExpect(jsonPath("$.name", is("Mira Sen")))
                .andExpect(jsonPath("$.email", is("mira@example.test")))
                .andExpect(jsonPath("$.bio", is("Director and cinematographer")))
                .andExpect(jsonPath("$.tags", contains("documentary", "feature")));
    }

    @Test
    void listingReplacePatchAndOwnerTransfer() throws Exception {
        long miraId = createProfile(
                "Mira Sen",
                "mira@example.test",
                "Documentary filmmaker",
                "[\"documentary\"]"
        );
        long arjunId = createProfile(
                "Arjun Rao",
                "arjun@example.test",
                "Indie producer",
                "[\"drama\"]"
        );

        // Existing owner with no listings returns empty array
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", arjunId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        long entryId = createListing(
                "Night Market",
                "Short documentary about an evening market",
                "[\"short-film\", \"SHORT-FILM\"]",
                miraId
        );

        // Duplicate tags differing only by case are stored once
        mockMvc.perform(get("/api/listings/{id}", entryId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags", hasSize(1)))
                .andExpect(jsonPath("$.tags[0]", is("short-film")));

        // PATCH title only, explicit null on synopsis & ownerId preserves existing values
        mockMvc.perform(patch("/api/listings/{id}", entryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Night Market (Cut 2)",
                                  "synopsis": null,
                                  "ownerId": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) entryId)))
                .andExpect(jsonPath("$.title", is("Night Market (Cut 2)")))
                .andExpect(jsonPath("$.synopsis", is("Short documentary about an evening market")))
                .andExpect(jsonPath("$.ownerId", is((int) miraId)));

        // PUT transfers ownership to Arjun and preserves ID
        mockMvc.perform(put("/api/listings/{id}", entryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Night Market Director's Cut",
                                  "synopsis": "Expanded edit of the evening market film",
                                  "tags": ["short-film", "documentary"],
                                  "ownerId": %d
                                }
                                """.formatted(arjunId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) entryId)))
                .andExpect(jsonPath("$.ownerId", is((int) arjunId)))
                .andExpect(jsonPath("$.tags", contains("short-film", "documentary")));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", miraId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", arjunId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void errorStatusesForInvalidInputMissingRecordsAndDuplicateEmail() throws Exception {
        long miraId = createProfile(
                "Mira Sen",
                "mira@example.test",
                "Documentary filmmaker",
                "[\"documentary\"]"
        );
        long arjunId = createProfile(
                "Arjun Rao",
                "arjun@example.test",
                "Indie producer",
                "[\"drama\"]"
        );

        // 409 duplicate email on create (case-insensitive)
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Duplicate Mira",
                                  "email": "MIRA@example.test",
                                  "bio": "Bio",
                                  "tags": ["indie"]
                                }
                                """))
                .andExpect(status().isConflict());

        // 409 duplicate email on patch of another profile
        mockMvc.perform(patch("/api/profiles/{id}", arjunId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "mira@example.test"
                                }
                                """))
                .andExpect(status().isConflict());

        // 404 missing profile, missing listing, unknown owner
        mockMvc.perform(get("/api/profiles/9999"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/listings/9999"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/listings/by-owner/9999"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Ghost Film",
                                  "synopsis": "No owner",
                                  "tags": ["drama"],
                                  "ownerId": 9999
                                }
                                """))
                .andExpect(status().isNotFound());

        // 400 invalid inputs
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "email": "not-an-email",
                                  "bio": "Bio",
                                  "tags": ["drama"]
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", miraId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "   "
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/listings/search").param("tag", ""))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Missing Owner",
                                  "synopsis": "Synopsis",
                                  "tags": [" "],
                                  "ownerId": %d
                                }
                                """.formatted(miraId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void emptyListsReturnEmptyJsonArrays() throws Exception {
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    private long createProfile(String name, String email, String bio, String tagsJson) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "%s",
                                  "email": "%s",
                                  "bio": "%s",
                                  "tags": %s
                                }
                                """.formatted(name, email, bio, tagsJson)))
                .andExpect(status().isCreated())
                .andReturn();

        Integer id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private long createListing(String title, String synopsis, String tagsJson, long ownerId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "%s",
                                  "synopsis": "%s",
                                  "tags": %s,
                                  "ownerId": %d
                                }
                                """.formatted(title, synopsis, tagsJson, ownerId)))
                .andExpect(status().isCreated())
                .andReturn();

        Integer id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }
}
