
package com.RentFlow.dto.response;

import java.time.LocalDateTime;

import com.RentFlow.enums.PropertyAccessRequestStatus;

public class PropertyAccessRequestResponseDTO {

    private Long id;
    private Long propertyId;
    private String propertyName;
    private Long requestingOrganizationId;
    private String requestingOrganizationName;
    private Long requestingUserId;
    private String requestingUserName;
    private PropertyAccessRequestStatus status;
    private String requestMessage;
    private LocalDateTime requestedAt;
    private Long reviewedByUserId;
    private LocalDateTime reviewedAt;
    private String reviewNote;

    public PropertyAccessRequestResponseDTO() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPropertyId() {
        return propertyId;
    }

    public void setPropertyId(Long propertyId) {
        this.propertyId = propertyId;
    }

    public String getPropertyName() {
        return propertyName;
    }

    public void setPropertyName(String propertyName) {
        this.propertyName = propertyName;
    }

    public Long getRequestingOrganizationId() {
        return requestingOrganizationId;
    }

    public void setRequestingOrganizationId(
            Long requestingOrganizationId) {
        this.requestingOrganizationId = requestingOrganizationId;
    }

    public String getRequestingOrganizationName() {
        return requestingOrganizationName;
    }

    public void setRequestingOrganizationName(
            String requestingOrganizationName) {
        this.requestingOrganizationName = requestingOrganizationName;
    }

    public Long getRequestingUserId() {
        return requestingUserId;
    }

    public void setRequestingUserId(Long requestingUserId) {
        this.requestingUserId = requestingUserId;
    }

    public String getRequestingUserName() {
        return requestingUserName;
    }

    public void setRequestingUserName(String requestingUserName) {
        this.requestingUserName = requestingUserName;
    }

    public PropertyAccessRequestStatus getStatus() {
        return status;
    }

    public void setStatus(PropertyAccessRequestStatus status) {
        this.status = status;
    }

    public String getRequestMessage() {
        return requestMessage;
    }

    public void setRequestMessage(String requestMessage) {
        this.requestMessage = requestMessage;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public void setRequestedAt(LocalDateTime requestedAt) {
        this.requestedAt = requestedAt;
    }

    public Long getReviewedByUserId() {
        return reviewedByUserId;
    }

    public void setReviewedByUserId(Long reviewedByUserId) {
        this.reviewedByUserId = reviewedByUserId;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public String getReviewNote() {
        return reviewNote;
    }

    public void setReviewNote(String reviewNote) {
        this.reviewNote = reviewNote;
    }
}
