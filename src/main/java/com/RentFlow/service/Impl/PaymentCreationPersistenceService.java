package com.RentFlow.service.Impl;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.entity.Lease;
import com.RentFlow.entity.Payment;
import com.RentFlow.entity.Property;
import com.RentFlow.entity.Tenant;
import com.RentFlow.entity.User;
import com.RentFlow.enums.NotificationType;
import com.RentFlow.repository.PaymentRepository;
import com.RentFlow.repository.UserRepository;

@Service
public class PaymentCreationPersistenceService {

    private final PaymentRepository paymentRepository;

    private final UserRepository userRepository;

    private final NotificationOutboxService notificationOutboxService;

    public PaymentCreationPersistenceService(
            PaymentRepository paymentRepository,
            UserRepository userRepository,
            NotificationOutboxService notificationOutboxService) {

        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.notificationOutboxService = notificationOutboxService;
    }

    /**
     * Saves a scheduled payment in an independent transaction.
     *
     * The payment and its notification outbox event are persisted
     * within this same transaction.
     *
     * If the payment or outbox insert fails, this transaction rolls
     * back. The caller can catch DataIntegrityViolationException
     * and continue processing other leases.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Payment saveGeneratedPayment(Payment payment) {

        validatePayment(payment);

        Payment savedPayment =
                paymentRepository.saveAndFlush(payment);

        enqueuePaymentDueNotification(savedPayment);

        return savedPayment;
    }

    private void enqueuePaymentDueNotification(
            Payment payment) {

        Lease lease = payment.getLease();

        Tenant tenant = lease.getTenant();

        if (tenant == null || tenant.getEmail() == null
                || tenant.getEmail().trim().isEmpty()) {
            return;
        }

        User tenantUser = userRepository
                .findByEmail(tenant.getEmail())
                .orElse(null);

        /*
         * Preserve the payment if no corresponding tenant user
         * exists. In this case, there is no valid recipient for
         * the notification.
         */
        if (tenantUser == null) {
            return;
        }

        Property property = lease.getUnit().getProperty();

        String propertyName =
                property != null
                        ? property.getPropertyName()
                        : "your rental property";

        String title = "Payment Due";

        String message =
                "Your rent payment of ₹"
                        + payment.getAmount()
                        + " is due on "
                        + payment.getDueDate()
                        + " for property "
                        + propertyName;

        notificationOutboxService.enqueue(
                "PAYMENT_DUE:" + savedPaymentId(payment),
                tenantUser.getId(),
                NotificationType.PAYMENT_DUE,
                title,
                message
        );
    }

    private Long savedPaymentId(Payment payment) {

        if (payment.getId() == null) {
            throw new IllegalStateException(
                    "Generated payment must be saved before "
                            + "creating its notification event"
            );
        }

        return payment.getId();
    }

    private void validatePayment(Payment payment) {

        if (payment == null) {
            throw new IllegalArgumentException(
                    "Payment must not be null"
            );
        }

        if (payment.getLease() == null) {
            throw new IllegalArgumentException(
                    "Payment lease must not be null"
            );
        }

        if (payment.getLease().getTenant() == null) {
            throw new IllegalArgumentException(
                    "Payment lease must have a tenant"
            );
        }

        if (payment.getLease().getUnit() == null) {
            throw new IllegalArgumentException(
                    "Payment lease must have a unit"
            );
        }

        if (payment.getDueDate() == null) {
            throw new IllegalArgumentException(
                    "Payment due date must not be null"
            );
        }

        if (payment.getAmount() == null
                || payment.getAmount().signum() <= 0) {
            throw new IllegalArgumentException(
                    "Payment amount must be greater than zero"
            );
        }

        if (payment.getId() != null) {
            throw new IllegalArgumentException(
                    "Generated payment must be a new payment"
            );
        }
    }
}