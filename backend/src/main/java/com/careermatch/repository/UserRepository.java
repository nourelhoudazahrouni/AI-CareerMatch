package com.careermatch.repository;

import com.careermatch.model.Role;
import com.careermatch.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findByStudentId(Long studentId);

    long countByRole(Role role);

    List<User> findByRole(Role role);

    Optional<User> findByCompanyId(Long companyId);
}
