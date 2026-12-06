package com.careermatch.config;

import com.careermatch.model.Application;
import com.careermatch.model.ApplicationStatus;
import com.careermatch.model.Company;
import com.careermatch.model.Internship;
import com.careermatch.model.Role;
import com.careermatch.model.Student;
import com.careermatch.model.User;
import com.careermatch.repository.ApplicationRepository;
import com.careermatch.repository.CompanyRepository;
import com.careermatch.repository.InternshipRepository;
import com.careermatch.repository.StudentRepository;
import com.careermatch.repository.UserRepository;
import com.careermatch.security.PasswordHasher;
import com.careermatch.service.ActivityService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Données de démonstration insérées au démarrage, UNIQUEMENT si les tables
 * sont vides. Désactivable avec app.seed-data=false.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final InternshipRepository internshipRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final ApplicationRepository applicationRepository;
    private final ActivityService activityService;
    private final JdbcTemplate jdbcTemplate;
    private final boolean seedData;

    public DataInitializer(
            InternshipRepository internshipRepository,
            StudentRepository studentRepository,
            UserRepository userRepository,
            CompanyRepository companyRepository,
            ApplicationRepository applicationRepository,
            ActivityService activityService,
            JdbcTemplate jdbcTemplate,
            @Value("${app.seed-data:true}") boolean seedData) {

        this.internshipRepository = internshipRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.applicationRepository = applicationRepository;
        this.activityService = activityService;
        this.jdbcTemplate = jdbcTemplate;
        this.seedData = seedData;
    }

    @Override
    public void run(String... args) {
        widenColumns();

        if (!seedData) {
            return;
        }

        if (internshipRepository.count() == 0) {
            internshipRepository.saveAll(List.of(
                new Internship("Java Backend Developer Intern", "TechNova", "Tunis",
                    "Java, Spring Boot, MySQL, REST API, Git"),
                new Internship("Full-Stack Web Intern", "Carthage Digital", "Tunis - Lac 2",
                    "JavaScript, React, Node.js, HTML, CSS"),
                new Internship("Data Analyst Intern", "DataPulse", "Tunis",
                    "Python, SQL, Power BI, Excel"),
                new Internship("Machine Learning Intern", "NeuroLab AI", "Tunis",
                    "Python, Machine Learning, TensorFlow, Pandas"),
                new Internship("Laravel Developer Intern", "Medina Soft", "Sousse",
                    "PHP, Laravel, MySQL, HTML, CSS"),
                new Internship("Mobile Developer Intern", "AppForge", "Sfax",
                    "Flutter, Dart, Firebase, Git"),
                new Internship("DevOps Intern", "CloudWave", "Tunis",
                    "Linux, Docker, Kubernetes, CI/CD, Git"),
                new Internship("Business Intelligence Intern", "SmartBank Solutions", "Tunis",
                    "SQL, Talend, Power BI, Data Warehouse"),
                new Internship("Embedded Software Intern", "EmbedSys", "Ariana",
                    "C, C++, Linux, Embedded Systems"),
                new Internship(".NET Developer Intern", "BlueByte", "Tunis",
                    "C#, ASP.NET, SQL Server, Angular")
            ));
        }

        if (studentRepository.count() == 0) {
            studentRepository.saveAll(List.of(
                new Student("Sami", "Trabelsi", "sami.trabelsi@example.com",
                    "Java, Spring Boot, MySQL, Git"),
                new Student("Yasmine", "Ben Ali", "yasmine.benali@example.com",
                    "Python, SQL, Power BI, Machine Learning"),
                new Student("Omar", "Gharbi", "omar.gharbi@example.com",
                    "JavaScript, React, HTML, CSS")
            ));
        }

        // Comptes de démonstration (créés une seule fois)
        if (!userRepository.existsByEmailIgnoreCase("admin@careermatch.com")) {
            userRepository.save(new User("admin@careermatch.com",
                PasswordHasher.hash("admin123"), Role.ADMIN, null));
        }

        studentRepository.findByEmailIgnoreCase("sami.trabelsi@example.com")
            .filter(student -> userRepository.findByStudentId(student.getId()).isEmpty())
            .ifPresent(student -> userRepository.save(new User(student.getEmail(),
                PasswordHasher.hash("student123"), Role.STUDENT, student)));

        // Recruteurs de démonstration : leur entreprise + leurs offres existantes
        recruiter("recruiter@technova.com", "TechNova", "Software development", "Tunis",
            "https://technova.example.com");
        recruiter("hr@datapulse.com", "DataPulse", "Data & Business Intelligence", "Tunis", null);

        // Quelques candidatures pour que les tableaux de bord ne soient pas vides
        if (applicationRepository.count() == 0) {
            apply("sami.trabelsi@example.com", "Java Backend Developer Intern", 84.4,
                "I build REST APIs with Spring Boot and MySQL in my university projects.");
            apply("omar.gharbi@example.com", "Java Backend Developer Intern", 0.0, "");
            apply("yasmine.benali@example.com", "Data Analyst Intern", 72.9,
                "Power BI and SQL are my favourite tools.");
            applicationRepository.findAll().stream()
                .filter(a -> a.getStudent().getEmail().startsWith("yasmine"))
                .findFirst()
                .ifPresent(a -> {
                    a.setStatus(ApplicationStatus.ACCEPTED);
                    applicationRepository.save(a);
                });
            activityService.log("system", "DEMO_DATA", "Demo companies, offers and applications created");
        }

        expandDemoData();
    }

    // ---------------------------------------------------------------
    // Jeu de démonstration enrichi : chaque entreprise a un recruteur et
    // plusieurs offres, plus d'étudiants et de candidatures.
    // Idempotent : n'ajoute que ce qui manque (relançable sans doublons).
    // ---------------------------------------------------------------

    /** Entreprise de démo : nom, e-mail du recruteur, secteur, ville, offres supplémentaires. */
    private record DemoCompany(String name, String email, String sector, String location, String[][] offers) {}

    private void expandDemoData() {
        List<DemoCompany> companies = List.of(
            new DemoCompany("TechNova", "recruiter@technova.com", "Software development", "Tunis", new String[][] {
                {"Spring Boot Microservices Intern", "Java, Spring Boot, Docker, Kafka, PostgreSQL"},
                {"QA Automation Intern", "Java, Selenium, JUnit, Git"}}),
            new DemoCompany("Carthage Digital", "hr@carthagedigital.com", "Web agency", "Tunis - Lac 2", new String[][] {
                {"Frontend React Intern", "JavaScript, TypeScript, React, CSS"},
                {"UI/UX Design Intern", "Figma, UX Design, HTML, CSS"}}),
            new DemoCompany("DataPulse", "hr@datapulse.com", "Data & Business Intelligence", "Tunis", new String[][] {
                {"Data Engineering Intern", "Python, SQL, Apache Spark, Airflow"},
                {"Power BI Reporting Intern", "Power BI, DAX, Excel, SQL"}}),
            new DemoCompany("NeuroLab AI", "hr@neurolab.ai", "Artificial intelligence", "Tunis", new String[][] {
                {"NLP Intern", "Python, NLP, PyTorch, Transformers"},
                {"Computer Vision Intern", "Python, OpenCV, PyTorch, Deep Learning"}}),
            new DemoCompany("Medina Soft", "hr@medinasoft.com", "Web development", "Sousse", new String[][] {
                {"PHP Symfony Intern", "PHP, Symfony, MySQL, Git"},
                {"WordPress Developer Intern", "PHP, WordPress, HTML, CSS"}}),
            new DemoCompany("AppForge", "hr@appforge.com", "Mobile apps", "Sfax", new String[][] {
                {"Android Developer Intern", "Java, Kotlin, Android, Firebase"},
                {"iOS Developer Intern", "Swift, iOS, Xcode, Git"}}),
            new DemoCompany("CloudWave", "hr@cloudwave.com", "Cloud & DevOps", "Tunis", new String[][] {
                {"Cloud Engineer Intern", "AWS, Linux, Terraform, Docker"},
                {"Site Reliability Intern", "Linux, Python, Prometheus, Kubernetes"}}),
            new DemoCompany("SmartBank Solutions", "hr@smartbank.com", "Fintech", "Tunis", new String[][] {
                {"SAP Business Analyst Intern", "SAP, Business Analysis, SQL, Excel"},
                {"Java Banking Backend Intern", "Java, Spring Boot, Oracle, REST API"}}),
            new DemoCompany("EmbedSys", "hr@embedsys.com", "Embedded systems", "Ariana", new String[][] {
                {"IoT Developer Intern", "C, IoT, MQTT, Raspberry Pi"},
                {"Firmware Intern", "C, Embedded Systems, RTOS, Git"}}),
            new DemoCompany("BlueByte", "hr@bluebyte.com", ".NET solutions", "Tunis", new String[][] {
                {"Angular Frontend Intern", "Angular, TypeScript, HTML, CSS"},
                {"Azure .NET Intern", "C#, .NET, Azure, SQL Server"}})
        );

        // 1. Un recruteur par entreprise (il récupère les offres existantes) + offres supplémentaires
        for (DemoCompany c : companies) {
            recruiter(c.email(), c.name(), c.sector(), c.location(), null);
            User owner = userRepository.findByEmailIgnoreCase(c.email()).orElse(null);
            if (owner == null) continue;
            for (String[] o : c.offers()) {
                boolean exists = internshipRepository.findByCompanyIgnoreCase(c.name()).stream()
                    .anyMatch(i -> i.getTitle().equalsIgnoreCase(o[0]));
                if (exists) continue;
                Internship offer = new Internship(o[0], c.name(), c.location(), o[1]);
                offer.setOwner(owner);
                offer.setCreatedAt(LocalDateTime.now());
                offer.setDescription("Join the " + c.name() + " team for a 4 to 6 month internship as "
                    + o[0].replace(" Intern", "") + ". You will work on real projects with a mentor.");
                internshipRepository.save(offer);
            }
        }

        // 2. Étudiants supplémentaires (mot de passe : student123)
        String[][] students = {
            {"Yasmine", "Ben Ali", "yasmine.benali@example.com", "Python, SQL, Power BI, Machine Learning"},
            {"Omar", "Gharbi", "omar.gharbi@example.com", "JavaScript, React, HTML, CSS"},
            {"Ines", "Mansouri", "ines.mansouri@example.com", "Python, Machine Learning, Pandas, TensorFlow, SQL"},
            {"Karim", "Jaziri", "karim.jaziri@example.com", "PHP, Laravel, MySQL, HTML, CSS, Git"},
            {"Nour", "Hammami", "nour.hammami@example.com", "Flutter, Dart, Firebase, Kotlin"},
            {"Ahmed", "Ben Salem", "ahmed.bensalem@example.com", "Linux, Docker, Kubernetes, Git, Python"},
            {"Salma", "Chaabane", "salma.chaabane@example.com", "C, C++, Linux, Embedded Systems, IoT"},
            {"Mehdi", "Ferchichi", "mehdi.ferchichi@example.com", "C#, .NET, SQL Server, Angular, TypeScript"},
            {"Rania", "Bouzid", "rania.bouzid@example.com", "SQL, Power BI, Excel, Talend, DAX"},
            {"Youssef", "Khelifi", "youssef.khelifi@example.com", "JavaScript, TypeScript, React, Node.js, CSS"}
        };
        for (String[] s : students) {
            Student student = studentRepository.findByEmailIgnoreCase(s[2])
                .orElseGet(() -> studentRepository.save(new Student(s[0], s[1], s[2], s[3])));
            if (userRepository.findByStudentId(student.getId()).isEmpty()
                    && !userRepository.existsByEmailIgnoreCase(s[2])) {
                userRepository.save(new User(s[2], PasswordHasher.hash("student123"), Role.STUDENT, student));
            }
        }

        // 3. Candidatures variées (statut : P = en attente, A = acceptée, R = refusée)
        String[][] applications = {
            {"sami.trabelsi@example.com", "Spring Boot Microservices Intern", "P"},
            {"sami.trabelsi@example.com", "Java Banking Backend Intern", "A"},
            {"yasmine.benali@example.com", "Power BI Reporting Intern", "P"},
            {"yasmine.benali@example.com", "Machine Learning Intern", "R"},
            {"omar.gharbi@example.com", "Frontend React Intern", "A"},
            {"omar.gharbi@example.com", "Full-Stack Web Intern", "P"},
            {"ines.mansouri@example.com", "Machine Learning Intern", "A"},
            {"ines.mansouri@example.com", "NLP Intern", "P"},
            {"ines.mansouri@example.com", "Data Engineering Intern", "P"},
            {"karim.jaziri@example.com", "Laravel Developer Intern", "P"},
            {"karim.jaziri@example.com", "PHP Symfony Intern", "A"},
            {"nour.hammami@example.com", "Mobile Developer Intern", "P"},
            {"nour.hammami@example.com", "Android Developer Intern", "P"},
            {"ahmed.bensalem@example.com", "DevOps Intern", "A"},
            {"ahmed.bensalem@example.com", "Site Reliability Intern", "P"},
            {"ahmed.bensalem@example.com", "Cloud Engineer Intern", "R"},
            {"salma.chaabane@example.com", "Embedded Software Intern", "P"},
            {"salma.chaabane@example.com", "IoT Developer Intern", "A"},
            {"mehdi.ferchichi@example.com", ".NET Developer Intern", "P"},
            {"mehdi.ferchichi@example.com", "Angular Frontend Intern", "P"},
            {"rania.bouzid@example.com", "Business Intelligence Intern", "A"},
            {"rania.bouzid@example.com", "Data Analyst Intern", "P"},
            {"rania.bouzid@example.com", "Power BI Reporting Intern", "R"},
            {"youssef.khelifi@example.com", "Frontend React Intern", "P"},
            {"youssef.khelifi@example.com", "Full-Stack Web Intern", "A"},
            {"youssef.khelifi@example.com", "QA Automation Intern", "R"}
        };
        int added = 0;
        for (String[] a : applications) {
            Student student = studentRepository.findByEmailIgnoreCase(a[0]).orElse(null);
            Internship offer = internshipRepository.findAll().stream()
                .filter(i -> i.getTitle().equalsIgnoreCase(a[1])).findFirst().orElse(null);
            if (student == null || offer == null
                    || applicationRepository.existsByStudentIdAndInternshipId(student.getId(), offer.getId())) {
                continue;
            }
            Application application = new Application(student, offer,
                coverage(student.getSkills(), offer.getRequiredSkills()),
                "I am motivated to join " + offer.getCompany() + " and apply my skills on real projects.");
            application.setStatus(switch (a[2]) {
                case "A" -> ApplicationStatus.ACCEPTED;
                case "R" -> ApplicationStatus.REJECTED;
                default -> ApplicationStatus.PENDING;
            });
            applicationRepository.save(application);
            added++;
        }
        if (added > 0) {
            activityService.log("system", "DEMO_DATA", added + " demo applications added");
        }
    }

    /** Score de démonstration : % des compétences requises que l'étudiant possède. */
    private double coverage(String studentSkills, String requiredSkills) {
        java.util.Set<String> have = new java.util.HashSet<>();
        for (String s : studentSkills.split(",")) have.add(s.trim().toLowerCase());
        String[] required = requiredSkills.split(",");
        long matched = java.util.Arrays.stream(required).filter(r -> have.contains(r.trim().toLowerCase())).count();
        return Math.round(matched * 1000.0 / required.length) / 10.0;
    }

    // Crée l'entreprise et le compte recruteur, et lui attribue les offres de son entreprise
    private void recruiter(String email, String companyName, String sector, String location, String website) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        Company company = new Company(companyName, sector, location);
        company.setWebsite(website);
        company.setDescription(companyName + " welcomes interns every year to work on real projects.");
        company = companyRepository.save(company);

        User recruiter = new User(email, PasswordHasher.hash("recruiter123"), Role.RECRUITER, null);
        recruiter.setCompany(company);
        recruiter = userRepository.save(recruiter);

        for (Internship offer : internshipRepository.findByCompanyIgnoreCase(companyName)) {
            if (offer.getOwner() == null) {
                offer.setOwner(recruiter);
                if (offer.getCreatedAt() == null) {
                    offer.setCreatedAt(LocalDateTime.now());
                }
                if (offer.getDescription() == null) {
                    offer.setDescription("Join the " + companyName + " team for a 4 to 6 month internship. "
                        + "You will work on real projects with a mentor.");
                }
                internshipRepository.save(offer);
            }
        }
    }

    private void apply(String studentEmail, String offerTitle, double score, String message) {
        studentRepository.findByEmailIgnoreCase(studentEmail).ifPresent(student ->
            internshipRepository.findAll().stream()
                .filter(i -> i.getTitle().equals(offerTitle))
                .findFirst()
                .ifPresent(offer -> applicationRepository.save(new Application(student, offer, score, message))));
    }

    // Les tables créées par les versions précédentes limitent les compétences à 255
    // caractères ; Hibernate n'agrandit pas une colonne existante, on le fait ici.
    private void widenColumns() {
        for (String sql : List.of(
                "ALTER TABLE students MODIFY skills VARCHAR(1000)",
                "ALTER TABLE internships MODIFY required_skills VARCHAR(1000)")) {
            try {
                jdbcTemplate.execute(sql);
            } catch (RuntimeException ignored) {
                // base différente de MySQL ou colonne déjà correcte
            }
        }
    }
}
