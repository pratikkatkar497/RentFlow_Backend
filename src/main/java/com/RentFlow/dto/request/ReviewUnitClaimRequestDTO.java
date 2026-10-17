
package com.RentFlow.dto.request;

import javax.validation.constraints.Size;

public class ReviewUnitClaimRequestDTO {

    @Size(
            max = 1000,
            message = "Review message must not exceed 1000 characters")
    private String reviewMessage;

    public ReviewUnitClaimRequestDTO() {
    }

    public String getReviewMessage() {
        return reviewMessage;
    }

    public void setReviewMessage(
            String reviewMessage) {

        this.reviewMessage = reviewMessage;
    }
}
