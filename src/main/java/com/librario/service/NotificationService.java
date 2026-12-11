package com.librario.service;

import com.librario.entity.Notification;
import com.librario.entity.User;
import com.librario.repository.NotificationRepository;
import com.librario.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class NotificationService {

    @Autowired private NotificationRepository notifRepo;
    @Autowired private UserRepository userRepo;

    public Notification create(Long userId, String title, String message,
                               Notification.NotificationType type) {
        User user = userRepo.findById(userId).orElse(null);
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type);
        return notifRepo.save(n);
    }

    public List<Notification> getUserNotifications(Long userId) {
        return notifRepo.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public List<Notification> getUnreadNotifications(Long userId) {
        return notifRepo.findByUserIdAndReadFalse(userId);
    }

    public long getUnreadCount(Long userId) {
        return notifRepo.countByUserIdAndReadFalse(userId);
    }

    public void markRead(Long notifId, Long userId) {
        notifRepo.findById(notifId)
                .filter(n -> n.getUser() != null && userId.equals(n.getUser().getId()))
                .ifPresent(n -> {
                    n.setRead(true);
                    notifRepo.save(n);
                });
    }

    public void markAllRead(Long userId) {
        notifRepo.findByUserIdAndReadFalse(userId)
                .forEach(n -> { n.setRead(true); notifRepo.save(n); });
    }
}