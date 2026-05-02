package com.librario.repository;

import com.librario.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<User> findByResetToken(String resetToken);

    long countByRole(User.Role role);

    // ✅ SINGLE ROLE (used in UserService)
    List<User> findByRole(User.Role role);

    // ✅ MULTIPLE ROLES (THIS FIXES YOUR ERROR)
    List<User> findByRoleIn(List<User.Role> roles);
}