package com.example.carbon_emission.service;

import com.example.carbon_emission.entity.Notification;
import com.example.carbon_emission.entity.User;
import com.example.carbon_emission.repository.NotificationRepository;
import com.example.carbon_emission.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository) {

        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    public User getUser(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found"
                        )
                );

        if (!user.isActive()
                || user.isMustChangePassword()) {

            throw new AccessDeniedException(
                    "Access denied"
            );
        }

        return user;
    }

    @Transactional
    public void createNotification(
            Long userId,
            String type,
            String title,
            String message,
            String targetPage,
            String eventKey) {

        notificationRepository.insertNotification(
                userId,
                type,
                title,
                message,
                targetPage,
                eventKey
        );
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getNotifications(
            String email) {

        User user = getUser(email);

        List<Notification> notifications =
                notificationRepository
                        .findByUserIdAndDeletedFalseOrderByCreatedAtDescIdDesc(
                                user.getId()
                        );

        long unreadCount =
                notificationRepository
                        .countByUserIdAndReadFalseAndDeletedFalse(
                                user.getId()
                        );

        Map<String, Object> response =
                new LinkedHashMap<>();

        response.put("notifications", notifications);
        response.put("unreadCount", unreadCount);
        response.put("totalCount", notifications.size());

        return response;
    }

    @Transactional
    public void markAsRead(
            String email,
            Long notificationId) {

        User user = getUser(email);

        Notification notification =
                notificationRepository
                        .findByIdAndUserIdAndDeletedFalse(
                                notificationId,
                                user.getId()
                        )
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Notification not found"
                                )
                        );

        notification.setRead(true);

        notificationRepository.save(notification);
    }

    @Transactional
    public void markAllAsRead(String email) {

        User user = getUser(email);

        notificationRepository.markAllAsRead(
                user.getId()
        );
    }

    @Transactional
    public void deleteNotification(
            String email,
            Long notificationId) {

        User user = getUser(email);

        Notification notification =
                notificationRepository
                        .findByIdAndUserIdAndDeletedFalse(
                                notificationId,
                                user.getId()
                        )
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Notification not found"
                                )
                        );

        notification.setDeleted(true);

        notificationRepository.save(notification);
    }
}