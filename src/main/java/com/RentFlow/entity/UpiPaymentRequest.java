package com.RentFlow.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.JoinColumn;
import javax.persistence.OneToOne;
import javax.persistence.Table;

@Entity
@Table(name = "upi_payment_requests")
public class UpiPaymentRequest extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "payment_id",
        nullable = false,
        unique = true
    )
    private Payment payment;

    @Column(
        name = "transaction_reference",
        nullable = false,
        unique = true,
        length = 60
    )
    private String transactionReference;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "payee_name", nullable = false, length = 120)
    private String payeeName;

    @Column(name = "upi_id", nullable = false, length = 120)
    private String upiId;

    // Actual UTR submitted by the tenant after payment.
    @Column(
        name = "submitted_utr",
        unique = true,
        length = 60
    )
    private String submittedUtr;

    @Column(name = "utr_submitted_at")
    private LocalDateTime utrSubmittedAt;

    public UpiPaymentRequest() {
    }

    public Payment getPayment() {
        return payment;
    }

    public void setPayment(Payment payment) {
        this.payment = payment;
    }

    public String getTransactionReference() {
        return transactionReference;
    }

    public void setTransactionReference(String transactionReference) {
        this.transactionReference = transactionReference;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getPayeeName() {
        return payeeName;
    }

    public void setPayeeName(String payeeName) {
        this.payeeName = payeeName;
    }

    public String getUpiId() {
        return upiId;
    }

    public void setUpiId(String upiId) {
        this.upiId = upiId;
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