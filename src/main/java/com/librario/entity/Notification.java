package com.librario.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler",
            "password", "resetToken", "resetTokenExpiry"})
    private User user;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    private NotificationType type;

    @Column(name = "is_read")
    private boolean read = false;

    private LocalDateTime createdAt = LocalDateTime.now();

    public enum NotificationType {
        DUE_DATE, OVERDUE, FINE, FINE_PAID, RESERVATION,
        LOW_STOCK, DAMAGED_BOOK, GENERAL,
        BORROW, RETURN, RENEW, ACCOUNT, LOGIN, APPROVAL, PLAN
    }

    public Long getId()                        { return id; }
    public void setId(Long id)                 { this.id = id; }
    public User getUser()                      { return user; }
    public void setUser(User user)             { this.user = user; }
    public String getTitle()                   { return title; }
    public void setTitle(String title)         { this.title = title; }
    public String getMessage()                 { return message; }
    public void setMessage(String message)     { this.message = message; }
    public NotificationType getType()          { return type; }
    public void setType(NotificationType type) { this.type = type; }
    public boolean isRead()                    { return read; }
    public void setRead(boolean read)          { this.read = read; }
    public LocalDateTime getCreatedAt()        { return createdAt; }
    public void setCreatedAt(LocalDateTime t)  { this.createdAt = t; }
}