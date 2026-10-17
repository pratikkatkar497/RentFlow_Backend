package com.RentFlow.service.Impl;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.entity.NotificationOutbox;
import com.RentFlow.enums.NotificationOutboxStatus;
import com.RentFlow.repository.NotificationOutboxRepository;

@Service
public class NotificationOutboxFailureService {

    private static final int MAX_ATTEMPTS = 5;

    private final NotificationOutboxRepository outboxRepository;

    public NotificationOutboxFailureService(
            NotificationOutboxRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(Long eventId, Exception exception) {

        Optional<NotificationOutbox> optional =
                outboxRepository.findByIdForUpdate(eventId);

        if (!optional.isPresent()) {
            return;
        }

        NotificationOutbox event = optional.get();

        if (event.getStatus() != NotificationOutboxStatus.PENDING) {
            return;
        }

        int attempts = event.getAttemptCount() + 1;

        event.setAttemptCount(attempts);
        event.setLastError(truncate(exception.getMessage(), 1000));

        if (attempts >= MAX_ATTEMPTS) {
            event.setStatus(NotificationOutboxStatus.FAILED);
        } else {
            long delaySeconds = 5L * (1L << Math.min(attempts - 1, 8));

            event.setNextAttemptAt(
                    LocalDateTime.now().plusSeconds(delaySeconds));
        }

        outboxRepository.save(event);
    }

    private String truncate(String message, int maxLength) {
        if (message == null) {
            return "Unknown notification processing error";
        }

        return message.length() <= maxLength
                ? message
                : message.substring(0, maxLength);
    }
}