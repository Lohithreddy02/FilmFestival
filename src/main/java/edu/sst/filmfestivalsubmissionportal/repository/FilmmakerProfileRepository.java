package edu.sst.filmfestivalsubmissionportal.repository;

import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FilmmakerProfileRepository extends JpaRepository<FilmmakerProfile, Long> {

    Optional<FilmmakerProfile> findByEmailIgnoreCase(String email);

    @Query("SELECT DISTINCT p FROM FilmmakerProfile p JOIN p.tags t WHERE LOWER(t) = LOWER(:tag)")
    List<FilmmakerProfile> findDistinctByTag(@Param("tag") String tag);
}
