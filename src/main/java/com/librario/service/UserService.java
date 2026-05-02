package com.librario.service;

import com.librario.entity.User;
import com.librario.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;   // ✅ FIXED
import java.util.List;
import java.util.Map;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    public User addUser(User user) {
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        user.setJoinedDate(LocalDate.now().toString());

        if (user.getSubscriptionPlan() == null) {
            user.setSubscriptionPlan("FREE");
        }

        return userRepository.save(user);
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public List<User> getAllAdmins() {
        return userRepository.findByRole(User.Role.ADMIN);
    }

    public List<User> getAllLibrarians() {
        return userRepository.findByRole(User.Role.LIBRARIAN);
    }

    public List<User> getAllMembers() {
        return userRepository.findByRole(User.Role.MEMBER);
    }

    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public User updateSubscription(Long id, String plan) {
        User user = getUserById(id);
        user.setSubscriptionPlan(plan);
        return userRepository.save(user);
    }

    public User toggleUserActive(Long id) {
        User user = getUserById(id);
        user.setActive(!user.isActive());
        return userRepository.save(user);
    }

    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    public Map<String, Long> getCounts() {
        return Map.of(
                "admins", (long) userRepository.findByRole(User.Role.ADMIN).size(),
                "librarians", (long) userRepository.findByRole(User.Role.LIBRARIAN).size(),
                "members", (long) userRepository.findByRole(User.Role.MEMBER).size(),
                "total", userRepository.count()
        );
    }
}