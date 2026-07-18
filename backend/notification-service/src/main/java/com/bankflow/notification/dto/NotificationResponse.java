package com.bankflow.notification.dto;

import com.bankflow.notification.entity.Notification;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        String type,
        String title,
        String message,
        boolean seen,
        String reference,
        Instant createdAt) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.isSeen(),
                notification.getReference(),
                notification.getCreatedAt());
    }
}
