package com.RentFlow.dto.response;

public class RentRazorpayOrderResponseDTO {

    private String keyId;
    private String orderId;
    private Long amount;
    private String currency;
    private Long paymentId;
    private String description;

    public RentRazorpayOrderResponseDTO() {
    }

    public RentRazorpayOrderResponseDTO(
            String keyId,
            String orderId,
            Long amount,
            String currency,
            Long paymentId,
            String description) {

        this.keyId = keyId;
        this.orderId = orderId;
        this.amount = amount;
        this.currency = currency;
        this.paymentId = paymentId;
        this.description = description;
    }

    public String getKeyId() {
        return keyId;
    }

    public String getOrderId() {
        return orderId;
    }

    public Long getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public String getDescription() {
        return description;
    }
}