package com.careermatch.security;

import com.careermatch.exception.ApiException;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;

/** Récupère l'utilisateur connecté depuis la session HTTP. */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static SessionUser get(HttpSession session) {
        SessionUser user = session == null ? null : (SessionUser) session.getAttribute(SessionUser.KEY);
        if (user == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Please log in first");
        }
        return user;
    }
}
