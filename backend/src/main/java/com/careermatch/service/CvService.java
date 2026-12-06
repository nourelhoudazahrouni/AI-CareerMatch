package com.careermatch.service;

import com.careermatch.exception.ApiException;
import com.careermatch.model.Internship;
import com.careermatch.model.Role;
import com.careermatch.model.Student;
import com.careermatch.repository.ApplicationRepository;
import com.careermatch.repository.InternshipRepository;
import com.careermatch.repository.StudentRepository;
import com.careermatch.security.SessionUser;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * CV des étudiants :
 *  - vérification (PDF uniquement, 5 Mo maximum, vrai contenu PDF)
 *  - stockage hors du dossier public (dossier "uploads/cv")
 *  - analyse par le service IA (compétences détectées)
 *  - accès protégé : l'étudiant lui-même, l'admin, ou un recruteur à qui il a postulé
 */
@Service
public class CvService {

    private static final long MAX_SIZE = 5L * 1024 * 1024;

    private final StudentRepository studentRepository;
    private final InternshipRepository internshipRepository;
    private final ApplicationRepository applicationRepository;
    private final AiClient aiClient;
    private final ActivityService activityService;
    private final Path folder;

    public CvService(StudentRepository studentRepository,
                     InternshipRepository internshipRepository,
                     ApplicationRepository applicationRepository,
                     AiClient aiClient,
                     ActivityService activityService,
                     @Value("${app.upload-dir:uploads}") String uploadDir) {
        this.studentRepository = studentRepository;
        this.internshipRepository = internshipRepository;
        this.applicationRepository = applicationRepository;
        this.aiClient = aiClient;
        this.activityService = activityService;
        this.folder = Paths.get(uploadDir, "cv").toAbsolutePath();
    }

    /** Enregistre le CV puis renvoie les compétences détectées (non enregistrées
     *  dans le profil : l'étudiant les valide d'abord). */
    public Map<String, Object> upload(Long studentId, MultipartFile file) {
        byte[] content = validate(file);
        Student student = findStudent(studentId);

        try {
            Files.createDirectories(folder);
            Path target = folder.resolve("cv-student-" + studentId + ".pdf");
            Files.write(target, content);
            student.setCvPath(target.toString());
            student.setCvUploadedAt(LocalDateTime.now());
            studentRepository.save(student);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "The CV could not be saved");
        }

        activityService.log(student.getEmail(), "CV_UPLOADED", "CV imported (" + content.length / 1024 + " KB)");

        Map<String, Object> analysis = aiClient.analyzeCv(
            "cv.pdf", Base64.getEncoder().encodeToString(content), knownSkills());

        Map<String, Object> result = new LinkedHashMap<>(analysis);
        result.put("currentSkills", student.getSkills());
        return result;
    }

    /** Renvoie le PDF si l'utilisateur connecté a le droit de le voir. */
    public byte[] download(Long studentId, SessionUser user) {
        boolean allowed = user.role() == Role.ADMIN
            || (user.role() == Role.STUDENT && studentId.equals(user.studentId()))
            || (user.role() == Role.RECRUITER
                && applicationRepository.existsByStudentIdAndInternshipOwnerId(studentId, user.userId()));

        if (!allowed) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not allowed to see this CV");
        }

        Student student = findStudent(studentId);
        if (student.getCvPath() == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "This student has not uploaded a CV");
        }

        try {
            return Files.readAllBytes(Paths.get(student.getCvPath()));
        } catch (IOException e) {
            throw new ApiException(HttpStatus.NOT_FOUND, "The CV file was not found on the server");
        }
    }

    /** Supprime le fichier CV d'un étudiant (utilisé à la suppression du compte). */
    public void deleteFile(Student student) {
        if (student.getCvPath() != null) {
            try {
                Files.deleteIfExists(Paths.get(student.getCvPath()));
            } catch (IOException ignored) {
                // fichier déjà absent : rien à faire
            }
        }
    }

    // Vérifie extension, type, taille et signature "%PDF"
    private byte[] validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please choose a PDF file");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (!name.endsWith(".pdf")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only PDF files are accepted");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The PDF must be 5 MB or less");
        }

        try {
            byte[] content = file.getBytes();
            if (content.length < 4 || !new String(Arrays.copyOf(content, 4)).equals("%PDF")) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "The file is not a valid PDF");
            }
            return content;
        } catch (IOException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The file could not be read");
        }
    }

    // Compétences des offres en base : aide à reconnaître des compétences "maison"
    private List<String> knownSkills() {
        return internshipRepository.findAll().stream()
            .map(Internship::getRequiredSkills)
            .filter(s -> s != null)
            .flatMap(s -> Arrays.stream(s.split(",")))
            .map(String::trim)
            .filter(s -> s.length() > 1)
            .distinct()
            .toList();
    }

    private Student findStudent(Long id) {
        return studentRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
    }
}
