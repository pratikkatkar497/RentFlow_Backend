
package com.RentFlow.dto.request;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class RejectUpiPaymentRequestDTO {

    @NotBlank(message = "Please provide a rejection reason")
    @Size(max = 500, message = "Rejection reason cannot exceed 500 characters")
    private String reason;

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
