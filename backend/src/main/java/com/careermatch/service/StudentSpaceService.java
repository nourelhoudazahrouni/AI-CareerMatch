package com.careermatch.service;

import com.careermatch.dto.MatchResult;
import com.careermatch.dto.Views;
import com.careermatch.exception.ApiException;
import com.careermatch.model.Application;
import com.careermatch.model.ApplicationStatus;
import com.careermatch.model.Favorite;
import com.careermatch.model.Internship;
import com.careermatch.model.Student;
import com.careermatch.repository.ApplicationRepository;
import com.careermatch.repository.FavoriteRepository;
import com.careermatch.repository.InternshipRepository;
import com.careermatch.repository.StudentRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Espace étudiant : recommandations, favoris, candidatures,
 * parcours d'apprentissage et assistant d'orientation.
 */
@Service
public class StudentSpaceService {

    private final StudentRepository studentRepository;
    private final InternshipRepository internshipRepository;
    private final FavoriteRepository favoriteRepository;
    private final ApplicationRepository applicationRepository;
    private final AiClient aiClient;
    private final NotificationService notificationService;
    private final ActivityService activityService;

    public StudentSpaceService(StudentRepository studentRepository,
                               InternshipRepository internshipRepository,
                               FavoriteRepository favoriteRepository,
                               ApplicationRepository applicationRepository,
                               AiClient aiClient,
                               NotificationService notificationService,
                               ActivityService activityService) {
        this.studentRepository = studentRepository;
        this.internshipRepository = internshipRepository;
        this.favoriteRepository = favoriteRepository;
        this.applicationRepository = applicationRepository;
        this.aiClient = aiClient;
        this.notificationService = notificationService;
        this.activityService = activityService;
    }

    // ---------- Recommandations et IA ----------

    public List<MatchResult> recommendations(Long studentId) {
        return aiClient.match(student(studentId).getSkills(), internshipRepository.findAll());
    }

    public Map<String, Object> learningPath(Long studentId) {
        return aiClient.skillGap(student(studentId).getSkills(), internshipRepository.findAll());
    }

    public Map<String, Object> assistant(Long studentId, String message) {
        Student s = student(studentId);
        return aiClient.assistant(message, s.getFirstname() + " " + s.getLastname(),
            s.getSkills(), internshipRepository.findAll());
    }

    // ---------- Favoris ----------

    public List<Map<String, Object>> favorites(Long studentId) {
        return favoriteRepository.findByStudentIdOrderByCreatedAtDesc(studentId).stream()
            .map(f -> Views.internship(f.getInternship()))
            .toList();
    }

    public void addFavorite(Long studentId, Long internshipId) {
        if (favoriteRepository.findByStudentIdAndInternshipId(studentId, internshipId).isEmpty()) {
            favoriteRepository.save(new Favorite(student(studentId), internship(internshipId)));
        }
    }

    public void removeFavorite(Long studentId, Long internshipId) {
        favoriteRepository.findByStudentIdAndInternshipId(studentId, internshipId)
            .ifPresent(favoriteRepository::delete);
    }

    // ---------- Candidatures ----------

    public List<Map<String, Object>> applications(Long studentId) {
        return applicationRepository.findByStudentIdOrderByCreatedAtDesc(studentId).stream()
            .map(Views::application)
            .toList();
    }

    @Transactional
    public Map<String, Object> apply(Long studentId, Long internshipId, String message) {
        if (applicationRepository.existsByStudentIdAndInternshipId(studentId, internshipId)) {
            throw new ApiException(HttpStatus.CONFLICT, "You already applied to this internship");
        }

        Student s = student(studentId);
        Internship offer = internship(internshipId);

        // Score au moment de la candidature (si le service IA répond)
        Double score = null;
        try {
            List<MatchResult> result = aiClient.match(s.getSkills(), List.of(offer));
            score = result.isEmpty() ? null : result.get(0).score();
        } catch (ApiException ignored) {
            // la candidature reste possible même si l'IA est arrêtée
        }

        Application application = applicationRepository.save(
            new Application(s, offer, score, message == null ? "" : message.trim()));

        notificationService.notify(offer.getOwner(), s.getFirstname() + " " + s.getLastname()
            + " applied to your offer \"" + offer.getTitle() + "\".");
        activityService.log(s.getEmail(), "APPLICATION_SENT", offer.getTitle() + " — " + offer.getCompany());

        return Views.application(application);
    }

    /** Retirer une candidature encore en attente. */
    public void withdraw(Long studentId, Long applicationId) {
        Application application = applicationRepository.findById(applicationId)
            .filter(a -> a.getStudent().getId().equals(studentId))
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Application not found"));

        if (application.getStatus() != ApplicationStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "Only pending applications can be withdrawn");
        }
        applicationRepository.delete(application);
        activityService.log(application.getStudent().getEmail(), "APPLICATION_WITHDRAWN",
            application.getInternship().getTitle());
    }

    private Student student(Long id) {
        return studentRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
    }

    private Internship internship(Long id) {
        return internshipRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Internship not found"));
    }
}
