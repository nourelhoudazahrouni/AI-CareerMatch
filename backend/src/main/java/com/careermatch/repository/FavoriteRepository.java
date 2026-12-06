package com.careermatch.repository;

import com.careermatch.model.Favorite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    List<Favorite> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    Optional<Favorite> findByStudentIdAndInternshipId(Long studentId, Long internshipId);

    void deleteByInternshipId(Long internshipId);

    void deleteByStudentId(Long studentId);
}
