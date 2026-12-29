package com.RentFlow.dto.request;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class SubmitUpiUtrRequestDTO {

    @NotBlank(message = "UTR number is required")
    @Size(max = 60, message = "UTR cannot exceed 60 characters")
    private String utr;

    public String getUtr() {
        return utr;
    }

    public void setUtr(String utr) {
        this.utr = utr;
    }
}