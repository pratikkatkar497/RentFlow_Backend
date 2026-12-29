
package com.RentFlow.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.RentFlow.enums.PaymentStatus;

public class OwnerUpiVerificationResponseDTO {

    private Long paymentId;
    private BigDecimal amount;
    private LocalDate dueDate;
    private PaymentStatus paymentStatus;

    private String tenantName;
    private String propertyName;

    private String generatedReference;
    private String submittedUtr;
    private LocalDateTime utrSubmittedAt;

    public Long getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(Long paymentId) {
        this.paymentId = paymentId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getTenantName() {
        return tenantName;
    }

    public void setTenantName(String tenantName) {
        this.tenantName = tenantName;
    }

    public String getPropertyName() {
        return propertyName;
    }

    public void setPropertyName(String propertyName) {
        this.propertyName = propertyName;
    }

    public String getGeneratedReference() {
        return generatedReference;
    }

    public void setGeneratedReference(String generatedReference) {
        this.generatedReference = generatedReference;
    }

    public String getSubmittedUtr() {
        return submittedUtr;
    }

    public void setSubmittedUtr(String submittedUtr) {
        this.submittedUtr = submittedUtr;
    }

    public LocalDateTime getUtrSubmittedAt() {
        return utrSubmittedAt;
    }

    public void setUtrSubmittedAt(LocalDateTime utrSubmittedAt) {
        this.utrSubmittedAt = utrSubmittedAt;
    }
}
