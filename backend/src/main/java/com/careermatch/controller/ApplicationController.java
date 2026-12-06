package com.careermatch.controller;

import com.careermatch.dto.ApplyRequest;
import com.careermatch.security.CurrentUser;
import com.careermatch.service.StudentSpaceService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Candidatures de l'étudiant connecté :
 *   POST   /api/applications        postuler à une offre
 *   GET    /api/applications/me     historique et suivi
 *   DELETE /api/applications/{id}   retirer une candidature en attente
 */
@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final StudentSpaceService service;

    public ApplicationController(StudentSpaceService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> apply(@Valid @RequestBody ApplyRequest body, HttpSession session) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.apply(CurrentUser.get(session).studentId(), body.internshipId(), body.message()));
    }

    @GetMapping("/me")
    public List<Map<String, Object>> mine(HttpSession session) {
        return service.applications(CurrentUser.get(session).studentId());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> withdraw(@PathVariable Long id, HttpSession session) {
        service.withdraw(CurrentUser.get(session).studentId(), id);
        return ResponseEntity.noContent().build();
    }
}
