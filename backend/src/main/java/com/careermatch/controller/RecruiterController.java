package com.careermatch.controller;

import com.careermatch.dto.OfferRequest;
import com.careermatch.dto.StatusRequest;
import com.careermatch.model.Company;
import com.careermatch.security.CurrentUser;
import com.careermatch.service.RecruiterService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Espace recruteur (réservé au rôle RECRUITER) :
 *   GET/PUT  /api/recruiter/company                     profil entreprise
 *   GET/POST /api/recruiter/internships                 ses offres
 *   PUT/DELETE /api/recruiter/internships/{id}
 *   GET  /api/recruiter/applications?internshipId=      candidatures classées par l'IA
 *   PUT  /api/recruiter/applications/{id}/status        accepter / refuser
 *   GET  /api/recruiter/candidates/{studentId}          profil d'un candidat
 *   GET  /api/recruiter/stats                           statistiques
 */
@RestController
@RequestMapping("/api/recruiter")
public class RecruiterController {

    private final RecruiterService service;

    public RecruiterController(RecruiterService service) {
        this.service = service;
    }

    @GetMapping("/company")
    public Map<String, Object> company(HttpSession session) {
        return service.company(userId(session));
    }

    @PutMapping("/company")
    public Map<String, Object> updateCompany(@Valid @RequestBody Company body, HttpSession session) {
        return service.updateCompany(userId(session), body);
    }

    @GetMapping("/internships")
    public List<Map<String, Object>> offers(HttpSession session) {
        return service.offers(userId(session));
    }

    @PostMapping("/internships")
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody OfferRequest body, HttpSession session) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createOffer(userId(session), body));
    }

    @PutMapping("/internships/{id}")
    public Map<String, Object> update(@PathVariable Long id, @Valid @RequestBody OfferRequest body,
                                      HttpSession session) {
        return service.updateOffer(userId(session), id, body);
    }

    @DeleteMapping("/internships/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, HttpSession session) {
        service.deleteOffer(userId(session), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/applications")
    public List<Map<String, Object>> applications(@RequestParam(required = false) Long internshipId,
                                                  HttpSession session) {
        return service.applications(userId(session), internshipId);
    }

    @PutMapping("/applications/{id}/status")
    public Map<String, Object> decide(@PathVariable Long id, @Valid @RequestBody StatusRequest body,
                                      HttpSession session) {
        return service.decide(userId(session), id, body.status());
    }

    @GetMapping("/candidates/{studentId}")
    public Map<String, Object> candidate(@PathVariable Long studentId, HttpSession session) {
        return service.candidate(userId(session), studentId);
    }

    @GetMapping("/stats")
    public Map<String, Object> stats(HttpSession session) {
        return service.stats(userId(session));
    }

    private Long userId(HttpSession session) {
        return CurrentUser.get(session).userId();
    }
}
