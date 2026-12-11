package com.librario.controller;

import com.librario.entity.Book;
import com.librario.entity.BorrowRecord;
import com.librario.repository.BorrowRecordRepository;
import com.librario.repository.MemberRepository;
import com.librario.service.BookService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/books")
public class BookController {

    @Autowired private BookService bookService;
    @Autowired private BorrowRecordRepository borrowRecordRepository;


    @GetMapping
    public List<Book> getBooks() {
        return bookService.getAllBooks();
    }

    @GetMapping("/count")
    public long getTotalBooks() {
        return bookService.getAllBooks().size();
    }

    @GetMapping("/issued/count")
    public long getIssuedBooks() {
        return bookService.getAllBooks().stream()
                .filter(book -> !book.isAvailable())
                .count();
    }

    @GetMapping("/issued")
    public List<Book> getIssuedBooksList() {
        return bookService.getAllBooks().stream()
                .filter(book -> !book.isAvailable())
                .collect(java.util.stream.Collectors.toList());
    }

    @GetMapping("/weekly")
    public java.util.Map<String, Long> getWeeklyIssues() {
        return bookService.getWeeklyIssues();
    }

    @GetMapping("/search")
    public ResponseEntity<?> searchBooks(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String category) {
        return ResponseEntity.ok(
                bookService.searchBooks(title, author, genre, category));
    }

    @GetMapping("/low-stock")
    public ResponseEntity<?> getLowStock() {
        return ResponseEntity.ok(Map.of(
                "count", bookService.countLowStockBooks(2)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getBookById(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(bookService.getBookById(id));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    @PostMapping
    public ResponseEntity<?> addBook(@RequestBody Book book) {
        try {
            return ResponseEntity.ok(bookService.addBook(book));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    @PutMapping("/{id}")
    public ResponseEntity<?> updateBook(
            @PathVariable Long id,
            @RequestBody Book book) {
        try {
            return ResponseEntity.ok(bookService.updateBook(id, book));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // ── Borrow ───────────────────────────────────────────────────────────────
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    @PutMapping("/{id}/borrow")
    public ResponseEntity<?> borrowBook(
            @PathVariable Long id,
            @RequestParam(required = false) Long memberId) {
        try {
            bookService.decreaseAvailableCopies(id);
            Book book = bookService.getBookById(id);

            if (memberId != null) {
                BorrowRecord record = new BorrowRecord();
                record.setBookId(id);
                record.setBookTitle(book.getTitle());
                record.setMemberId(memberId);
                record.setBorrowedAt(java.time.LocalDateTime.now());
                record.setDueDate(java.time.LocalDateTime.now().plusDays(14));
                record.setStatus(BorrowRecord.Status.BORROWED);
                borrowRecordRepository.save(record);
            }

            return ResponseEntity.ok(book);
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // ── Return ───────────────────────────────────────────────────────────────
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    @PutMapping("/{id}/return")
    public ResponseEntity<?> returnBook(
            @PathVariable Long id,
            @RequestParam(required = false) Long memberId) {
        try {
            bookService.increaseAvailableCopies(id);
            Book book = bookService.getBookById(id);

            if (memberId != null) {
                borrowRecordRepository
                        .findByBookIdAndMemberIdAndStatus(
                                id, memberId, BorrowRecord.Status.BORROWED)
                        .ifPresent(record -> {
                            record.setStatus(BorrowRecord.Status.RETURNED);
                            record.setReturnedAt(java.time.LocalDateTime.now());
                            borrowRecordRepository.save(record);
                        });
            }

            return ResponseEntity.ok(book);
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    @PatchMapping("/{id}/damage")
    public ResponseEntity<?> markDamaged(
            @PathVariable Long id,
            @RequestParam boolean damaged) {
        bookService.markDamaged(id, damaged);
        return ResponseEntity.ok(Map.of("message", "Book damage status updated"));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteBook(@PathVariable Long id) {
        bookService.deleteBook(id);
        return ResponseEntity.ok(Map.of("message", "Book deleted"));
    }
}