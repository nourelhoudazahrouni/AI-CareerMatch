package com.careermatch.repository;

import com.careermatch.model.Internship;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface InternshipRepository extends JpaRepository<Internship, Long> {

    // Requête explicite : évite toute confusion avec la méthode calculée getOwnerId()
    @Query("select i from Internship i where i.owner.id = :ownerId")
    List<Internship> findByOwnerId(@Param("ownerId") Long ownerId);

    List<Internship> findByCompanyIgnoreCase(String company);
}
