package com.careermatch.controller;

import com.careermatch.dto.LoginRequest;
import com.careermatch.dto.RecruiterRegisterRequest;
import com.careermatch.dto.RegisterRequest;
import com.careermatch.exception.ApiException;
import com.careermatch.security.SessionUser;
import com.careermatch.service.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Authentification :
 *   POST /api/auth/register            inscription étudiant (connecte directement)
 *   POST /api/auth/register-recruiter  inscription entreprise / recruteur
 *   POST /api/auth/login     connexion
 *   POST /api/auth/logout    déconnexion
 *   GET  /api/auth/me        utilisateur connecté (401 sinon)
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<SessionUser> register(@Valid @RequestBody RegisterRequest body,
                                                HttpServletRequest request) {
        SessionUser user = authService.register(body);
        startSession(request, user);
        return ResponseEntity.status(HttpStatus.CREATED).body(user);
    }

    @PostMapping("/register-recruiter")
    public ResponseEntity<SessionUser> registerRecruiter(@Valid @RequestBody RecruiterRegisterRequest body,
                                                         HttpServletRequest request) {
        SessionUser user = authService.registerRecruiter(body);
        startSession(request, user);
        return ResponseEntity.status(HttpStatus.CREATED).body(user);
    }

    @PostMapping("/login")
    public SessionUser login(@Valid @RequestBody LoginRequest body, HttpServletRequest request) {
        SessionUser user = authService.login(body);
        startSession(request, user);
        return user;
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public SessionUser me(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        SessionUser user = session == null ? null : (SessionUser) session.getAttribute(SessionUser.KEY);

        if (user == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Not logged in");
        }
        return user;
    }

    // Nouvelle session à chaque connexion (évite la réutilisation d'un ancien identifiant)
    private void startSession(HttpServletRequest request, SessionUser user) {
        HttpSession old = request.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        request.getSession(true).setAttribute(SessionUser.KEY, user);
    }
}
