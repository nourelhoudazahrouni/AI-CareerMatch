package com.careermatch.service;

import com.careermatch.dto.Views;
import com.careermatch.exception.ApiException;
import com.careermatch.model.Application;
import com.careermatch.model.ApplicationStatus;
import com.careermatch.model.Internship;
import com.careermatch.model.Role;
import com.careermatch.model.User;
import com.careermatch.repository.ActivityLogRepository;
import com.careermatch.repository.ApplicationRepository;
import com.careermatch.repository.CompanyRepository;
import com.careermatch.repository.InternshipRepository;
import com.careermatch.repository.StudentRepository;
import com.careermatch.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Espace administrateur : indicateurs (KPI), données des graphiques,
 * comptes, entreprises, candidatures et historique d'activité.
 */
@Service
public class AdminService {

    private final StudentRepository studentRepository;
    private final InternshipRepository internshipRepository;
    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final ApplicationRepository applicationRepository;
    private final ActivityLogRepository activityLogRepository;
    private final RecruiterService recruiterService;
    private final ActivityService activityService;

    public AdminService(StudentRepository studentRepository,
                        InternshipRepository internshipRepository,
                        UserRepository userRepository,
                        CompanyRepository companyRepository,
                        ApplicationRepository applicationRepository,
                        ActivityLogRepository activityLogRepository,
                        RecruiterService recruiterService,
                        ActivityService activityService) {
        this.studentRepository = studentRepository;
        this.internshipRepository = internshipRepository;
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.applicationRepository = applicationRepository;
        this.activityLogRepository = activityLogRepository;
        this.recruiterService = recruiterService;
        this.activityService = activityService;
    }

    /** Indicateurs clés (KPI). */
    public Map<String, Object> stats() {
        List<Internship> internships = internshipRepository.findAll();
        List<Application> applications = applicationRepository.findAll();

        long accepted = applicationRepository.countByStatus(ApplicationStatus.ACCEPTED);
        long rejected = applicationRepository.countByStatus(ApplicationStatus.REJECTED);
        long decided = accepted + rejected;
        double averageScore = applications.stream()
            .filter(a -> a.getScore() != null)
            .mapToDouble(Application::getScore).average().orElse(0);

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("students", studentRepository.count());
        stats.put("studentAccounts", userRepository.countByRole(Role.STUDENT));
        stats.put("recruiters", userRepository.countByRole(Role.RECRUITER));
        stats.put("internships", (long) internships.size());
        stats.put("companies", internships.stream()
            .map(i -> i.getCompany().trim().toLowerCase()).distinct().count());
        stats.put("applications", (long) applications.size());
        stats.put("pending", applicationRepository.countByStatus(ApplicationStatus.PENDING));
        stats.put("accepted", accepted);
        stats.put("rejected", rejected);
        stats.put("acceptanceRate", decided == 0 ? 0 : Math.round(accepted * 1000.0 / decided) / 10.0);
        stats.put("averageScore", Math.round(averageScore * 10) / 10.0);
        stats.put("inactiveAccounts", userRepository.findAll().stream().filter(u -> !u.isActive()).count());
        return stats;
    }

    /** Données des graphiques Chart.js. */
    public Map<String, Object> charts() {
        List<Internship> internships = internshipRepository.findAll();

        // Compétences les plus demandées dans les offres
        Map<String, Integer> skills = new LinkedHashMap<>();
        Map<String, String> labels = new LinkedHashMap<>();
        for (Internship offer : internships) {
            for (String raw : offer.getRequiredSkills().split(",")) {
                String label = raw.trim();
                if (label.isEmpty()) continue;
                String key = label.toLowerCase();
                labels.putIfAbsent(key, label);
                skills.merge(key, 1, Integer::sum);
            }
        }
        Map<String, Integer> topSkills = new LinkedHashMap<>();
        skills.entrySet().stream()
            .sorted((a, b) -> b.getValue() - a.getValue())
            .limit(10)
            .forEach(e -> topSkills.put(labels.get(e.getKey()), e.getValue()));

        // Offres par entreprise
        Map<String, Integer> perCompany = new TreeMap<>();
        internships.forEach(i -> perCompany.merge(i.getCompany(), 1, Integer::sum));

        // Candidatures par statut
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (ApplicationStatus status : ApplicationStatus.values()) {
            byStatus.put(status.name(), applicationRepository.countByStatus(status));
        }

        // Inscriptions des 14 derniers jours
        Map<String, Integer> registrations = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();
        for (int d = 13; d >= 0; d--) {
            registrations.put(today.minusDays(d).toString(), 0);
        }
        for (User u : userRepository.findAll()) {
            if (u.getCreatedAt() != null) {
                registrations.computeIfPresent(u.getCreatedAt().toLocalDate().toString(), (k, v) -> v + 1);
            }
        }

        Map<String, Object> charts = new LinkedHashMap<>();
        charts.put("topSkills", topSkills);
        charts.put("offersPerCompany", perCompany);
        charts.put("applicationsByStatus", byStatus);
        charts.put("registrations", registrations);
        return charts;
    }

    // ---------- Comptes ----------

    public List<Map<String, Object>> users() {
        return userRepository.findAll().stream().map(Views::user).toList();
    }

    public Map<String, Object> setActive(Long userId, boolean active, String adminEmail) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account not found"));
        if (user.getRole() == Role.ADMIN) {
            throw new ApiException(HttpStatus.CONFLICT, "Administrator accounts cannot be deactivated");
        }
        user.setActive(active);
        userRepository.save(user);
        activityService.log(adminEmail, active ? "ACCOUNT_ACTIVATED" : "ACCOUNT_DEACTIVATED", user.getEmail());
        return Views.user(user);
    }

    // ---------- Entreprises ----------

    public List<Map<String, Object>> companies() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (User recruiter : userRepository.findByRole(Role.RECRUITER)) {
            if (recruiter.getCompany() == null) continue;
            Map<String, Object> view = Views.company(recruiter.getCompany());
            view.put("userId", recruiter.getId());
            view.put("email", recruiter.getEmail());
            view.put("active", recruiter.isActive());
            view.put("offers", internshipRepository.findByOwnerId(recruiter.getId()).size());
            view.put("applications",
                applicationRepository.findByInternshipOwnerIdOrderByCreatedAtDesc(recruiter.getId()).size());
            result.add(view);
        }
        return result;
    }

    /** Supprime une entreprise : ses offres, son compte recruteur et l'entreprise. */
    @Transactional
    public void deleteCompany(Long companyId, String adminEmail) {
        User recruiter = userRepository.findByCompanyId(companyId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Company not found"));
        String name = recruiter.getCompany().getName();

        for (Internship offer : internshipRepository.findByOwnerId(recruiter.getId())) {
            recruiterService.deleteOffer(recruiter.getId(), offer.getId());
        }
        userRepository.delete(recruiter);
        companyRepository.deleteById(companyId);
        activityService.log(adminEmail, "COMPANY_DELETED", name);
    }

    // ---------- Candidatures et historique ----------

    public List<Map<String, Object>> applications() {
        return applicationRepository.findAllByOrderByCreatedAtDesc().stream().map(Views::application).toList();
    }

    public List<Map<String, Object>> activity() {
        List<Map<String, Object>> result = new ArrayList<>();
        activityLogRepository.findTop100ByOrderByCreatedAtDesc().forEach(log -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("actor", log.getActor());
            m.put("action", log.getAction());
            m.put("details", log.getDetails());
            m.put("createdAt", log.getCreatedAt());
            result.add(m);
        });
        return result;
    }
}
