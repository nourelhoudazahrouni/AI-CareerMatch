package com.careermatch.service;

import com.careermatch.dto.LoginRequest;
import com.careermatch.dto.RecruiterRegisterRequest;
import com.careermatch.dto.RegisterRequest;
import com.careermatch.exception.ApiException;
import com.careermatch.model.Company;
import com.careermatch.model.Role;
import com.careermatch.model.Student;
import com.careermatch.model.User;
import com.careermatch.repository.CompanyRepository;
import com.careermatch.repository.StudentRepository;
import com.careermatch.repository.UserRepository;
import com.careermatch.security.PasswordHasher;
import com.careermatch.security.SessionUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Inscription (étudiant, entreprise) et connexion des utilisateurs. */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final NotificationService notificationService;
    private final ActivityService activityService;

    public AuthService(UserRepository userRepository,
                       StudentRepository studentRepository,
                       CompanyRepository companyRepository,
                       NotificationService notificationService,
                       ActivityService activityService) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.notificationService = notificationService;
        this.activityService = activityService;
    }

    /** Crée la fiche étudiant + le compte STUDENT. */
    @Transactional
    public SessionUser register(RegisterRequest request) {
        String email = checkEmailFree(request.email());

        // Si l'admin avait déjà créé la fiche de cet étudiant, on la réutilise
        Student student = studentRepository.findByEmailIgnoreCase(email).orElse(new Student());
        student.setFirstname(request.firstname().trim());
        student.setLastname(request.lastname().trim());
        student.setEmail(email);
        student.setSkills(request.skills().trim());
        student = studentRepository.save(student);

        User user = userRepository.save(
            new User(email, PasswordHasher.hash(request.password()), Role.STUDENT, student));

        notificationService.notify(user, "Welcome to AI CareerMatch! Upload your CV to detect your skills automatically.");
        activityService.log(email, "STUDENT_REGISTERED", student.getFirstname() + " " + student.getLastname());
        return toSessionUser(user);
    }

    /** Crée l'entreprise + le compte RECRUITER. */
    @Transactional
    public SessionUser registerRecruiter(RecruiterRegisterRequest request) {
        String email = checkEmailFree(request.email());

        Company company = new Company(request.companyName().trim(), request.sector().trim(), request.location().trim());
        company.setWebsite(request.website());
        company = companyRepository.save(company);

        User user = new User(email, PasswordHasher.hash(request.password()), Role.RECRUITER, null);
        user.setCompany(company);
        user = userRepository.save(user);

        notificationService.notify(user, "Welcome! Publish your first internship offer to start receiving applications.");
        activityService.log(email, "COMPANY_REGISTERED", company.getName());
        return toSessionUser(user);
    }

    /** Vérifie l'email, le mot de passe et que le compte est actif. */
    public SessionUser login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
            .filter(u -> PasswordHasher.matches(request.password(), u.getPasswordHash()))
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Wrong email or password"));

        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This account has been deactivated by the administrator");
        }

        activityService.log(user.getEmail(), "LOGIN", user.getRole().name());
        return toSessionUser(user);
    }

    private String checkEmailFree(String rawEmail) {
        String email = rawEmail.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        return email;
    }

    public static SessionUser toSessionUser(User user) {
        Student student = user.getStudent();
        String name;
        if (student != null) {
            name = student.getFirstname() + " " + student.getLastname();
        } else if (user.getCompany() != null) {
            name = user.getCompany().getName();
        } else {
            name = "Administrator";
        }

        return new SessionUser(
            user.getId(),
            user.getEmail(),
            user.getRole(),
            student != null ? student.getId() : null,
            name
        );
    }
}
