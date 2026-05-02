package com.librario.service;

import com.librario.entity.Member;
import com.librario.entity.Notification;
import com.librario.entity.User;
import com.librario.exception.BadRequestException;
import com.librario.exception.ResourceNotFoundException;
import com.librario.repository.MemberRepository;
import com.librario.repository.UserRepository;
import com.librario.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    @Autowired private UserRepository      userRepository;
    @Autowired private PasswordEncoder     passwordEncoder;
    @Autowired private JwtUtil             jwtUtil;
    @Autowired private AuthenticationManager authenticationManager;
    @Autowired private UserDetailsService  userDetailsService;
    @Autowired private EmailService        emailService;
    @Autowired private MemberRepository    memberRepository;
    @Autowired private NotificationService notifService;

    public record AuthResponse(String token, Long id,
                               String name, String email, String role) {}

    public AuthResponse register(String name, String email,
                                 String password, User.Role role) {
        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("Email already registered: " + email);
        }
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(role);
        userRepository.save(user);

        // ── Auto-create Member record when role is MEMBER ──
        if (role == User.Role.MEMBER) {
            Member member = new Member();
            member.setUser(user);
            member.setJoinDate(LocalDate.now());
            member.setExpiryDate(LocalDate.now().plusYears(1));
            member.setPlan(Member.MembershipPlan.STANDARD);
            member.setStatus(Member.MemberStatus.ACTIVE);
            memberRepository.save(member);
        }

        // ── Notify all ADMIN + LIBRARIAN when new member registers ──
        try {
            String title, message;
            Notification.NotificationType type;

            if (role == User.Role.MEMBER) {
                title   = "New Member Registered 👤";
                message = "New member '" + name + "' (" + email + ") has registered.";
                type    = Notification.NotificationType.ACCOUNT;
            } else if (role == User.Role.LIBRARIAN) {
                title   = "New Librarian Added 🧑‍💼";
                message = "New librarian '" + name + "' (" + email + ") has been added.";
                type    = Notification.NotificationType.ACCOUNT;
            } else {
                title   = null;
                message = null;
                type    = null;
            }

            if (title != null) {
                final String  ft = title;
                final String  fm = message;
                final Notification.NotificationType ftype = type;
                // Send to all ADMIN and LIBRARIAN users
                List<User> staff = userRepository.findByRoleIn(
                        List.of(User.Role.ADMIN, User.Role.LIBRARIAN));
                staff.forEach(u -> {
                    try {
                        notifService.create(u.getId(), ft, fm, ftype);
                    } catch (Exception ex) { /* silent */ }
                });
            }
        } catch (Exception e) { /* silent */ }

        UserDetails ud    = userDetailsService.loadUserByUsername(email);
        String      token = jwtUtil.generateToken(ud, role.name());
        return new AuthResponse(token, user.getId(),
                user.getName(), user.getEmail(), user.getRole().name());
    }

    public AuthResponse login(String email, String password) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, password));
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        UserDetails ud    = userDetailsService.loadUserByUsername(email);
        String      token = jwtUtil.generateToken(ud, user.getRole().name());
        return new AuthResponse(token, user.getId(),
                user.getName(), user.getEmail(), user.getRole().name());
    }

    public void forgotPassword(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("No account with that email"));
        String token = UUID.randomUUID().toString();
        user.setResetToken(token);
        user.setResetTokenExpiry(LocalDateTime.now().plusHours(1));
        userRepository.save(user);
        emailService.sendPasswordResetEmail(email, user.getName(), token);
    }

    public void resetPassword(String token, String newPassword) {
        User user = userRepository.findByResetToken(token)
                .orElseThrow(() -> new BadRequestException("Invalid or expired token"));
        if (user.getResetTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Token has expired");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetToken(null);
        user.setResetTokenExpiry(null);
        userRepository.save(user);
    }

    public void changePassword(String email, String currentPassword, String newPassword) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }
}