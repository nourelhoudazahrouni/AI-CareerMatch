package com.careermatch.security;

import com.careermatch.model.Role;

import java.io.Serializable;

/**
 * Informations de l'utilisateur connecté, gardées dans la session HTTP
 * (cookie JSESSIONID côté navigateur). studentId est null pour un admin.
 */
public record SessionUser(
    Long userId,
    String email,
    Role role,
    Long studentId,
    String name
) implements Serializable {

    /** Nom de l'attribut de session. */
    public static final String KEY = "CURRENT_USER";
}
