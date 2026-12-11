package com.librario.controller;

import com.librario.entity.User;
import com.librario.repository.BookRepository;
import com.librario.repository.BorrowRecordRepository;
import com.librario.repository.MemberRepository;
import com.librario.repository.UserRepository;
import com.librario.service.BookService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import java.time.LocalDateTime;
import java.util.Map;

@RestController
@PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired private BookRepository bookRepo;
    @Autowired private MemberRepository memberRepo;
    @Autowired private BorrowRecordRepository borrowRepo;
    @Autowired private BookService bookService;
    @Autowired private UserRepository userRepository;
    @Autowired private com.librario.scheduler.LibraryScheduler libraryScheduler;

    @PostMapping("/run-overdue-check")
    public ResponseEntity<?> runOverdueCheck() {
        libraryScheduler.processOverdueBooks();
        return ResponseEntity.ok(Map.of("message", "Overdue check completed"));
    }

    @GetMapping("/stats")
    public ResponseEntity<?> getStats() {
        long totalBooks   = bookRepo.count();
        long totalMembers = memberRepo.count() > 0
                ? memberRepo.count()
                : userRepository.countByRole(User.Role.MEMBER);

        long booksIssued  = bookRepo.findAll().stream()
                .mapToLong(b -> b.getTotalCopies() - b.getAvailableCopies())
                .sum();

        long overdueBooks = borrowRepo.findOverdue(LocalDateTime.now()).size();

        long available    = bookRepo.findAll().stream()
                .mapToLong(b -> b.getAvailableCopies())
                .sum();

        long lowStock     = bookService.countLowStockBooks(2);

        return ResponseEntity.ok(Map.of(
                "totalBooks",     totalBooks,
                "totalMembers",   totalMembers,
                "booksIssued",    booksIssued,
                "overdueBooks",   overdueBooks,
                "totalAvailable", available,
                "lowStockBooks",  lowStock
        ));
    }

    @GetMapping("/weekly-issues")
    public ResponseEntity<?> getWeeklyIssues() {
        return ResponseEntity.ok(
                borrowRepo.countByDaySince(LocalDateTime.now().minusDays(6)));
    }
}