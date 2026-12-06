
package com.RentFlow.service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import javax.transaction.Transactional;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.RentFlow.entity.Subscription;
import com.RentFlow.entity.User;
import com.RentFlow.enums.NotificationType;
import com.RentFlow.enums.RoleType;
import com.RentFlow.enums.SubscriptionStatus;
import com.RentFlow.repository.SubscriptionRepository;
import com.RentFlow.repository.UserRepository;

@Component
public class SubscriptionExpiryScheduler {

    private final SubscriptionRepository subscriptionRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public SubscriptionExpiryScheduler(
            SubscriptionRepository subscriptionRepository,
            UserRepository userRepository,
            NotificationService notificationService) {

        this.subscriptionRepository = subscriptionRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    /**
     * Send in-app reminders at 9:00 AM server time
     * for subscriptions expiring in 7, 3, or 1 day.
     */
    @Scheduled(
        cron = "0 0 9 * * *",
        zone = "Asia/Kolkata"
    )
    @Transactional
    public void notifyUpcomingExpirations() {

        LocalDateTime now = LocalDateTime.now();

        List<Subscription> upcoming =
                subscriptionRepository
                    .findByStatusAndEndDateBetween(
                        SubscriptionStatus.ACTIVE,
                        now,
                        now.plusDays(7).withHour(23)
                                .withMinute(59)
                                .withSecond(59)
                                .withNano(0)
                    );

        for (Subscription subscription : upcoming) {

            if (subscription.getEndDate() == null) {
                continue;
            }

            long daysRemaining = ChronoUnit.DAYS.between(
                    now.toLocalDate(),
                    subscription.getEndDate().toLocalDate()
            );

            if (daysRemaining == 7
                    || daysRemaining == 3
                    || daysRemaining == 1) {

                notifyOwner(
                        subscription,
                        NotificationType.SUBSCRIPTION_EXPIRING,
                        "Subscription expiring soon",
                        "Your "
                            + subscription.getPlan().getName()
                            + " plan expires in "
                            + daysRemaining
                            + " day(s). Renew your plan to avoid interruption.",
                        "SUBSCRIPTION_EXPIRING:"
                            + subscription.getId()
                            + ":"
                            + daysRemaining
                );
            }
        }
    }

    /**
     * Mark expired subscriptions as EXPIRED and notify
     * the organization owner.
     */
    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void expireSubscriptions() {

        LocalDateTime now = LocalDateTime.now();

        List<Subscription> expiredSubscriptions =
                subscriptionRepository
                    .findByStatusAndEndDateLessThanEqual(
                        SubscriptionStatus.ACTIVE,
                        now
                    );

        for (Subscription subscription : expiredSubscriptions) {

            notifyOwner(
                    subscription,
                    NotificationType.SUBSCRIPTION_EXPIRED,
                    "Subscription expired",
                    "Your "
                        + subscription.getPlan().getName()
                        + " subscription has expired. Purchase or activate a plan to continue.",
                    "SUBSCRIPTION_EXPIRED:"
                        + subscription.getId()
            );

            subscription.setStatus(SubscriptionStatus.EXPIRED);
        }

        if (!expiredSubscriptions.isEmpty()) {
            subscriptionRepository.saveAll(expiredSubscriptions);
        }
    }

    private void notifyOwner(
            Subscription subscription,
            NotificationType type,
            String title,
            String message,
            String eventKey) {

        Long organizationId =
                subscription.getOrganization().getId();

        Optional<User> owner =
                userRepository.findFirstByOrganizationIdAndRole_Name(
                        organizationId,
                        RoleType.OWNER
                );

        owner.ifPresent(user ->
                notificationService.createNotification(
                        user.getId(),
                        type,
                        title,
                        message,
                        eventKey
                )
        );
    }
}
