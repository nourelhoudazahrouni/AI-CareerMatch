package com.careermatch.dto;

import java.util.List;

/** Requête envoyée au service IA : compétences + stages à comparer. */
public record MatchRequest(
    String skills,
    List<AiInternship> internships
) {}
