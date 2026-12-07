package com.example.carbon_emission.controller;

import com.example.carbon_emission.service.NotificationService;
import com.example.carbon_emission.service.NotificationRefreshService;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationRefreshService refreshService;

    public NotificationController(
            NotificationService notificationService,
            NotificationRefreshService refreshService) {

        this.notificationService = notificationService;
        this.refreshService = refreshService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getNotifications(
            Principal principal) {

        return ResponseEntity.ok(
                notificationService.getNotifications(
                        principal.getName()
                )
        );
    }

    @PostMapping("/refresh")
    public ResponseEntity<Map<String, Object>> refreshNotifications(
            Principal principal) {

        refreshService.refreshNotifications(
                principal.getName()
        );

        return ResponseEntity.ok(
                notificationService.getNotifications(
                        principal.getName()
                )
        );
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<Map<String, String>> markAsRead(
            @PathVariable Long id,
            Principal principal) {

        notificationService.markAsRead(
                principal.getName(),
                id
        );

        return ResponseEntity.ok(
                Map.of("message", "Notification marked as read")
        );
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Map<String, String>> markAllAsRead(
            Principal principal) {

        notificationService.markAllAsRead(
                principal.getName()
        );

        return ResponseEntity.ok(
                Map.of("message", "All notifications marked as read")
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteNotification(
            @PathVariable Long id,
            Principal principal) {

        notificationService.deleteNotification(
                principal.getName(),
                id
        );

        return ResponseEntity.ok(
                Map.of("message", "Notification deleted")
        );
    }
}