
package com.RentFlow.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.RentFlow.enums.PaymentOrderStatus;

public class SubscriptionPurchaseHistoryDTO {

    private Long paymentOrderId;
    private Long ownerId;
    private String ownerName;
    private String ownerEmail;

    private Long organizationId;
    private String organizationName;

    private Long planId;
    private String planName;

    private BigDecimal amount;
    private String currency;
    private PaymentOrderStatus status;

    private String razorpayOrderId;
    private String razorpayPaymentId;

    private LocalDateTime createdAt;
    private LocalDateTime paidAt;

    public SubscriptionPurchaseHistoryDTO(
            Long paymentOrderId,
            Long ownerId,
            String ownerName,
            String ownerEmail,
            Long organizationId,
            String organizationName,
            Long planId,
            String planName,
            BigDecimal amount,
            String currency,
            PaymentOrderStatus status,
            String razorpayOrderId,
            String razorpayPaymentId,
            LocalDateTime createdAt,
            LocalDateTime paidAt) {

        this.paymentOrderId = paymentOrderId;
        this.ownerId = ownerId;
        this.ownerName = ownerName;
        this.ownerEmail = ownerEmail;
        this.organizationId = organizationId;
        this.organizationName = organizationName;
        this.planId = planId;
        this.planName = planName;
        this.amount = amount;
        this.currency = currency;
        this.status = status;
        this.razorpayOrderId = razorpayOrderId;
        this.razorpayPaymentId = razorpayPaymentId;
        this.createdAt = createdAt;
        this.paidAt = paidAt;
    }

    public Long getPaymentOrderId() {
        return paymentOrderId;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public String getOwnerEmail() {
        return ownerEmail;
    }

    public Long getOrganizationId() {
        return organizationId;
    }

    public String getOrganizationName() {
        return organizationName;
    }

    public Long getPlanId() {
        return planId;
    }

    public String getPlanName() {
        return planName;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public PaymentOrderStatus getStatus() {
        return status;
    }

    public String getRazorpayOrderId() {
        return razorpayOrderId;
    }

    public String getRazorpayPaymentId() {
        return razorpayPaymentId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }
}
