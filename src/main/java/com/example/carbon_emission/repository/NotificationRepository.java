package com.example.carbon_emission.repository;

import com.example.carbon_emission.entity.Notification;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    List<Notification>
    findByUserIdAndDeletedFalseOrderByCreatedAtDescIdDesc(
            Long userId
    );

    long countByUserIdAndReadFalseAndDeletedFalse(
            Long userId
    );

    Optional<Notification>
    findByIdAndUserIdAndDeletedFalse(
            Long id,
            Long userId
    );

    @Modifying
    @Query("""
        UPDATE Notification n
        SET n.read = true
        WHERE n.userId = :userId
        AND n.deleted = false
        AND n.read = false
    """)
    void markAllAsRead(
            @Param("userId") Long userId
    );

    @Modifying
    @Query(value = """
        INSERT INTO notifications
        (
            user_id,
            type,
            title,
            message,
            target_page,
            event_key,
            is_read,
            is_deleted,
            created_at
        )
        VALUES
        (
            :userId,
            :type,
            :title,
            :message,
            :targetPage,
            :eventKey,
            false,
            false,
            CURRENT_TIMESTAMP
        )
        ON CONFLICT (user_id, event_key)
        DO NOTHING
    """, nativeQuery = true)
    int insertNotification(
            @Param("userId") Long userId,
            @Param("type") String type,
            @Param("title") String title,
            @Param("message") String message,
            @Param("targetPage") String targetPage,
            @Param("eventKey") String eventKey
    );
}