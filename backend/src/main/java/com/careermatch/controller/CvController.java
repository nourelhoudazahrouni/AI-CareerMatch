package com.careermatch.controller;

import com.careermatch.security.CurrentUser;
import com.careermatch.service.CvService;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Téléchargement protégé d'un CV :
 *   GET /api/cv/{studentId}
 * Autorisé pour l'étudiant lui-même, l'admin, et un recruteur à qui il a postulé.
 */
@RestController
@RequestMapping("/api/cv")
public class CvController {

    private final CvService cvService;

    public CvController(CvService cvService) {
        this.cvService = cvService;
    }

    @GetMapping("/{studentId}")
    public ResponseEntity<byte[]> download(@PathVariable Long studentId, HttpSession session) {
        byte[] pdf = cvService.download(studentId, CurrentUser.get(session));

        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"cv-student-" + studentId + ".pdf\"")
            .header("X-Content-Type-Options", "nosniff")
            .body(pdf);
    }
}
