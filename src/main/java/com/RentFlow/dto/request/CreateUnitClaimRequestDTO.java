
package com.RentFlow.dto.request;

import javax.validation.constraints.Size;

public class CreateUnitClaimRequestDTO {

    @Size(
            max = 1000,
            message = "Request message must not exceed 1000 characters")
    private String requestMessage;

    public CreateUnitClaimRequestDTO() {
    }

    public String getRequestMessage() {
        return requestMessage;
    }

    public void setRequestMessage(
            String requestMessage) {

        this.requestMessage = requestMessage;
    }
}
