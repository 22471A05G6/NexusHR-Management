package com.hr_management.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.hr_management.DTO.NotificationResponse;
import com.hr_management.ENUM.Role;
import com.hr_management.Entity.PortalNotification;
import com.hr_management.Repository.NotificationRepository;
import com.hr_management.Repository.UserAuthRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class NotificationService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private final NotificationRepository notificationRepo;
    private final UserAuthRepository userRepo;

    @Transactional(readOnly = true)
    public List<NotificationResponse> list(String email) {
        return notificationRepo.findTop50ByRecipientEmailIgnoreCaseOrderByCreatedAtDesc(email)
                .stream().map(this::toResponse).toList();
    }

    public void markRead(Long id, String email) {
        PortalNotification notification = notificationRepo.findByIdAndRecipientEmailIgnoreCase(id, email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        if (notification.getReadAt() == null) {
            notification.setReadAt(LocalDateTime.now(ZONE));
            notificationRepo.save(notification);
        }
    }

    public void notifyRoles(Collection<Role> roles, String excludedEmail, String title,
                            String message, String category, String link) {
        userRepo.findByRoleIn(roles).stream()
                .map(user -> user.getUserEmail())
                .filter(email -> excludedEmail == null || !email.equalsIgnoreCase(excludedEmail))
                .distinct()
                .forEach(email -> save(email, title, message, category, link));
    }

    public void notifyEmail(String email, String title, String message, String category, String link) {
        save(email, title, message, category, link);
    }

    public void announce(String title, String message) {
        userRepo.findAll().stream()
                .map(user -> user.getUserEmail())
                .distinct()
                .forEach(email -> save(email, title, message, "ANNOUNCEMENT", null));
    }

    private void save(String email, String title, String message, String category, String link) {
        notificationRepo.save(PortalNotification.builder()
                .recipientEmail(email)
                .title(title)
                .message(message)
                .category(category)
                .link(link)
                .createdAt(LocalDateTime.now(ZONE))
                .build());
    }

    private NotificationResponse toResponse(PortalNotification notification) {
        return new NotificationResponse(notification.getId(), notification.getTitle(),
                notification.getMessage(), notification.getCategory(), notification.getLink(),
                notification.getCreatedAt(), notification.getReadAt());
    }
}
