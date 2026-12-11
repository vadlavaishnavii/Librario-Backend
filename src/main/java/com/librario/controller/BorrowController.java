package com.librario.controller;

import com.librario.entity.BorrowRecord;
import com.librario.service.BorrowService;
import com.librario.entity.Member;
import com.librario.entity.User;
import com.librario.repository.BorrowRecordRepository;
import com.librario.repository.MemberRepository;
import com.librario.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/borrow")
public class BorrowController {

    @Autowired private BorrowService borrowService;
    @Autowired private BorrowRecordRepository borrowRecordRepository;
    @Autowired private MemberRepository memberRepository;
    @Autowired private UserRepository userRepository;

    @PostMapping
    public ResponseEntity<?> borrowBook(@RequestBody Map<String, Long> body, Authentication auth) {
        try {
            Long requestedUserId = body.get("memberId");
            if (!isStaff(auth) && !Objects.equals(requestedUserId, currentUserId(auth))) {
                throw new AccessDeniedException("Members can only borrow books for their own account");
            }
            return ResponseEntity.ok(borrowService.borrowBook(requestedUserId, body.get("bookId")));
        }
        catch (AccessDeniedException e) { throw e; }
        catch (RuntimeException e) { return ResponseEntity.badRequest().body(Map.of("error", e.getMessage())); }
    }

    @PutMapping("/{recordId}/return")
    public ResponseEntity<?> returnBook(@PathVariable Long recordId, Authentication auth) {
        try {
            requireRecordAccess(recordId, auth);
            return ResponseEntity.ok(borrowService.returnBook(recordId));
        }
        catch (RuntimeException e) { return ResponseEntity.badRequest().body(Map.of("error", e.getMessage())); }
    }

    @PutMapping("/{recordId}/renew")
    public ResponseEntity<?> renewBook(@PathVariable Long recordId, Authentication auth) {
        try {
            requireRecordAccess(recordId, auth);
            return ResponseEntity.ok(borrowService.renewBook(recordId));
        }
        catch (RuntimeException e) { return ResponseEntity.badRequest().body(Map.of("error", e.getMessage())); }
    }

    @PutMapping("/{recordId}/pay-fine")
    public ResponseEntity<?> payFine(@PathVariable Long recordId, Authentication auth) {
        try {
            requireRecordAccess(recordId, auth);
            return ResponseEntity.ok(borrowService.payFine(recordId));
        }
        catch (RuntimeException e) { return ResponseEntity.badRequest().body(Map.of("error", e.getMessage())); }
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    @GetMapping
    public List<BorrowRecord> getAll() { return borrowService.getAll(); }

    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    @GetMapping("/borrowed")
    public List<BorrowRecord> getAllBorrowed() { return borrowService.getAllBorrowed(); }

    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    @GetMapping("/overdue")
    public List<BorrowRecord> getAllOverdue() { return borrowService.getAllOverdue(); }

    @GetMapping("/member/{memberId}")
    public List<BorrowRecord> getByMember(@PathVariable Long memberId, Authentication auth) {
        if (!isStaff(auth)) {
            Long userId = currentUserId(auth);
            Long ownMemberId = memberRepository.findByUserId(userId)
                    .map(Member::getId).orElse(userId);
            if (!Objects.equals(memberId, ownMemberId) && !Objects.equals(memberId, userId)) {
                throw new AccessDeniedException("You can only view your own borrowing records");
            }
        }
        return borrowService.getByMember(memberId);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    @GetMapping("/book/{bookId}")
    public List<BorrowRecord> getByBook(@PathVariable Long bookId) {
        return borrowService.getByBook(bookId);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    @GetMapping("/count")
    public ResponseEntity<?> getBorrowedCount() {
        return ResponseEntity.ok(Map.of("count",
                borrowService.countByStatus(BorrowRecord.Status.BORROWED)));
    }
    private boolean isStaff(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(authority ->
                authority.getAuthority().equals("ROLE_ADMIN")
                        || authority.getAuthority().equals("ROLE_LIBRARIAN"));
    }

    private Long currentUserId(Authentication auth) {
        return userRepository.findByEmail(auth.getName())
                .map(User::getId)
                .orElseThrow(() -> new AccessDeniedException("Authenticated user was not found"));
    }

    private void requireRecordAccess(Long recordId, Authentication auth) {
        if (isStaff(auth)) {
            return;
        }
        BorrowRecord record = borrowRecordRepository.findById(recordId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Borrowing record not found"));
        Long userId = currentUserId(auth);
        Long ownMemberId = memberRepository.findByUserId(userId)
                .map(Member::getId).orElse(userId);
        if (!Objects.equals(record.getMemberId(), ownMemberId)
                && !Objects.equals(record.getMemberId(), userId)) {
            throw new AccessDeniedException("You can only manage your own borrowing records");
        }
    }

}
