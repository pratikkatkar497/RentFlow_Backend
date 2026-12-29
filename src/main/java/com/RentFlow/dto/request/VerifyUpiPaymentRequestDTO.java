package com.RentFlow.dto.request;

import javax.validation.constraints.AssertTrue;

public class VerifyUpiPaymentRequestDTO {

    @AssertTrue(message = "Please confirm that the UPI payment was received")
    private Boolean confirmReceived;

    public Boolean getConfirmReceived() {
        return confirmReceived;
    }

    public void setConfirmReceived(Boolean confirmReceived) {
        this.confirmReceived = confirmReceived;
    }
}