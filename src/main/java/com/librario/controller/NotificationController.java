package com.librario.controller;

import com.librario.entity.Notification;
import com.librario.repository.UserRepository;
import com.librario.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    @Autowired
    private NotificationService notifService;

    @Autowired
    private UserRepository userRepository;

    @GetMapping
    public ResponseEntity<?> getMyNotifications(
            Authentication auth) {
        try {
            Long userId = getUserId(auth);
            return ResponseEntity.ok(
                    notifService.getUserNotifications(
                            userId));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/unread")
    public ResponseEntity<?> getUnread(
            Authentication auth) {
        try {
            Long userId = getUserId(auth);
            return ResponseEntity.ok(
                    notifService.getUnreadNotifications(
                            userId));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/unread/count")
    public ResponseEntity<?> getUnreadCount(
            Authentication auth) {
        try {
            Long userId = getUserId(auth);
            return ResponseEntity.ok(Map.of(
                    "count",
                    notifService.getUnreadCount(userId)));
        } catch (Exception e) {
            return ResponseEntity.ok(
                    Map.of("count", 0));
        }
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<?> markRead(
            @PathVariable Long id, Authentication auth) {
        notifService.markRead(id, getUserId(auth));
        return ResponseEntity.ok(
                Map.of("message", "Marked as read"));
    }

    @PutMapping("/read-all")
    public ResponseEntity<?> markAllRead(
            Authentication auth) {
        try {
            Long userId = getUserId(auth);
            notifService.markAllRead(userId);
            return ResponseEntity.ok(Map.of(
                    "message", "All marked as read"));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    private Long getUserId(Authentication auth) {
        return userRepository
                .findByEmail(auth.getName())
                .orElseThrow(() ->
                        new RuntimeException(
                                "User not found"))
                .getId();
    }
}