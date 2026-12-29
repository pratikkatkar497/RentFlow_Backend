package com.RentFlow.dto.response;

import java.math.BigDecimal;

public class UpiPaymentRequestResponseDTO {

    private Long paymentId;
    private BigDecimal amount;
    private String payeeName;
    private String upiId;
    private String transactionReference;
    private String upiPaymentLink;
    private String qrCodeBase64;
    private String currency = "INR";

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

    public String getTransactionReference() {
        return transactionReference;
    }

    public void setTransactionReference(String transactionReference) {
        this.transactionReference = transactionReference;
    }

    public String getUpiPaymentLink() {
        return upiPaymentLink;
    }

    public void setUpiPaymentLink(String upiPaymentLink) {
        this.upiPaymentLink = upiPaymentLink;
    }

    public String getQrCodeBase64() {
        return qrCodeBase64;
    }

    public void setQrCodeBase64(String qrCodeBase64) {
        this.qrCodeBase64 = qrCodeBase64;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }
}