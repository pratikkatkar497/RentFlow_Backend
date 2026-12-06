package com.RentFlow.dto.response;

import java.math.BigDecimal;

public class RazorpayOrderResponseDTO {

    private String keyId;
    private String orderId;
    private Long amount;
    private String currency;
    private String planName;
    private BigDecimal planPrice;

    public RazorpayOrderResponseDTO() {
    }

    public RazorpayOrderResponseDTO(
            String keyId,
            String orderId,
            Long amount,
            String currency,
            String planName,
            BigDecimal planPrice) {
        this.keyId = keyId;
        this.orderId = orderId;
        this.amount = amount;
        this.currency = currency;
        this.planName = planName;
        this.planPrice = planPrice;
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

    public String getPlanName() {
        return planName;
    }

    public BigDecimal getPlanPrice() {
        return planPrice;
    }
}