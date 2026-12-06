package com.careermatch.service;

import com.careermatch.model.Student;
import com.careermatch.repository.ApplicationRepository;
import com.careermatch.repository.FavoriteRepository;
import com.careermatch.repository.NotificationRepository;
import com.careermatch.repository.StudentRepository;
import com.careermatch.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final ApplicationRepository applicationRepository;
    private final FavoriteRepository favoriteRepository;
    private final NotificationRepository notificationRepository;
    private final CvService cvService;

    public StudentService(StudentRepository studentRepository,
                          UserRepository userRepository,
                          ApplicationRepository applicationRepository,
                          FavoriteRepository favoriteRepository,
                          NotificationRepository notificationRepository,
                          CvService cvService) {
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
        this.favoriteRepository = favoriteRepository;
        this.notificationRepository = notificationRepository;
        this.cvService = cvService;
    }

    public List<Student> getAllStudents() {
        return studentRepository.findAll();
    }

    public Student getStudentById(Long id) {
        return studentRepository.findById(id).orElse(null);
    }

    public Student addStudent(Student student) {
        return studentRepository.save(student);
    }

    public Student updateStudent(Long id, Student student) {
        Student existing = studentRepository.findById(id).orElse(null);

        if (existing == null) {
            return null;
        }

        existing.setFirstname(student.getFirstname());
        existing.setLastname(student.getLastname());
        existing.setEmail(student.getEmail());
        existing.setSkills(student.getSkills());

        // Garde l'email de connexion identique à celui de la fiche
        userRepository.findByStudentId(id).ifPresent(user -> {
            user.setEmail(student.getEmail());
            userRepository.save(user);
        });

        return studentRepository.save(existing);
    }

    @Transactional
    public boolean deleteStudent(Long id) {
        Student student = studentRepository.findById(id).orElse(null);
        if (student == null) {
            return false;
        }

        // Supprime d'abord tout ce qui dépend de l'étudiant :
        // candidatures, favoris, notifications, compte de connexion, fichier CV
        applicationRepository.deleteByStudentId(id);
        favoriteRepository.deleteByStudentId(id);
        userRepository.findByStudentId(id).ifPresent(user -> {
            notificationRepository.deleteByUserId(user.getId());
            userRepository.delete(user);
        });
        cvService.deleteFile(student);

        studentRepository.delete(student);
        return true;
    }
}
