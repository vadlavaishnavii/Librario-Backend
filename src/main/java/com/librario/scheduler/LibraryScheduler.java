package com.librario.scheduler;

import com.librario.entity.BorrowRecord;
import com.librario.entity.Notification;
import com.librario.entity.User;
import com.librario.repository.BorrowRecordRepository;
import com.librario.repository.NotificationRepository;
import com.librario.repository.UserRepository;
import com.librario.service.EmailService;
import com.librario.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
public class LibraryScheduler {

    @Autowired private BorrowRecordRepository borrowRepo;
    @Autowired private NotificationRepository notifRepo;
    @Autowired private UserRepository         userRepo;
    @Autowired private EmailService           emailService;
    @Autowired private NotificationService    notifService;

    @Value("${library.fine.per-day:5}")
    private int finePerDay;

    @Value("${library.notification.days-before-due:2}")
    private int daysBeforeDue;

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd MMM yyyy");

    // ── Helper: notify all ADMIN + LIBRARIAN ─────────────────────────────
    private void notifyStaff(String title, String message,
                             Notification.NotificationType type) {
        try {
            List<User> staff = userRepo.findByRoleIn(
                    List.of(User.Role.ADMIN, User.Role.LIBRARIAN));
            staff.forEach(u -> {
                try {
                    notifService.create(u.getId(), title, message, type);
                } catch (Exception e) { /* silent */ }
            });
        } catch (Exception e) { /* silent */ }
    }

    // ── Overdue check (runs every hour) ───────────────────────────────────
    @Scheduled(fixedRate = 3600000)
    public void processOverdueBooks() {
        LocalDateTime now    = LocalDateTime.now();
        List<BorrowRecord> overdue = borrowRepo.findOverdue(now);

        for (BorrowRecord record : overdue) {
            record.setStatus(BorrowRecord.Status.OVERDUE);
            long daysOverdue = ChronoUnit.DAYS.between(record.getDueDate(), now);
            record.setFine(daysOverdue * finePerDay);
            borrowRepo.save(record);

            if (record.getMember() != null &&
                    record.getMember().getUser() != null) {
                var user = record.getMember().getUser();

                // ── Notify member ──
                Notification notif = new Notification();
                notif.setUser(user);
                notif.setTitle("Book Overdue ⚠️");
                notif.setMessage("'" + record.getBookTitle() +
                        "' is overdue by " + daysOverdue +
                        " day(s). Fine: ₹" + record.getFine());
                notif.setType(Notification.NotificationType.OVERDUE);
                notifRepo.save(notif);

                // ── Send email to member ──
                if (user.getEmail() != null) {
                    emailService.sendOverdueNotice(
                            user.getEmail(), user.getName(),
                            record.getBookTitle(), daysOverdue,
                            record.getFine());
                }

                // ── Notify all ADMIN + LIBRARIAN ──
                notifyStaff(
                        "Overdue Alert ⚠️",
                        "Member '" + user.getName() + "' — '" +
                                record.getBookTitle() + "' is overdue by " +
                                daysOverdue + " day(s). Fine: ₹" + record.getFine(),
                        Notification.NotificationType.OVERDUE
                );
            }
        }
        System.out.println("Overdue check done. " +
                overdue.size() + " books overdue.");
    }

    // ── Due date reminders (runs every day at 9 AM) ───────────────────────
    @Scheduled(cron = "0 0 9 * * *")
    public void sendDueDateReminders() {
        LocalDateTime reminderDate =
                LocalDateTime.now().plusDays(daysBeforeDue);
        List<BorrowRecord> dueSoon =
                borrowRepo.findDueOn(reminderDate);

        for (BorrowRecord record : dueSoon) {
            if (record.getMember() != null &&
                    record.getMember().getUser() != null) {
                var    user       = record.getMember().getUser();
                String dueDateStr = record.getDueDate().format(DATE_FMT);

                // ── Notify member ──
                Notification notif = new Notification();
                notif.setUser(user);
                notif.setTitle("Book Due Soon 📅");
                notif.setMessage("'" + record.getBookTitle() +
                        "' is due on " + dueDateStr +
                        ". Please return it on time.");
                notif.setType(Notification.NotificationType.DUE_DATE);
                notifRepo.save(notif);

                // ── Send email to member ──
                if (user.getEmail() != null) {
                    emailService.sendDueDateReminder(
                            user.getEmail(), user.getName(),
                            record.getBookTitle(), dueDateStr);
                }

                // ── Notify all ADMIN + LIBRARIAN ──
                notifyStaff(
                        "Due Date Reminder 📅",
                        "Member '" + user.getName() + "' — '" +
                                record.getBookTitle() + "' is due on " +
                                dueDateStr,
                        Notification.NotificationType.DUE_DATE
                );
            }
        }
        System.out.println("Due date reminders sent: " + dueSoon.size());
    }

    // ── Welcome email ─────────────────────────────────────────────────────
    public void sendWelcomeEmail(String email, String name) {
        emailService.sendEmail(email, "Welcome to Librario! 📚",
                "Hi " + name + ",\n\n" +
                        "Welcome to Librario Library System!\n\n" +
                        "Your account has been created successfully.\n" +
                        "You can now browse books and borrow up to your plan limit.\n\n" +
                        "Happy Reading! 📖\n\n— Librario Team");
    }
}