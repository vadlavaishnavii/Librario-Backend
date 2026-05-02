package com.librario.service;

import com.librario.entity.Book;
import com.librario.entity.BorrowRecord;
import com.librario.entity.Member;
import com.librario.entity.Notification;
import com.librario.entity.User;
import com.librario.exception.BadRequestException;
import com.librario.exception.ResourceNotFoundException;
import com.librario.repository.BookRepository;
import com.librario.repository.BorrowRecordRepository;
import com.librario.repository.MemberRepository;
import com.librario.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class BorrowService {

    @Autowired private BorrowRecordRepository borrowRepo;
    @Autowired private BookRepository         bookRepo;
    @Autowired private UserRepository         userRepo;
    @Autowired private MemberRepository       memberRepo;
    @Autowired private NotificationService    notifService;

    @Value("${library.fine.per-day:5}")
    private int finePerDay;

    @Value("${library.borrow.days:14}")
    private int defaultBorrowDays;

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd MMM yyyy");

    // ── Helper: notify all librarians ─────────────────────────────────────
    private void notifyLibrarians(String title, String message,
                                  Notification.NotificationType type) {
        try {
            List<User> librarians = userRepo.findByRoleIn(
                    List.of(User.Role.LIBRARIAN, User.Role.ADMIN));
            librarians.forEach(u -> {
                try {
                    notifService.create(u.getId(), title, message, type);
                } catch (Exception e) { /* silent */ }
            });
        } catch (Exception e) { /* silent */ }
    }

    // ── Borrow ────────────────────────────────────────────────────────────
    public BorrowRecord borrowBook(Long userId, Long bookId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        Book book = bookRepo.findById(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found: " + bookId));
        if (book.getAvailableCopies() <= 0)
            throw new BadRequestException("No copies available for: " + book.getTitle());

        book.setAvailableCopies(book.getAvailableCopies() - 1);
        book.setBorrowedAt(LocalDateTime.now());
        bookRepo.save(book);

        BorrowRecord record = new BorrowRecord();
        record.setMemberId(userId); // fallback: store userId
        record.setMemberName(user.getName());
        record.setMemberEmail(user.getEmail());
        record.setBookId(bookId);
        record.setBookTitle(book.getTitle());
        record.setBookUniqueNumber(book.getUniqueBookNumber());
        record.setBorrowedAt(LocalDateTime.now());
        record.setDueDate(LocalDateTime.now().plusDays(defaultBorrowDays));
        record.setStatus(BorrowRecord.Status.BORROWED);

        // ── Fix: store actual member.id so my-books page can find it ──
        memberRepo.findByUserId(userId).ifPresent(m -> {
            record.setMember(m);
            record.setMemberId(m.getId()); // ← actual member.id not userId
            int days = m.getPlan() == Member.MembershipPlan.PREMIUM ? 21 : defaultBorrowDays;
            record.setDueDate(LocalDateTime.now().plusDays(days));
        });

        BorrowRecord saved = borrowRepo.save(record);

        // ── Notify member: Book Borrowed ──
        try {
            String dueStr = saved.getDueDate().format(DATE_FMT);
            notifService.create(userId, "Book Borrowed 📖",
                    "You borrowed '" + book.getTitle() + "' — due on " + dueStr,
                    Notification.NotificationType.BORROW);
        } catch (Exception e) { /* silent */ }

        // ── Notify librarians + admin ──
        notifyLibrarians(
                "Book Borrowed 📖",
                "Member '" + user.getName() + "' borrowed '" +
                        book.getTitle() + "' — due on " +
                        saved.getDueDate().format(DATE_FMT),
                Notification.NotificationType.BORROW
        );

        // ── Low stock alert ──
        if (book.getAvailableCopies() <= 2) {
            notifyLibrarians(
                    "Low Stock Alert 📦",
                    "'" + book.getTitle() + "' has only " +
                            book.getAvailableCopies() + " copy/copies left.",
                    Notification.NotificationType.LOW_STOCK
            );
        }

        return saved;
    }

    // ── Return ────────────────────────────────────────────────────────────
    public BorrowRecord returnBook(Long recordId) {
        BorrowRecord record = borrowRepo.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Record not found: " + recordId));
        Book book = bookRepo.findById(record.getBookId())
                .orElseThrow(() -> new ResourceNotFoundException("Book not found"));

        record.setReturnedAt(LocalDateTime.now());
        record.setStatus(BorrowRecord.Status.RETURNED);

        if (LocalDateTime.now().isAfter(record.getDueDate())) {
            long daysOverdue = ChronoUnit.DAYS.between(record.getDueDate(), LocalDateTime.now());
            record.setFine(daysOverdue * finePerDay);
        }

        book.setAvailableCopies(book.getAvailableCopies() + 1);
        bookRepo.save(book);
        BorrowRecord saved = borrowRepo.save(record);

        // ── Notify member: Book Returned ──
        try {
            String msg = record.getFine() > 0
                    ? "You returned '" + book.getTitle() +
                    "'. Fine applied: ₹" + (long) record.getFine()
                    : "You returned '" + book.getTitle() +
                    "' successfully. Thank you! ✅";
            notifService.create(record.getMemberId(), "Book Returned 🔄",
                    msg, Notification.NotificationType.RETURN);
        } catch (Exception e) { /* silent */ }

        // ── Notify librarians + admin ──
        notifyLibrarians(
                "Book Returned 🔄",
                "Member '" + record.getMemberName() + "' returned '" +
                        book.getTitle() + "'" +
                        (record.getFine() > 0 ? ". Fine: ₹" + (long) record.getFine() : ""),
                Notification.NotificationType.RETURN
        );

        return saved;
    }

    // ── Renew ─────────────────────────────────────────────────────────────
    public BorrowRecord renewBook(Long recordId) {
        BorrowRecord record = borrowRepo.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Record not found: " + recordId));
        if (record.getRenewCount() >= 2)
            throw new BadRequestException("Maximum renewals (2) reached");
        if (record.getStatus() == BorrowRecord.Status.RETURNED)
            throw new BadRequestException("Book already returned");

        record.setDueDate(record.getDueDate().plusDays(defaultBorrowDays));
        record.setRenewCount(record.getRenewCount() + 1);
        record.setStatus(BorrowRecord.Status.RENEWED);
        BorrowRecord saved = borrowRepo.save(record);

        // ── Notify member: Book Renewed ──
        try {
            String newDue = saved.getDueDate().format(DATE_FMT);
            notifService.create(record.getMemberId(), "Book Renewed ♻️",
                    "'" + record.getBookTitle() +
                            "' renewed — new due date: " + newDue,
                    Notification.NotificationType.RENEW);
        } catch (Exception e) { /* silent */ }

        return saved;
    }

    // ── Pay Fine ──────────────────────────────────────────────────────────
    public BorrowRecord payFine(Long recordId) {
        BorrowRecord record = borrowRepo.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Record not found: " + recordId));
        record.setFinePaid(true);
        BorrowRecord saved = borrowRepo.save(record);

        // ── Notify member: Fine Paid ──
        try {
            notifService.create(record.getMemberId(), "Fine Paid ✅",
                    "Your fine of ₹" + (long) record.getFine() +
                            " for '" + record.getBookTitle() +
                            "' has been paid successfully.",
                    Notification.NotificationType.FINE_PAID);
        } catch (Exception e) { /* silent */ }

        return saved;
    }

    // ── Borrow by Member ID ───────────────────────────────────────────────
    @SuppressWarnings("unused")
    public BorrowRecord borrowBookByMember(Long memberId, Long bookId) {
        Member member = memberRepo.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Member not found: " + memberId));
        if (member.getStatus() != Member.MemberStatus.ACTIVE)
            throw new BadRequestException("Member is not active");
        return borrowBook(member.getUser().getId(), bookId);
    }

    // ── Queries ───────────────────────────────────────────────────────────
    public List<BorrowRecord> getByMember(Long memberId) {
        return borrowRepo.findByMemberId(memberId);
    }
    public List<BorrowRecord> getByBook(Long bookId) {
        return borrowRepo.findByBookId(bookId);
    }
    public List<BorrowRecord> getAllBorrowed() {
        return borrowRepo.findByStatus(BorrowRecord.Status.BORROWED);
    }
    public List<BorrowRecord> getAll() {
        return borrowRepo.findAll();
    }
    public long countByStatus(BorrowRecord.Status status) {
        return borrowRepo.countByStatus(status);
    }

    public List<BorrowRecord> getAllOverdue() {
        List<BorrowRecord> borrowed =
                borrowRepo.findByStatus(BorrowRecord.Status.BORROWED);
        borrowed.forEach(r -> {
            if (LocalDateTime.now().isAfter(r.getDueDate())) {
                r.setStatus(BorrowRecord.Status.OVERDUE);
                long days = ChronoUnit.DAYS.between(
                        r.getDueDate(), LocalDateTime.now());
                r.setFine(days * finePerDay);
                borrowRepo.save(r);
            }
        });
        return borrowRepo.findByStatus(BorrowRecord.Status.OVERDUE);
    }
}