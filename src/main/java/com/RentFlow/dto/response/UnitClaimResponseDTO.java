
package com.RentFlow.dto.response;

import java.time.LocalDateTime;

import com.RentFlow.enums.UnitClaimStatus;

public class UnitClaimResponseDTO {

    private Long id;

    private Long unitId;

    private String unitNumber;

    private Long propertyId;

    private String propertyName;

    private Long requestingOrganizationId;

    private String requestingOrganizationName;

    private Long requestingUserId;

    private String requestingUserName;

    private UnitClaimStatus status;

    private String requestMessage;

    private Long reviewedBy;

    private LocalDateTime reviewedAt;

    private String reviewMessage;

    public UnitClaimResponseDTO() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUnitId() {
        return unitId;
    }

    public void setUnitId(Long unitId) {
        this.unitId = unitId;
    }

    public String getUnitNumber() {
        return unitNumber;
    }

    public void setUnitNumber(String unitNumber) {
        this.unitNumber = unitNumber;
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

        this.requestingOrganizationId =
                requestingOrganizationId;
    }

    public String getRequestingOrganizationName() {
        return requestingOrganizationName;
    }

    public void setRequestingOrganizationName(
            String requestingOrganizationName) {

        this.requestingOrganizationName =
                requestingOrganizationName;
    }

    public Long getRequestingUserId() {
        return requestingUserId;
    }

    public void setRequestingUserId(
            Long requestingUserId) {

        this.requestingUserId =
                requestingUserId;
    }

    public String getRequestingUserName() {
        return requestingUserName;
    }

    public void setRequestingUserName(
            String requestingUserName) {

        this.requestingUserName =
                requestingUserName;
    }

    public UnitClaimStatus getStatus() {
        return status;
    }

    public void setStatus(UnitClaimStatus status) {
        this.status = status;
    }

    public String getRequestMessage() {
        return requestMessage;
    }

    public void setRequestMessage(
            String requestMessage) {

        this.requestMessage = requestMessage;
    }

    public Long getReviewedBy() {
        return reviewedBy;
    }

    public void setReviewedBy(Long reviewedBy) {
        this.reviewedBy = reviewedBy;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(
            LocalDateTime reviewedAt) {

        this.reviewedAt = reviewedAt;
    }

    public String getReviewMessage() {
        return reviewMessage;
    }

    public void setReviewMessage(String reviewMessage) {
        this.reviewMessage = reviewMessage;
    }
}
