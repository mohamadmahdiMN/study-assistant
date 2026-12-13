package com.studyield.backend.service;

import com.studyield.backend.entity.Notification;
import com.studyield.backend.repository.NotificationRepository;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@SuppressWarnings("null")
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void result(com.studyield.backend.entity.User user, String title, double score) {
        notificationRepository.save(Notification.builder().user(user).type("success")
                .title(title).message("You scored "+Math.round(score)+"%. View your study progress.")
                .link("/dashboard/analytics").build());
    }

    @Transactional(readOnly = true)
    public List<Notification> getUserNotifications(@NonNull UUID userId) {
        return notificationRepository.findByUser_IdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public Notification markAsRead(@NonNull UUID id) {
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found with ID: " + id));
        com.studyield.backend.security.ResourceAccess.requireOwner(n.getUser().getId());
        n.setIsRead(true);
        return Objects.requireNonNull(notificationRepository.save(n));
    }

    @Transactional
    public void deleteNotification(UUID id) {
        Notification notification = notificationRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Notification not found"));
        com.studyield.backend.security.ResourceAccess.requireOwner(notification.getUser().getId());
        notificationRepository.delete(notification);
    }

    @Transactional
    public void deleteAll(UUID userId) {
        notificationRepository.deleteAll(notificationRepository.findByUser_IdOrderByCreatedAtDesc(userId));
    }

    @Transactional
    public void markAllAsRead(@NonNull UUID userId) {
        List<Notification> list = notificationRepository.findByUser_IdOrderByCreatedAtDesc(userId);
        list.forEach(n -> n.setIsRead(true));
        notificationRepository.saveAll(list);
    }
}
