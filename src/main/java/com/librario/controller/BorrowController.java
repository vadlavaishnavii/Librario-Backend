package com.librario.controller;

import com.librario.entity.BorrowRecord;
import com.librario.service.BorrowService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/borrow")
@CrossOrigin
public class BorrowController {

    @Autowired private BorrowService borrowService;

    @PostMapping
    public ResponseEntity<?> borrowBook(@RequestBody Map<String, Long> body) {
        try { return ResponseEntity.ok(borrowService.borrowBook(body.get("memberId"), body.get("bookId"))); }
        catch (RuntimeException e) { return ResponseEntity.badRequest().body(Map.of("error", e.getMessage())); }
    }

    @PutMapping("/{recordId}/return")
    public ResponseEntity<?> returnBook(@PathVariable Long recordId) {
        try { return ResponseEntity.ok(borrowService.returnBook(recordId)); }
        catch (RuntimeException e) { return ResponseEntity.badRequest().body(Map.of("error", e.getMessage())); }
    }

    @PutMapping("/{recordId}/renew")
    public ResponseEntity<?> renewBook(@PathVariable Long recordId) {
        try { return ResponseEntity.ok(borrowService.renewBook(recordId)); }
        catch (RuntimeException e) { return ResponseEntity.badRequest().body(Map.of("error", e.getMessage())); }
    }

    @PutMapping("/{recordId}/pay-fine")
    public ResponseEntity<?> payFine(@PathVariable Long recordId) {
        try { return ResponseEntity.ok(borrowService.payFine(recordId)); }
        catch (RuntimeException e) { return ResponseEntity.badRequest().body(Map.of("error", e.getMessage())); }
    }

    @GetMapping
    public List<BorrowRecord> getAll() { return borrowService.getAll(); }

    @GetMapping("/borrowed")
    public List<BorrowRecord> getAllBorrowed() { return borrowService.getAllBorrowed(); }

    @GetMapping("/overdue")
    public List<BorrowRecord> getAllOverdue() { return borrowService.getAllOverdue(); }

    @GetMapping("/member/{memberId}")
    public List<BorrowRecord> getByMember(@PathVariable Long memberId) {
        return borrowService.getByMember(memberId);
    }

    @GetMapping("/book/{bookId}")
    public List<BorrowRecord> getByBook(@PathVariable Long bookId) {
        return borrowService.getByBook(bookId);
    }

    @GetMapping("/count")
    public ResponseEntity<?> getBorrowedCount() {
        return ResponseEntity.ok(Map.of("count",
                borrowService.countByStatus(BorrowRecord.Status.BORROWED)));
    }
}