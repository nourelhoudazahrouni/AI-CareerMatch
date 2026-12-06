package com.careermatch.dto;

import com.careermatch.model.Internship;

/** Stage tel qu'il est envoyé au service IA Python (champs utiles uniquement). */
public record AiInternship(
    Long id,
    String title,
    String company,
    String location,
    String requiredSkills
) {

    public static AiInternship from(Internship internship) {
        return new AiInternship(
            internship.getId(),
            orEmpty(internship.getTitle()),
            orEmpty(internship.getCompany()),
            orEmpty(internship.getLocation()),
            orEmpty(internship.getRequiredSkills())
        );
    }

    private static String orEmpty(String value) {
        return value == null ? "" : value;
    }
}
