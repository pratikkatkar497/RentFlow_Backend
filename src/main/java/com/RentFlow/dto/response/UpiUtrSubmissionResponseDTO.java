package com.RentFlow.dto.response;

import java.time.LocalDateTime;

public class UpiUtrSubmissionResponseDTO {

    private Long paymentId;

    private String generatedReference;

    private String utr;

    private LocalDateTime submittedAt;

    private String verificationStatus;

    public Long getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(Long paymentId) {
        this.paymentId = paymentId;
    }

    public String getGeneratedReference() {
        return generatedReference;
    }

    public void setGeneratedReference(String generatedReference) {
        this.generatedReference = generatedReference;
    }

    public String getUtr() {
        return utr;
    }

    public void setUtr(String utr) {
        this.utr = utr;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public String getVerificationStatus() {
        return verificationStatus;
    }

    public void setVerificationStatus(String verificationStatus) {
        this.verificationStatus = verificationStatus;
    }
}