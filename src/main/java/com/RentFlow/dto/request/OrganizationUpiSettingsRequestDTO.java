
package com.RentFlow.dto.request;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

public class OrganizationUpiSettingsRequestDTO {

    @NotBlank(message = "Payee name is required")
    @Size(max = 120, message = "Payee name cannot exceed 120 characters")
    private String payeeName;

    @NotBlank(message = "UPI ID is required")
    @Size(max = 120)
    @Pattern(
        regexp = "^[A-Za-z0-9._-]{2,100}@[A-Za-z0-9.-]{2,60}$",
        message = "Enter a valid UPI ID"
    )
    private String upiId;

    private boolean enabled;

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

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
