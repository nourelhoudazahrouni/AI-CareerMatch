package com.careermatch.service;

import com.careermatch.dto.OfferRequest;
import com.careermatch.dto.Views;
import com.careermatch.exception.ApiException;
import com.careermatch.model.Application;
import com.careermatch.model.ApplicationStatus;
import com.careermatch.model.Company;
import com.careermatch.model.Internship;
import com.careermatch.model.User;
import com.careermatch.repository.ApplicationRepository;
import com.careermatch.repository.CompanyRepository;
import com.careermatch.repository.FavoriteRepository;
import com.careermatch.repository.InternshipRepository;
import com.careermatch.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Espace recruteur : profil entreprise, offres, candidatures reçues,
 * classement des candidats par l'IA, décisions et statistiques.
 * Un recruteur ne voit et ne modifie QUE ses propres offres.
 */
@Service
public class RecruiterService {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final InternshipRepository internshipRepository;
    private final ApplicationRepository applicationRepository;
    private final FavoriteRepository favoriteRepository;
    private final AiClient aiClient;
    private final NotificationService notificationService;
    private final ActivityService activityService;

    public RecruiterService(UserRepository userRepository,
                            CompanyRepository companyRepository,
                            InternshipRepository internshipRepository,
                            ApplicationRepository applicationRepository,
                            FavoriteRepository favoriteRepository,
                            AiClient aiClient,
                            NotificationService notificationService,
                            ActivityService activityService) {
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.internshipRepository = internshipRepository;
        this.applicationRepository = applicationRepository;
        this.favoriteRepository = favoriteRepository;
        this.aiClient = aiClient;
        this.notificationService = notificationService;
        this.activityService = activityService;
    }

    // ---------- Profil entreprise ----------

    public Map<String, Object> company(Long userId) {
        return Views.company(recruiter(userId).getCompany());
    }

    public Map<String, Object> updateCompany(Long userId, Company data) {
        User recruiter = recruiter(userId);
        Company company = recruiter.getCompany();
        String oldName = company.getName();

        company.setName(data.getName().trim());
        company.setSector(data.getSector());
        company.setLocation(data.getLocation());
        company.setWebsite(data.getWebsite());
        company.setDescription(data.getDescription());
        companyRepository.save(company);

        // Le nom de l'entreprise est recopié sur ses offres
        if (!oldName.equals(company.getName())) {
            for (Internship offer : internshipRepository.findByOwnerId(userId)) {
                offer.setCompany(company.getName());
                internshipRepository.save(offer);
            }
        }
        activityService.log(recruiter.getEmail(), "COMPANY_UPDATED", company.getName());
        return Views.company(company);
    }

    // ---------- Offres ----------

    public List<Map<String, Object>> offers(Long userId) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Internship offer : internshipRepository.findByOwnerId(userId)) {
            Map<String, Object> view = Views.internship(offer);
            view.put("applications", applicationRepository.findByInternshipId(offer.getId()).size());
            result.add(view);
        }
        return result;
    }

    public Map<String, Object> createOffer(Long userId, OfferRequest data) {
        User recruiter = recruiter(userId);
        Internship offer = new Internship(data.title().trim(), recruiter.getCompany().getName(),
            data.location().trim(), data.requiredSkills().trim());
        offer.setDescription(data.description());
        offer.setOwner(recruiter);
        offer.setCreatedAt(LocalDateTime.now());
        internshipRepository.save(offer);

        activityService.log(recruiter.getEmail(), "OFFER_CREATED", offer.getTitle());
        return Views.internship(offer);
    }

    public Map<String, Object> updateOffer(Long userId, Long offerId, OfferRequest data) {
        Internship offer = ownOffer(userId, offerId);
        offer.setTitle(data.title().trim());
        offer.setLocation(data.location().trim());
        offer.setRequiredSkills(data.requiredSkills().trim());
        offer.setDescription(data.description());
        internshipRepository.save(offer);

        activityService.log(offer.getOwner().getEmail(), "OFFER_UPDATED", offer.getTitle());
        return Views.internship(offer);
    }

    @Transactional
    public void deleteOffer(Long userId, Long offerId) {
        Internship offer = ownOffer(userId, offerId);
        applicationRepository.deleteByInternshipId(offerId);
        favoriteRepository.deleteByInternshipId(offerId);
        internshipRepository.delete(offer);
        activityService.log(offer.getOwner().getEmail(), "OFFER_DELETED", offer.getTitle());
    }

    // ---------- Candidatures reçues ----------

    /** Candidatures reçues, classées par l'IA (meilleur candidat d'abord). */
    public List<Map<String, Object>> applications(Long userId, Long offerId) {
        List<Application> applications = offerId == null
            ? applicationRepository.findByInternshipOwnerIdOrderByCreatedAtDesc(userId)
            : applicationRepository.findByInternshipId(ownOffer(userId, offerId).getId());

        // Regroupe par offre pour que l'IA compare les candidats d'une même offre
        Map<Long, List<Application>> byOffer = new LinkedHashMap<>();
        for (Application a : applications) {
            byOffer.computeIfAbsent(a.getInternship().getId(), k -> new ArrayList<>()).add(a);
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (List<Application> group : byOffer.values()) {
            result.addAll(rank(group));
        }
        result.sort((a, b) -> Double.compare(score(b), score(a)));
        return result;
    }

    private List<Map<String, Object>> rank(List<Application> group) {
        Internship offer = group.get(0).getInternship();
        List<Map<String, Object>> candidates = new ArrayList<>();
        for (Application a : group) {
            Map<String, Object> c = new HashMap<>();
            c.put("id", a.getId());
            c.put("name", a.getStudent().getFirstname() + " " + a.getStudent().getLastname());
            c.put("skills", a.getStudent().getSkills());
            candidates.add(c);
        }

        // Classement IA ; si Python est arrêté, on garde le score enregistré
        Map<Object, Map<String, Object>> ranking = new HashMap<>();
        try {
            for (Map<String, Object> r : aiClient.rankCandidates(offer.getRequiredSkills(), candidates)) {
                ranking.put(((Number) r.get("id")).longValue(), r);
            }
        } catch (ApiException ignored) {
            // classement indisponible
        }

        List<Map<String, Object>> views = new ArrayList<>();
        for (Application a : group) {
            Map<String, Object> view = Views.application(a);
            Map<String, Object> r = ranking.get(a.getId());
            if (r != null) {
                view.put("score", r.get("score"));
                view.put("matchedSkills", r.get("matchedSkills"));
                view.put("missingSkills", r.get("missingSkills"));
                view.put("explanation", r.get("explanation"));
            }
            views.add(view);
        }
        return views;
    }

    private double score(Map<String, Object> view) {
        Object s = view.get("score");
        return s instanceof Number n ? n.doubleValue() : -1;
    }

    /** Acceptation ou refus d'une candidature (l'étudiant est notifié). */
    public Map<String, Object> decide(Long userId, Long applicationId, ApplicationStatus status) {
        Application application = applicationRepository.findById(applicationId)
            .filter(a -> a.getInternship().getOwner() != null
                && a.getInternship().getOwner().getId().equals(userId))
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Application not found"));

        application.setStatus(status);
        applicationRepository.save(application);

        String word = status == ApplicationStatus.ACCEPTED ? "accepted" : status == ApplicationStatus.REJECTED
            ? "declined" : "set back to pending";
        userRepository.findByStudentId(application.getStudent().getId()).ifPresent(student ->
            notificationService.notify(student, "Your application to \"" + application.getInternship().getTitle()
                + "\" (" + application.getInternship().getCompany() + ") was " + word + "."));

        activityService.log(recruiter(userId).getEmail(), "APPLICATION_" + status,
            application.getStudent().getFirstname() + " " + application.getStudent().getLastname()
                + " — " + application.getInternship().getTitle());
        return Views.application(application);
    }

    /** Profil d'un candidat : visible seulement s'il a postulé à une offre du recruteur. */
    public Map<String, Object> candidate(Long userId, Long studentId) {
        if (!applicationRepository.existsByStudentIdAndInternshipOwnerId(studentId, userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This student did not apply to your offers");
        }
        return applicationRepository.findByStudentIdOrderByCreatedAtDesc(studentId).stream()
            .findFirst()
            .map(a -> Views.student(a.getStudent()))
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Candidate not found"));
    }

    // ---------- Statistiques ----------

    public Map<String, Object> stats(Long userId) {
        List<Internship> offers = internshipRepository.findByOwnerId(userId);
        List<Application> applications = applicationRepository.findByInternshipOwnerIdOrderByCreatedAtDesc(userId);

        Map<String, Long> perOffer = new LinkedHashMap<>();
        for (Internship offer : offers) {
            perOffer.put(offer.getTitle(), applications.stream()
                .filter(a -> a.getInternship().getId().equals(offer.getId())).count());
        }

        double average = applications.stream()
            .filter(a -> a.getScore() != null)
            .mapToDouble(Application::getScore)
            .average().orElse(0);

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("offers", offers.size());
        stats.put("applications", applications.size());
        stats.put("pending", count(applications, ApplicationStatus.PENDING));
        stats.put("accepted", count(applications, ApplicationStatus.ACCEPTED));
        stats.put("rejected", count(applications, ApplicationStatus.REJECTED));
        stats.put("averageScore", Math.round(average * 10) / 10.0);
        stats.put("applicationsPerOffer", perOffer);
        return stats;
    }

    private long count(List<Application> list, ApplicationStatus status) {
        return list.stream().filter(a -> a.getStatus() == status).count();
    }

    private Internship ownOffer(Long userId, Long offerId) {
        return internshipRepository.findById(offerId)
            .filter(o -> o.getOwner() != null && o.getOwner().getId().equals(userId))
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Offer not found"));
    }

    private User recruiter(Long userId) {
        return userRepository.findById(userId)
            .filter(u -> u.getCompany() != null)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Recruiter not found"));
    }
}
