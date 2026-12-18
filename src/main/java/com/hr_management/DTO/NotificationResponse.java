package com.hr_management.DTO;

import java.time.LocalDateTime;

public record NotificationResponse(
        Long id,
        String title,
        String message,
        String category,
        String link,
        LocalDateTime createdAt,
        LocalDateTime readAt
) {}
