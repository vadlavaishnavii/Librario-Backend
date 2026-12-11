package com.librario.controller;

import com.librario.entity.Member;
import com.librario.entity.User;
import com.librario.service.AuthService;
import com.librario.service.EmailService;
import com.librario.service.MemberService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import com.librario.repository.UserRepository;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
@RequestMapping("/api/members")
public class MemberController {

    @Autowired private MemberService memberService;
    @Autowired private AuthService   authService;
    @Autowired private EmailService  emailService;
    @Autowired private UserRepository userRepository;

    @GetMapping
    public List<Member> getAllMembers() { return memberService.getAllMembers(); }

    @GetMapping("/{id}")
    public ResponseEntity<?> getMember(@PathVariable Long id) {
        try { return ResponseEntity.ok(memberService.getMemberById(id)); }
        catch (Exception e) { return ResponseEntity.notFound().build(); }
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/by-user/{userId}")
    public ResponseEntity<?> getMemberByUser(@PathVariable Long userId, Authentication auth) {
        boolean staff = auth.getAuthorities().stream().anyMatch(authority ->
                authority.getAuthority().equals("ROLE_ADMIN")
                        || authority.getAuthority().equals("ROLE_LIBRARIAN"));
        Long currentUserId = userRepository.findByEmail(auth.getName())
                .map(User::getId)
                .orElseThrow(() -> new AccessDeniedException("Authenticated user was not found"));
        if (!staff && !currentUserId.equals(userId)) {
            throw new AccessDeniedException("You can only view your own member profile");
        }
        try { return ResponseEntity.ok(memberService.getMemberByUserId(userId)); }
        catch (Exception e) { return ResponseEntity.notFound().build(); }
    }

    @GetMapping("/search")
    public ResponseEntity<?> search(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String email) {
        return ResponseEntity.ok(memberService.searchMembers(name, email));
    }

    @PostMapping
    public ResponseEntity<?> addMember(@RequestBody Map<String, Object> body) {
        try {
            Long userId = Long.parseLong(body.get("userId").toString());
            String phone   = (String) body.get("phone");
            String address = (String) body.get("address");
            Member.MembershipPlan plan = body.get("plan") != null ?
                    Member.MembershipPlan.valueOf(body.get("plan").toString()) :
                    Member.MembershipPlan.STANDARD;
            LocalDate expiryDate = body.get("expiryDate") != null ?
                    LocalDate.parse(body.get("expiryDate").toString()) : null;
            return ResponseEntity.ok(
                    memberService.addMember(userId, phone, address, plan, expiryDate));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateMember(@PathVariable Long id,
                                          @RequestBody Map<String, Object> body) {
        try {
            String phone   = (String) body.get("phone");
            String address = (String) body.get("address");
            Member.MembershipPlan plan = body.get("plan") != null ?
                    Member.MembershipPlan.valueOf(body.get("plan").toString()) : null;
            LocalDate expiryDate = body.get("expiryDate") != null ?
                    LocalDate.parse(body.get("expiryDate").toString()) : null;
            Member.MemberStatus status = body.get("status") != null ?
                    Member.MemberStatus.valueOf(body.get("status").toString()) : null;
            return ResponseEntity.ok(memberService.updateMember(
                    id, phone, address, plan, expiryDate, status));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteMember(@PathVariable Long id) {
        try {
            memberService.deleteMember(id);
            return ResponseEntity.ok(Map.of("message", "Member deleted"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // ── Create user account + member profile + send credentials email ────────
    @PostMapping("/create-with-account")
    public ResponseEntity<?> createWithAccount(@RequestBody Map<String, Object> body) {
        try {
            // ── 1. Extract fields ──
            String name     = (String) body.get("name");
            String email    = (String) body.get("email");
            String password = (String) body.get("password");
            String phone    = (String) body.get("phone");
            String address  = (String) body.get("address");
            String roleStr  = body.get("role") != null
                    ? body.get("role").toString() : "MEMBER";
            String planStr  = body.get("plan") != null
                    ? body.get("plan").toString() : "STANDARD";

            if (name == null || name.isBlank())
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Name is required"));
            if (email == null || email.isBlank())
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Email is required"));
            if (password == null || password.isBlank())
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Password is required"));

            // ── 2. Create User account ──
            User.Role role = User.Role.valueOf(roleStr.toUpperCase());
            AuthService.AuthResponse authResp =
                    authService.register(name, email, password, role);

            // ── 3. Create Member profile only if role is MEMBER ──
            Member member = null;
            if (role == User.Role.MEMBER) {
                Member.MembershipPlan plan =
                        Member.MembershipPlan.valueOf(planStr.toUpperCase());
                LocalDate expiryDate = body.get("expiryDate") != null
                        ? LocalDate.parse(body.get("expiryDate").toString()) : null;
                // AuthService.register already creates the MEMBER profile.
                // Update that profile instead of attempting a duplicate insert.
                Member existingMember = memberService.getMemberByUserId(authResp.id());
                member = memberService.updateMember(
                        existingMember.getId(), phone, address, plan, expiryDate, null);
            }

            // ── 4. Send credentials email ──
            emailService.sendCredentialsEmail(
                    email, name, email, password, planStr, roleStr);

            // ── 5. Build response ──
            Map<String, Object> response = new HashMap<>();
            response.put("message", "Account created! Credentials sent to " + email);
            response.put("userId",  authResp.id());
            response.put("name",    authResp.name());
            response.put("email",   authResp.email());
            response.put("role",    authResp.role());
            if (member != null) response.put("memberId", member.getId());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage() != null
                            ? e.getMessage() : "Failed to create account"));
        }
    }
}