package com.RentFlow.service.Impl;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.entity.NotificationOutbox;
import com.RentFlow.enums.NotificationOutboxStatus;
import com.RentFlow.repository.NotificationOutboxRepository;
import com.RentFlow.service.NotificationService;

@Service
public class NotificationOutboxProcessor {

    private static final Logger log =
            LoggerFactory.getLogger(NotificationOutboxProcessor.class);

    private static final int BATCH_SIZE = 50;
    private static final int MAX_ATTEMPTS = 5;

    private final NotificationOutboxRepository outboxRepository;
    private final NotificationService notificationService;

    public NotificationOutboxProcessor(
            NotificationOutboxRepository outboxRepository,
            NotificationService notificationService) {
        this.outboxRepository = outboxRepository;
        this.notificationService = notificationService;
    }

    /*
     * Run periodically.
     *
     * Each event is processed in a separate transaction so one
     * bad event does not prevent other events from being processed.
     */
    @org.springframework.scheduling.annotation.Scheduled(
            fixedDelayString = "${rentflow.notification-outbox.delay-ms:5000}")
    public void processPendingEvents() {

        List<NotificationOutbox> events =
                outboxRepository
                        .findByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                                NotificationOutboxStatus.PENDING,
                                LocalDateTime.now(),
                                PageRequest.of(0, BATCH_SIZE));

        for (NotificationOutbox event : events) {
            try {
                processOne(event.getId());
            } catch (Exception ex) {
                log.error(
                        "Failed to process notification outbox event. eventId={}",
                        event.getId(),
                        ex);
            }
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processOne(Long eventId) {

        NotificationOutbox event =
                outboxRepository.findById(eventId)
                        .orElse(null);

        if (event == null ||
                event.getStatus() != NotificationOutboxStatus.PENDING) {
            return;
        }

        if (event.getNextAttemptAt() != null &&
                event.getNextAttemptAt().isAfter(LocalDateTime.now())) {
            return;
        }

        try {
            /*
             * This requires an idempotent NotificationService overload:
             * createNotification(..., eventKey).
             *
             * The notification table should have a unique constraint
             * on (user_id, event_key).
             */
            notificationService.createNotification(
                    event.getUserId(),
                    event.getType(),
                    event.getTitle(),
                    event.getMessage(),
                    event.getEventKey());

            event.setStatus(NotificationOutboxStatus.PROCESSED);
            event.setProcessedAt(LocalDateTime.now());
            event.setLastError(null);

        } catch (Exception ex) {

        	int attempts = event.getAttemptCount() + 1;

            event.setAttemptCount(attempts);
            event.setLastError(shortError(ex));

            if (attempts >= MAX_ATTEMPTS) {
                event.setStatus(NotificationOutboxStatus.FAILED);
            } else {
                event.setStatus(NotificationOutboxStatus.PENDING);

                // Exponential backoff: 5, 10, 20, 40 seconds.
                long delaySeconds = 5L * (1L << (attempts - 1));
                event.setNextAttemptAt(
                        LocalDateTime.now().plusSeconds(delaySeconds));
            }

            log.error(
                    "Notification outbox processing failed. eventId={}, attempt={}",
                    eventId,
                    attempts,
                    ex);
        }

        outboxRepository.save(event);
    }

    private String shortError(Exception ex) {
        String message = ex.getMessage();

        if (message == null || message.trim().isEmpty()) {
            message = ex.getClass().getSimpleName();
        }

        return message.length() > 1000
                ? message.substring(0, 1000)
                : message;
    }
}