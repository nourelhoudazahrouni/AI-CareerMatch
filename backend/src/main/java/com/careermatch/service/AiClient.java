package com.careermatch.service;

import com.careermatch.dto.AiInternship;
import com.careermatch.dto.MatchRequest;
import com.careermatch.dto.MatchResult;
import com.careermatch.exception.ApiException;
import com.careermatch.model.Internship;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Point d'accès unique au service IA Python (FastAPI, port 8000).
 * Toutes les communications Spring Boot -> Python passent par cette classe.
 */
@Service
public class AiClient {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${ai.service.url:http://localhost:8000}")
    private String aiServiceUrl;

    /** Classement des stages pour des compétences données. */
    public List<MatchResult> match(String skills, List<Internship> internships) {
        MatchRequest request = new MatchRequest(skills, toAi(internships));
        return post("/match", request, new ParameterizedTypeReference<List<MatchResult>>() {});
    }

    /** Analyse d'un CV PDF (contenu en base64) : compétences détectées. */
    public Map<String, Object> analyzeCv(String fileName, String base64, List<String> knownSkills) {
        Map<String, Object> request = Map.of(
            "filename", fileName,
            "contentBase64", base64,
            "knownSkills", knownSkills);
        return post("/analyze-cv", request, new ParameterizedTypeReference<Map<String, Object>>() {});
    }

    /** Compétences manquantes classées par impact + ressources gratuites. */
    public Map<String, Object> skillGap(String skills, List<Internship> internships) {
        MatchRequest request = new MatchRequest(skills, toAi(internships));
        return post("/skill-gap", request, new ParameterizedTypeReference<Map<String, Object>>() {});
    }

    /** Classement des candidats d'une offre. candidates : [{id, name, skills}] */
    public List<Map<String, Object>> rankCandidates(String requiredSkills, List<Map<String, Object>> candidates) {
        Map<String, Object> request = Map.of("requiredSkills", requiredSkills, "candidates", candidates);
        return post("/rank-candidates", request, new ParameterizedTypeReference<List<Map<String, Object>>>() {});
    }

    /** Assistant d'orientation : réponse à une question de l'étudiant. */
    public Map<String, Object> assistant(String message, String name, String skills, List<Internship> internships) {
        Map<String, Object> request = Map.of(
            "message", message,
            "name", name,
            "skills", skills,
            "internships", toAi(internships));
        return post("/assistant", request, new ParameterizedTypeReference<Map<String, Object>>() {});
    }

    private List<AiInternship> toAi(List<Internship> internships) {
        return internships.stream().map(AiInternship::from).toList();
    }

    // Appel POST générique avec gestion des erreurs
    private <T> T post(String path, Object body, ParameterizedTypeReference<T> type) {
        try {
            return restTemplate.exchange(aiServiceUrl + path, HttpMethod.POST,
                new HttpEntity<>(body), type).getBody();

        } catch (HttpClientErrorException e) {
            // Erreur 4xx renvoyée par Python (ex. PDF illisible) : on relaie son message
            throw new ApiException(HttpStatus.BAD_REQUEST, detail(e.getResponseBodyAsString()));

        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                "The AI service is not running on " + aiServiceUrl);
        }
    }

    // Extrait le champ "detail" d'une erreur FastAPI
    private String detail(String body) {
        Matcher m = Pattern.compile("\"detail\"\\s*:\\s*\"([^\"]*)\"").matcher(body == null ? "" : body);
        return m.find() ? m.group(1) : "The AI service rejected the request";
    }
}
