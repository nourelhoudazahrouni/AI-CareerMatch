package com.careermatch.controller;

import com.careermatch.dto.Views;
import com.careermatch.repository.NotificationRepository;
import com.careermatch.security.CurrentUser;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Notifications de l'utilisateur connecté (tous les rôles) :
 *   GET /api/notifications             30 dernières
 *   PUT /api/notifications/read-all    tout marquer comme lu
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationRepository repository;

    public NotificationController(NotificationRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Map<String, Object>> list(HttpSession session) {
        return repository.findTop30ByUserIdOrderByCreatedAtDesc(CurrentUser.get(session).userId())
            .stream().map(Views::notification).toList();
    }

    @PutMapping("/read-all")
    public ResponseEntity<Void> readAll(HttpSession session) {
        repository.findByUserId(CurrentUser.get(session).userId()).forEach(n -> {
            n.setSeen(true);
            repository.save(n);
        });
        return ResponseEntity.noContent().build();
    }
}
