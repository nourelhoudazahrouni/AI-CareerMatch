package com.careermatch.controller;

import com.careermatch.security.CurrentUser;
import com.careermatch.service.StudentSpaceService;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Favoris de l'étudiant connecté :
 *   GET    /api/favorites
 *   POST   /api/favorites/{internshipId}
 *   DELETE /api/favorites/{internshipId}
 */
@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

    private final StudentSpaceService service;

    public FavoriteController(StudentSpaceService service) {
        this.service = service;
    }

    @GetMapping
    public List<Map<String, Object>> list(HttpSession session) {
        return service.favorites(CurrentUser.get(session).studentId());
    }

    @PostMapping("/{internshipId}")
    public ResponseEntity<Void> add(@PathVariable Long internshipId, HttpSession session) {
        service.addFavorite(CurrentUser.get(session).studentId(), internshipId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{internshipId}")
    public ResponseEntity<Void> remove(@PathVariable Long internshipId, HttpSession session) {
        service.removeFavorite(CurrentUser.get(session).studentId(), internshipId);
        return ResponseEntity.noContent().build();
    }
}
