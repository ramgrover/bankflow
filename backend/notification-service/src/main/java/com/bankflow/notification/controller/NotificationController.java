package com.bankflow.notification.controller;

import com.bankflow.notification.dto.NotificationResponse;
import com.bankflow.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications", description = "Per-user notifications generated from transfer events")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @Operation(summary = "Recent notifications for the authenticated user")
    public List<NotificationResponse> list(@RequestHeader("X-User-Id") Long userId) {
        return notificationService.forUser(userId);
    }

    @GetMapping("/unseen-count")
    @Operation(summary = "Number of unseen notifications")
    public Map<String, Long> unseenCount(@RequestHeader("X-User-Id") Long userId) {
        return Map.of("count", notificationService.unseenCount(userId));
    }

    @PostMapping("/mark-seen")
    @Operation(summary = "Mark the user's notifications as seen")
    public void markSeen(@RequestHeader("X-User-Id") Long userId) {
        notificationService.markAllSeen(userId);
    }
}
