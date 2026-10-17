package com.RentFlow.service.Impl;

import java.time.LocalDateTime;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.entity.NotificationOutbox;
import com.RentFlow.enums.NotificationType;
import com.RentFlow.enums.NotificationOutboxStatus;
import com.RentFlow.repository.NotificationOutboxRepository;

@Service
@Transactional
public class NotificationOutboxService {

    private final NotificationOutboxRepository outboxRepository;

    public NotificationOutboxService(
            NotificationOutboxRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    public void enqueue(
            String eventKey,
            Long userId,
            NotificationType type,
            String title,
            String message) {

        validate(eventKey, userId, type, title, message);

        // Prevent duplicate events during retries.
        if (outboxRepository.existsByEventKey(eventKey)) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        NotificationOutbox event = new NotificationOutbox();
        event.setEventKey(eventKey);
        event.setUserId(userId);
        event.setType(type);
        event.setTitle(title.trim());
        event.setMessage(message.trim());
        event.setStatus(NotificationOutboxStatus.PENDING);
        event.setAttemptCount(0);
        event.setNextAttemptAt(now);
        event.setCreatedAt(now);
        event.setProcessedAt(null);
        event.setLastError(null);

        /*
         * Do not catch every persistence exception here.
         * If the event cannot be stored, the payment transaction
         * should fail as well, preserving payment/outbox consistency.
         *
         * The unique event_key constraint remains the final
         * protection against concurrent duplicate inserts.
         */
        outboxRepository.save(event);
    }

    private void validate(
            String eventKey,
            Long userId,
            NotificationType type,
            String title,
            String message) {

        if (eventKey == null || eventKey.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Notification event key is required");
        }

        if (eventKey.trim().length() > 150) {
            throw new IllegalArgumentException(
                    "Notification event key cannot exceed 150 characters");
        }

        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException(
                    "Notification user id must be positive");
        }

        if (type == null) {
            throw new IllegalArgumentException(
                    "Notification type is required");
        }

        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Notification title is required");
        }

        if (message == null || message.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Notification message is required");
        }
    }
}