# Film Festival Submission Portal

Spring Boot Lab 02 backend for managing **FilmmakerProfile** records and their **FilmEntry** draft submissions.

- **Application name:** `Film Festival Submission Portal`
- **Base package:** `edu.sst.filmfestivalsubmissionportal`
- **Entry point:** `FilmFestivalSubmissionPortalApplication`
- **Stack:** Java 21+, Spring Boot 4.1.2 (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`), H2 (default file-based) / PostgreSQL (optional profile)



---

## Setup & Running

### Prerequisites
- JDK 21 or newer (verified with OpenJDK 25.0.5)
- Apache Maven (or the Maven wrapper / IDE Maven runner)

### Default Database (File-Based H2)
Out of the box, the app persists to a local file-based H2 relational database at `./data/filmfestival` so records survive application restarts with zero external setup:

```properties
spring.datasource.url=jdbc:h2:file:./data/filmfestival
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=update
```

H2 Console is enabled at `http://localhost:8080/h2-console`.

### Optional PostgreSQL Profile
To run against PostgreSQL instead, activate the `postgres` profile (`src/main/resources/application-postgres.properties`):

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

Environment variables supported by the `postgres` profile:
- `DB_HOST` (default `localhost`)
- `DB_PORT` (default `5432`)
- `DB_NAME` (default `filmfestival`)
- `DB_USERNAME` (default `postgres`)
- `DB_PASSWORD` (default `postgres`)

### Build & Run
```bash
mvn package -DskipTests
java -jar target/film-festival-submission-portal-0.0.1-SNAPSHOT.jar
```

The API listens on `http://localhost:8080`.

---

## Architecture & Packages

| Package | Classes |
|---|---|
| `edu.sst.filmfestivalsubmissionportal` | `FilmFestivalSubmissionPortalApplication` |
| `edu.sst.filmfestivalsubmissionportal.entity` | `FilmmakerProfile`, `FilmEntry` |
| `edu.sst.filmfestivalsubmissionportal.repository` | `FilmmakerProfileRepository`, `FilmEntryRepository` |
| `edu.sst.filmfestivalsubmissionportal.dto` | `FilmmakerProfileCreateRequest`, `FilmmakerProfileReplaceRequest`, `FilmmakerProfilePatchRequest`, `FilmmakerProfileResponse`, `FilmEntryCreateRequest`, `FilmEntryReplaceRequest`, `FilmEntryPatchRequest`, `FilmEntryResponse` |
| `edu.sst.filmfestivalsubmissionportal.service` | `FilmmakerProfileService`, `FilmEntryService` |
| `edu.sst.filmfestivalsubmissionportal.controller` | `FilmmakerProfileController`, `FilmEntryController` |

### Entities & JPA Relationship
- `FilmmakerProfile` (`filmmaker_profiles`): generated `id`, `name`, unique non-null `email`, `bio`, `@ElementCollection` `tags` (`filmmaker_profile_tags`), and `@OneToMany(mappedBy = "owner")` `listings`.
- `FilmEntry` (`film_entries`): generated `id`, `title`, `synopsis`, `@ElementCollection` `tags` (`film_entry_tags`), and `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "owner_id", nullable = false)` `owner`.

### Repository Methods
- `FilmmakerProfileRepository`
  - `findByEmailIgnoreCase(String email)` — checks contact email uniqueness ignoring case.
  - `findDistinctByTag(@Param("tag") String tag)` — custom JPQL using a bound parameter:
    `SELECT DISTINCT p FROM FilmmakerProfile p JOIN p.tags t WHERE LOWER(t) = LOWER(:tag)`
- `FilmEntryRepository`
  - `findDistinctByTag(@Param("tag") String tag)` — custom JPQL using a bound parameter:
    `SELECT DISTINCT e FROM FilmEntry e JOIN e.tags t WHERE LOWER(t) = LOWER(:tag)`
  - `findByOwner_Id(Long ownerId)` — returns listings for an owner after the service verifies the owner profile exists via `findById(ownerId)`.

---

## DTO Design & Update Semantics

Entities never cross the controller boundary. All DTOs are Java `record` types in `edu.sst.filmfestivalsubmissionportal.dto`.

| Operation | FilmmakerProfile Fields | FilmEntry Fields |
|---|---|---|
| `CreateRequest` | `name`, `email`, `bio`, `tags` | `title`, `synopsis`, `tags`, `ownerId` |
| `ReplaceRequest` | `name`, `email`, `bio`, `tags` | `title`, `synopsis`, `tags`, `ownerId` |
| `PatchRequest` | `name`, `email`, `bio`, `tags` (nullable) | `title`, `synopsis`, `tags`, `ownerId` (nullable) |
| `Response` | `id`, `name`, `email`, `bio`, `tags` | `id`, `title`, `synopsis`, `tags`, `ownerId` |

### Key Decisions
- **Generated IDs preserved:** Request DTOs omit `id`; `PUT` and `PATCH` always update the existing entity loaded by path `{id}`.
- **Email normalization & uniqueness:** Contact emails are trimmed and lowercased before persistence, checked case-insensitively with `findByEmailIgnoreCase`, and guarded by a DB `UNIQUE` constraint. Conflicting emails on another profile return `409 Conflict`. Keeping a profile's own email (even with different casing) succeeds with `200 OK`.
- **Tag normalization:** Tags are trimmed, checked to be non-blank (`400 Bad Request` otherwise), and deduplicated case-insensitively while preserving insertion order. Tag search matches a **complete tag** ignoring case (`?tag=doc` does **not** match `documentary`).
- **PUT (`replace`):** Supplies the full editable state. All required fields must be provided and valid.
- **PATCH (`patch`) & explicit `null` handling:** Omitted fields **and explicit `null` values** are treated identically — they are ignored and preserve the existing persisted value (no field is cleared to `null`). Non-null invalid values (blank strings, malformed email, blank tag entry) return `400 Bad Request`; unknown `ownerId` returns `404 Not Found`; conflicting `email` returns `409 Conflict`.

---

## Endpoints

### Filmmaker Profiles (`/api/profiles`)
| HTTP | Path | Method | Success Status |
|---|---|---|---|
| `POST` | `/api/profiles` | `create` | `201 Created` |
| `GET` | `/api/profiles` | `findAll` | `200 OK` |
| `GET` | `/api/profiles/{id}` | `findById` | `200 OK` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200 OK` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200 OK` |
| `GET` | `/api/profiles/search?tag=...` | `searchByTag` | `200 OK` |

### Film Entries (`/api/listings`)
| HTTP | Path | Method | Success Status |
|---|---|---|---|
| `POST` | `/api/listings` | `create` | `201 Created` |
| `GET` | `/api/listings` | `findAll` | `200 OK` |
| `GET` | `/api/listings/{id}` | `findById` | `200 OK` |
| `PUT` | `/api/listings/{id}` | `replace` | `200 OK` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200 OK` |
| `GET` | `/api/listings/search?tag=...` | `searchByTag` | `200 OK` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200 OK` |

### Status Codes
- `201` on create
- `200` on reads and updates (`[]` when a list/search has no matches or an existing owner has no listings)
- `400` on invalid input (missing/blank required fields, invalid email, blank tag, blank search tag)
- `404` on missing profile, missing listing, or unknown owner
- `409` on duplicate contact email

---

## Sample Walkthrough (`curl`)

```bash
# 1. Create Mira Sen
curl -i -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Mira Sen",
    "email": "mira@example.test",
    "bio": "Independent documentary filmmaker",
    "tags": ["documentary"]
  }'

# 2. Create Night Market under Mira Sen (ownerId: 1)
curl -i -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Night Market",
    "synopsis": "Short documentary about an evening market",
    "tags": ["short-film"],
    "ownerId": 1
  }'

# 3. Search by mixed-case tag
curl "http://localhost:8080/api/profiles/search?tag=DoCuMeNtArY"
curl "http://localhost:8080/api/listings/search?tag=SHORT-FILM"

# 4. Retrieve listings by owner
curl http://localhost:8080/api/listings/by-owner/1

# 5. Patch a single field (explicit null preserves bio and tags)
curl -X PATCH http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{ "name": "Mira S.", "bio": null, "tags": null }'

# 6. Full replace via PUT (keeps id=1)
curl -X PUT http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Mira Sen",
    "email": "MIRA@example.test",
    "bio": "Independent documentary filmmaker and director",
    "tags": ["documentary", "non-fiction"]
  }'
```

---

## Postman Collection

The Postman v2.1 collection is located at:

- [`postman/FilmFestivalSubmissionPortal.postman_collection.json`](postman/FilmFestivalSubmissionPortal.postman_collection.json)

It contains **30 requests** organized into 3 folders:
1. **Sample Walkthrough & Reads** — initial list checks, creating Mira Sen, Arjun Rao, and Night Market, listing/retrieving by ID, mixed-case tag searches, and owner lookups (including an existing owner with 0 listings).
2. **Updates (PATCH & PUT)** — single-field `PATCH` with explicit `null` preserving other fields, and full `PUT` replacements preserving generated IDs.
3. **No Results & Error Cases** — partial/unknown tag searches (`[]`), duplicate emails (`409`), missing records and unknown owners (`404`), and invalid input (`400`).

To run in Postman: import the JSON file, ensure the app is running on `http://localhost:8080` (with a fresh `./data` directory), and click **Run collection**.
With Newman installed, you can also run:

```bash
newman run postman/FilmFestivalSubmissionPortal.postman_collection.json
```

---

## Verification Results

Verified on **2026-12-24** against the packaged executable JAR (`target/film-festival-submission-portal-0.0.1-SNAPSHOT.jar`) using a clean file-based H2 database:

- **Postman collection execution:** **30 / 30 requests passed, 48 / 48 assertions passed, 0 failed.**
  - `POST /api/profiles` (`201`), `POST /api/listings` (`201`) with DTO keys verified
  - `GET /api/profiles`, `GET /api/profiles/{id}`, `GET /api/listings`, `GET /api/listings/{id}` (`200`) with DTO fields
  - Mixed-case exact tag search (`?tag=DoCuMeNtArY`, `?tag=SHORT-FILM`) returned each matching record once (`200`)
  - Partial tag (`?tag=doc`) and unknown tag (`?tag=animation`) returned `[]` (`200`)
  - Owner lookup for Mira returned `[Night Market]` (`200`); existing owner Arjun with no listings returned `[]` (`200`); unknown owner `9999` returned `404`
  - `PATCH` with single field + explicit `null` updated only the supplied field and preserved the rest (`200`)
  - `PUT` replaced full editable state while preserving generated IDs (`200`), including same email with different casing
  - Duplicate email on create and patch returned `409`
  - Missing records and unknown owner on create returned `404`
  - Blank/invalid inputs (bad email, blank name, blank tag, blank search tag) returned `400`
- **Restart persistence check:** After stopping the JVM process and starting a fresh JVM process against the same file-based H2 database:
  - `GET /api/profiles` returned both persisted records (`id=1` Mira Sen with updated bio/tags, `id=2` Arjun Rao)
  - `GET /api/listings` returned `Night Market` (`id=1`, `ownerId=1`, `tags=["short-film","documentary"]`)
  - `GET /api/listings/by-owner/1` returned `[Night Market]`



---



