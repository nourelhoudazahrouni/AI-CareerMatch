package com.careermatch.security;

import com.careermatch.model.Role;
import com.careermatch.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * Contrôle d'accès à l'API, exécuté avant chaque contrôleur (vérification côté serveur) :
 *  - /api/auth/**                              public (inscription, connexion)
 *  - compte désactivé par l'admin              refusé (403) et déconnecté
 *  - /api/admin/**, /api/students/**           ADMIN
 *  - /api/internships (ajout/modif/suppr)      ADMIN ; lecture : tout utilisateur connecté
 *  - /api/recruiter/**                         RECRUITER
 *  - /api/profile, /api/favorites, /api/applications,
 *    /api/recommendations/me, /api/assistant   STUDENT
 *  - le reste (/api/cv, /api/notifications...) tout utilisateur connecté,
 *    avec vérifications complémentaires dans les services
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final UserRepository userRepository;

    public AuthInterceptor(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws IOException {

        String path = request.getRequestURI();
        String method = request.getMethod();

        if (path.startsWith("/api/auth") || "OPTIONS".equals(method)) {
            return true;
        }

        HttpSession session = request.getSession(false);
        SessionUser user = session == null ? null : (SessionUser) session.getAttribute(SessionUser.KEY);

        if (user == null) {
            return deny(response, 401, "Please log in first");
        }

        // Un compte désactivé perd l'accès immédiatement, même déjà connecté
        boolean active = userRepository.findById(user.userId()).map(u -> u.isActive()).orElse(false);
        if (!active) {
            session.invalidate();
            return deny(response, 403, "This account has been deactivated");
        }

        boolean adminOnly = path.startsWith("/api/students")
            || path.startsWith("/api/admin")
            || (path.startsWith("/api/internships") && !"GET".equals(method));

        if (adminOnly && user.role() != Role.ADMIN) {
            return deny(response, 403, "Administrator access required");
        }

        if (path.startsWith("/api/recruiter") && user.role() != Role.RECRUITER) {
            return deny(response, 403, "Recruiter account required");
        }

        boolean studentOnly = path.startsWith("/api/profile")
            || path.startsWith("/api/favorites")
            || path.startsWith("/api/applications")
            || path.startsWith("/api/recommendations/me")
            || path.startsWith("/api/assistant");

        if (studentOnly && user.role() != Role.STUDENT) {
            return deny(response, 403, "Student account required");
        }

        return true;
    }

    private boolean deny(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"status\":" + status + ",\"message\":\"" + message + "\"}");
        return false;
    }
}
