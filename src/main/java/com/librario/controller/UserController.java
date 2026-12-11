package com.librario.controller;

import com.librario.entity.User;
import com.librario.service.AuthService;
import com.librario.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.List;
import java.util.Map;

@RestController
@PreAuthorize("hasRole('ADMIN')")
@RequestMapping("/api/users")
public class UserController {

    @Autowired private UserService userService;
    @Autowired private AuthService authService;
    @Autowired private com.librario.repository.UserRepository userRepository;

    @PreAuthorize("permitAll()")
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        try {
            AuthService.AuthResponse r = authService.login(
                    body.get("email"), body.get("password"));
            return ResponseEntity.ok(Map.of(
                    "id", r.id(), "name", r.name(),
                    "email", r.email(), "role", r.role(), "token", r.token()));
        } catch (Exception e) {
            return ResponseEntity.status(401)
                    .body(Map.of("error", "Invalid email or password"));
        }
    }

    @PreAuthorize("permitAll()")
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> body) {
        try {
            // Public self-registration is restricted to MEMBER accounts.
            // Staff accounts must be created through an authenticated staff workflow.
            User.Role role = User.Role.MEMBER;
            AuthService.AuthResponse r = authService.register(
                    body.get("name"), body.get("email"),
                    body.get("password"), role);
            return ResponseEntity.ok(Map.of(
                    "id", r.id(), "name", r.name(),
                    "email", r.email(), "role", r.role(), "token", r.token()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping
    public List<User> getAllUsers() { return userService.getAllUsers(); }

    @GetMapping("/count")
    public long getCount() { return userService.getAllUsers().size(); }

    @GetMapping("/counts")
    public Map<String, Long> getCounts() { return userService.getCounts(); }

    @GetMapping("/admins")
    public List<User> getAdmins() { return userService.getAllAdmins(); }

    @GetMapping("/librarians")
    public List<User> getLibrarians() { return userService.getAllLibrarians(); }

    @GetMapping("/members")
    public List<User> getMembers() { return userService.getAllMembers(); }

    @GetMapping("/{id}")
    public User getUserById(@PathVariable Long id) { return userService.getUserById(id); }

    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    @GetMapping("/by-email")
    public ResponseEntity<?> getUserByEmail(@RequestParam String email) {
        try {
            return ResponseEntity.ok(userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found")));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PutMapping("/{id}/subscription")
    public User updateSubscription(@PathVariable Long id,
                                   @RequestBody Map<String, String> body) {
        return userService.updateSubscription(id, body.get("plan"));
    }

    @PutMapping("/{id}/toggle")
    public User toggleActive(@PathVariable Long id) {
        return userService.toggleUserActive(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.ok(Map.of("message", "User deleted"));
    }
}