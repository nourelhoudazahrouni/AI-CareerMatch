package com.careermatch.controller;

import com.careermatch.dto.ProfileUpdateRequest;
import com.careermatch.dto.Views;
import com.careermatch.exception.ApiException;
import com.careermatch.model.Student;
import com.careermatch.repository.StudentRepository;
import com.careermatch.security.CurrentUser;
import com.careermatch.security.SessionUser;
import com.careermatch.service.CvService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * Profil de l'étudiant connecté (réservé au rôle STUDENT) :
 *   GET  /api/profile      voir son profil
 *   PUT  /api/profile      modifier son nom et ses compétences (validées)
 *   POST /api/profile/cv   importer son CV PDF -> compétences détectées par l'IA
 */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final StudentRepository studentRepository;
    private final CvService cvService;

    public ProfileController(StudentRepository studentRepository, CvService cvService) {
        this.studentRepository = studentRepository;
        this.cvService = cvService;
    }

    @GetMapping
    public Map<String, Object> getProfile(HttpSession session) {
        return Views.student(currentStudent(session));
    }

    @PutMapping
    public Map<String, Object> updateProfile(@Valid @RequestBody ProfileUpdateRequest body, HttpSession session) {
        Student student = currentStudent(session);

        student.setFirstname(body.firstname().trim());
        student.setLastname(body.lastname().trim());
        student.setSkills(body.skills().trim());
        Student saved = studentRepository.save(student);

        // Met à jour le nom affiché dans la session
        SessionUser user = CurrentUser.get(session);
        session.setAttribute(SessionUser.KEY, new SessionUser(
            user.userId(), user.email(), user.role(), user.studentId(),
            saved.getFirstname() + " " + saved.getLastname()));

        return Views.student(saved);
    }

    @PostMapping("/cv")
    public Map<String, Object> uploadCv(@RequestParam("file") MultipartFile file, HttpSession session) {
        return cvService.upload(CurrentUser.get(session).studentId(), file);
    }

    private Student currentStudent(HttpSession session) {
        return studentRepository.findById(CurrentUser.get(session).studentId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Profile not found"));
    }
}
