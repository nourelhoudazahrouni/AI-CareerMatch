package com.careermatch.repository;

import com.careermatch.model.Application;
import com.careermatch.model.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    List<Application> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    // Requête explicite : évite toute confusion avec Internship.getOwnerId()
    @Query("select a from Application a where a.internship.owner.id = :ownerId order by a.createdAt desc")
    List<Application> findByInternshipOwnerIdOrderByCreatedAtDesc(@Param("ownerId") Long ownerId);

    List<Application> findByInternshipId(Long internshipId);

    List<Application> findAllByOrderByCreatedAtDesc();

    boolean existsByStudentIdAndInternshipId(Long studentId, Long internshipId);

    // Le recruteur peut-il voir ce candidat ? (a-t-il postulé à une de ses offres)
    @Query("select count(a) > 0 from Application a where a.student.id = :studentId and a.internship.owner.id = :ownerId")
    boolean existsByStudentIdAndInternshipOwnerId(@Param("studentId") Long studentId, @Param("ownerId") Long ownerId);

    long countByStatus(ApplicationStatus status);

    void deleteByInternshipId(Long internshipId);

    void deleteByStudentId(Long studentId);
}
