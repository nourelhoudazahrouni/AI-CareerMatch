package com.careermatch.dto;

import java.util.List;
import java.util.Map;

/**
 * Résultat du service IA pour un stage :
 * score final (0-100) = 50 % couverture + 50 % similarité TF-IDF,
 * compétences communes / manquantes, explication et pistes d'amélioration.
 */
public record MatchResult(
    Long id,
    String title,
    String company,
    String location,
    String requiredSkills,
    double score,
    double coverage,
    double similarity,
    List<String> matchedSkills,
    List<String> missingSkills,
    List<String> explanation,
    List<Map<String, Object>> improvements
) {}
