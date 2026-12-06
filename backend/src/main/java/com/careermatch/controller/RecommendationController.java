package com.careermatch.controller;

import com.careermatch.dto.MatchResult;
import com.careermatch.exception.ApiException;
import com.careermatch.model.Student;
import com.careermatch.repository.InternshipRepository;
import com.careermatch.repository.StudentRepository;
import com.careermatch.security.CurrentUser;
import com.careermatch.service.AiClient;
import com.careermatch.service.StudentSpaceService;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Recommandations IA :
 *   GET /api/recommendations?skills=Java, SQL      à partir de compétences saisies
 *   GET /api/recommendations/student/{id}          à partir d'un étudiant enregistré
 *   GET /api/recommendations/me                    pour l'étudiant connecté
 *   GET /api/recommendations/me/learning-path      compétences manquantes + formations
 */
@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final InternshipRepository internshipRepository;
    private final StudentRepository studentRepository;
    private final AiClient aiClient;
    private final StudentSpaceService studentSpaceService;

    public RecommendationController(InternshipRepository internshipRepository,
                                    StudentRepository studentRepository,
                                    AiClient aiClient,
                                    StudentSpaceService studentSpaceService) {
        this.internshipRepository = internshipRepository;
        this.studentRepository = studentRepository;
        this.aiClient = aiClient;
        this.studentSpaceService = studentSpaceService;
    }

    @GetMapping
    public List<MatchResult> recommend(@RequestParam(defaultValue = "") String skills) {
        if (skills.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please enter at least one skill");
        }
        return aiClient.match(skills, internshipRepository.findAll());
    }

    @GetMapping("/student/{id}")
    public List<MatchResult> recommendForStudent(@PathVariable Long id) {
        Student student = studentRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
        return aiClient.match(student.getSkills(), internshipRepository.findAll());
    }

    @GetMapping("/me")
    public List<MatchResult> recommendForMe(HttpSession session) {
        return studentSpaceService.recommendations(CurrentUser.get(session).studentId());
    }

    @GetMapping("/me/learning-path")
    public Map<String, Object> learningPath(HttpSession session) {
        return studentSpaceService.learningPath(CurrentUser.get(session).studentId());
    }
}
