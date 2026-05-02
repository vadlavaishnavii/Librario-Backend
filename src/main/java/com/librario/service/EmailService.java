package com.librario.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    public void sendEmail(String to, String subject, String body) {
        if (mailSender == null) {
            System.out.println("Mail sender not configured. Skipping email to: " + to);
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom("Librario <" + fromEmail + ">");
            msg.setTo(to);
            msg.setSubject(subject);
            msg.setText(body);
            mailSender.send(msg);
            System.out.println("Email sent to: " + to + " | Subject: " + subject);
        } catch (Exception e) {
            System.out.println("Email failed to " + to + ": " + e.getMessage());
        }
    }

    public void sendDueDateReminder(String to, String memberName,
                                    String bookTitle, String dueDate) {
        String body =
                "Dear " + memberName + ",\n\n" +
                        "This is a friendly reminder that the following book is due soon:\n\n" +
                        "  📖 Book: " + bookTitle + "\n" +
                        "  📅 Due Date: " + dueDate + "\n\n" +
                        "Please return it on time to avoid any late fines.\n\n" +
                        "Fine rate: ₹5 per day after due date.\n\n" +
                        "Thank you for using Librario!\n\n" +
                        "— Librario Library System";

        sendEmail(to, "📅 Reminder: '" + bookTitle + "' is due on " + dueDate, body);
    }

    public void sendOverdueNotice(String to, String memberName,
                                  String bookTitle, long daysOverdue, double fine) {
        String body =
                "Dear " + memberName + ",\n\n" +
                        "This is an important notice regarding an overdue book:\n\n" +
                        "  📖 Book: " + bookTitle + "\n" +
                        "  ⏰ Days Overdue: " + daysOverdue + " day(s)\n" +
                        "  💰 Current Fine: ₹" + String.format("%.0f", fine) + "\n\n" +
                        "Please return the book as soon as possible.\n" +
                        "Fine increases by ₹5 for every additional day.\n\n" +
                        "You can pay the fine at the library counter or online.\n\n" +
                        "— Librario Library System";

        sendEmail(to, "⚠️ Overdue Notice: '" + bookTitle + "'", body);
    }

    public void sendPasswordResetEmail(String to, String name, String token) {
        String body =
                "Dear " + name + ",\n\n" +
                        "We received a request to reset your Librario password.\n\n" +
                        "Your password reset token is:\n\n" +
                        "  🔑 " + token + "\n\n" +
                        "This token expires in 1 hour.\n\n" +
                        "If you did not request this, please ignore this email.\n\n" +
                        "— Librario Library System";

        sendEmail(to, "🔐 Password Reset - Librario", body);
    }

    public void sendApprovalEmail(String to, String name) {
        String body =
                "Dear " + name + ",\n\n" +
                        "Great news! Your Librario membership has been approved.\n\n" +
                        "You can now log in and start borrowing books.\n\n" +
                        "  🌐 Login at your library portal\n" +
                        "  📚 Browse thousands of books\n" +
                        "  🔄 Borrow up to your plan limit\n\n" +
                        "Welcome to Librario!\n\n" +
                        "— Librario Library System";

        sendEmail(to, "✅ Your Librario Account is Approved!", body);
    }

    public void sendWelcomeEmail(String to, String name) {
        String body =
                "Dear " + name + ",\n\n" +
                        "Welcome to Librario Library System! 📚\n\n" +
                        "Your account has been successfully created.\n\n" +
                        "What you can do:\n" +
                        "  📖 Browse our book catalog\n" +
                        "  🔄 Borrow and return books\n" +
                        "  📅 Track your due dates\n" +
                        "  ⭐ Upgrade your membership plan\n\n" +
                        "Happy Reading!\n\n" +
                        "— Librario Library System";

        sendEmail(to, "📚 Welcome to Librario!", body);
    }
    public void sendCredentialsEmail(String to, String name,
                                     String email, String password,
                                     String plan, String role) {
        String planDetails = plan.equalsIgnoreCase("PREMIUM")
                ? "  ⭐ Plan    : Premium (10 books, 60-day period, fine waiver)"
                : "  📚 Plan    : Standard (5 books, 30-day period)";

        String body =
                "Dear " + name + ",\n\n" +
                        "Welcome to Librario Library System! 📚\n\n" +
                        "Your account has been created by the library admin.\n\n" +
                        "━━━━━━━━━━━━━━━━━━━━━━━━━━━\n" +
                        "   YOUR LOGIN CREDENTIALS\n" +
                        "━━━━━━━━━━━━━━━━━━━━━━━━━━━\n" +
                        "  📧 Email    : " + email    + "\n" +
                        "  🔑 Password : " + password + "\n" +
                        "  👤 Role     : " + role     + "\n" +
                        planDetails + "\n" +
                        "━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n" +
                        "Please login and change your password after first login.\n\n" +
                        "What you can do:\n" +
                        "  📖 Browse and borrow books\n" +
                        "  📅 Track your due dates\n" +
                        "  💰 View and pay fines\n" +
                        "  🔔 Get due date reminders\n\n" +
                        "Happy Reading!\n\n" +
                        "— Librario Library System";

        sendEmail(to, "📚 Welcome to Librario — Your Login Credentials", body);
    }
}