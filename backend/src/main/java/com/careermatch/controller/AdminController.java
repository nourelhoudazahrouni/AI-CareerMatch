package com.careermatch.controller;

import com.careermatch.dto.ActiveRequest;
import com.careermatch.security.CurrentUser;
import com.careermatch.service.AdminService;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Espace administrateur (réservé au rôle ADMIN) :
 *   GET    /api/admin/stats                 indicateurs (KPI)
 *   GET    /api/admin/charts                données des graphiques
 *   GET    /api/admin/users                 comptes
 *   PUT    /api/admin/users/{id}/active     activer / désactiver un compte
 *   GET    /api/admin/companies             entreprises
 *   DELETE /api/admin/companies/{id}        supprimer une entreprise
 *   GET    /api/admin/applications          toutes les candidatures
 *   GET    /api/admin/activity              historique d'activité
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService service;

    public AdminController(AdminService service) {
        this.service = service;
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return service.stats();
    }

    @GetMapping("/charts")
    public Map<String, Object> charts() {
        return service.charts();
    }

    @GetMapping("/users")
    public List<Map<String, Object>> users() {
        return service.users();
    }

    @PutMapping("/users/{id}/active")
    public Map<String, Object> setActive(@PathVariable Long id, @RequestBody ActiveRequest body,
                                         HttpSession session) {
        return service.setActive(id, body.active(), CurrentUser.get(session).email());
    }

    @GetMapping("/companies")
    public List<Map<String, Object>> companies() {
        return service.companies();
    }

    @DeleteMapping("/companies/{id}")
    public ResponseEntity<Void> deleteCompany(@PathVariable Long id, HttpSession session) {
        service.deleteCompany(id, CurrentUser.get(session).email());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/applications")
    public List<Map<String, Object>> applications() {
        return service.applications();
    }

    @GetMapping("/activity")
    public List<Map<String, Object>> activity() {
        return service.activity();
    }
}
