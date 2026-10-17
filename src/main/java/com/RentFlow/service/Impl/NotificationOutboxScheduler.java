package com.RentFlow.service.Impl;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.RentFlow.enums.NotificationOutboxStatus;
import com.RentFlow.repository.NotificationOutboxRepository;

@Component
public class NotificationOutboxScheduler {

    private static final Logger logger =
            LoggerFactory.getLogger(NotificationOutboxScheduler.class);

    private final NotificationOutboxRepository outboxRepository;
    private final NotificationOutboxEventProcessor eventProcessor;
    private final NotificationOutboxFailureService failureService;

    public NotificationOutboxScheduler(
            NotificationOutboxRepository outboxRepository,
            NotificationOutboxEventProcessor eventProcessor,
            NotificationOutboxFailureService failureService) {
        this.outboxRepository = outboxRepository;
        this.eventProcessor = eventProcessor;
        this.failureService = failureService;
    }

    @Scheduled(fixedDelay = 5000)
    public void processPendingEvents() {

        List<Long> eventIds = outboxRepository.findDueEventIds(
                NotificationOutboxStatus.PENDING,
                LocalDateTime.now(),
                PageRequest.of(0, 50));

        for (Long eventId : eventIds) {
            try {
                // Separate Spring bean: REQUIRES_NEW is applied.
                eventProcessor.processOne(eventId);
            } catch (Exception exception) {
                logger.error(
                        "Failed to process notification outbox event {}",
                        eventId,
                        exception);

                try {
                    // Runs only after processOne's transaction has rolled back.
                    failureService.recordFailure(eventId, exception);
                } catch (Exception failureException) {
                    logger.error(
                            "Failed to record failure for outbox event {}",
                            eventId,
                            failureException);
                }
            }
        }
    }
}