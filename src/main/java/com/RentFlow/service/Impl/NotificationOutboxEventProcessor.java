package com.RentFlow.service.Impl;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.entity.NotificationOutbox;
import com.RentFlow.enums.NotificationOutboxStatus;
import com.RentFlow.service.NotificationService;
import com.RentFlow.repository.NotificationOutboxRepository;

@Service
public class NotificationOutboxEventProcessor {

    private final NotificationOutboxRepository outboxRepository;
    private final NotificationService notificationService;

    public NotificationOutboxEventProcessor(
            NotificationOutboxRepository outboxRepository,
            NotificationService notificationService) {
        this.outboxRepository = outboxRepository;
        this.notificationService = notificationService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processOne(Long eventId) {

        Optional<NotificationOutbox> optional =
                outboxRepository.findByIdForUpdate(eventId);

        if (!optional.isPresent()) {
            return;
        }

        NotificationOutbox event = optional.get();

        if (event.getStatus() != NotificationOutboxStatus.PENDING) {
            return;
        }

        if (event.getNextAttemptAt() != null
                && event.getNextAttemptAt().isAfter(LocalDateTime.now())) {
            return;
        }

        // This method must join the current transaction.
        // It must not commit the notification independently.
        notificationService.createNotification(
                event.getUserId(),
                event.getType(),
                event.getTitle(),
                event.getMessage(),
                event.getEventKey());

        event.setStatus(NotificationOutboxStatus.PROCESSED);
        event.setProcessedAt(LocalDateTime.now());
        event.setLastError(null);

        outboxRepository.save(event);
    }
}