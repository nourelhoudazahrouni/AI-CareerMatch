package com.careermatch.dto;

import com.careermatch.model.Application;
import com.careermatch.model.Company;
import com.careermatch.model.Internship;
import com.careermatch.model.Notification;
import com.careermatch.model.Student;
import com.careermatch.model.User;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Transforme les entités en JSON envoyé au navigateur.
 * On choisit ici exactement les champs visibles (jamais de mot de passe,
 * ni de chemin de fichier).
 */
public final class Views {

    private Views() {
    }

    public static Map<String, Object> internship(Internship i) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", i.getId());
        m.put("title", i.getTitle());
        m.put("company", i.getCompany());
        m.put("location", i.getLocation());
        m.put("requiredSkills", i.getRequiredSkills());
        m.put("description", i.getDescription());
        m.put("createdAt", i.getCreatedAt());
        return m;
    }

    public static Map<String, Object> student(Student s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("firstname", s.getFirstname());
        m.put("lastname", s.getLastname());
        m.put("email", s.getEmail());
        m.put("skills", s.getSkills());
        m.put("hasCv", s.isHasCv());
        m.put("cvUploadedAt", s.getCvUploadedAt());
        return m;
    }

    public static Map<String, Object> application(Application a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("status", a.getStatus());
        m.put("score", a.getScore());
        m.put("message", a.getMessage());
        m.put("createdAt", a.getCreatedAt());
        m.put("updatedAt", a.getUpdatedAt());
        m.put("internship", internship(a.getInternship()));
        m.put("student", student(a.getStudent()));
        return m;
    }

    public static Map<String, Object> company(Company c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("name", c.getName());
        m.put("sector", c.getSector());
        m.put("location", c.getLocation());
        m.put("website", c.getWebsite());
        m.put("description", c.getDescription());
        return m;
    }

    public static Map<String, Object> user(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("email", u.getEmail());
        m.put("role", u.getRole());
        m.put("active", u.isActive());
        m.put("createdAt", u.getCreatedAt());
        if (u.getStudent() != null) {
            m.put("name", u.getStudent().getFirstname() + " " + u.getStudent().getLastname());
        } else if (u.getCompany() != null) {
            m.put("name", u.getCompany().getName());
        } else {
            m.put("name", "Administrator");
        }
        return m;
    }

    public static Map<String, Object> notification(Notification n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("message", n.getMessage());
        m.put("seen", n.isSeen());
        m.put("createdAt", n.getCreatedAt());
        return m;
    }
}
