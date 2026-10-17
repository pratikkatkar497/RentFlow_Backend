
package com.RentFlow.entity;

import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

import com.RentFlow.enums.UnitClaimStatus;

@Entity
@Table(name = "unit_claims")
public class UnitClaim extends BaseEntity {

    // =========================================================
    // Unit being claimed
    // =========================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false)
    @JoinColumn(
            name = "unit_id",
            nullable = false)
    private Unit unit;

    // =========================================================
    // Organization requesting ownership
    // =========================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false)
    @JoinColumn(
            name = "requesting_organization_id",
            nullable = false)
    private Organization requestingOrganization;

    // =========================================================
    // User requesting ownership
    // =========================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false)
    @JoinColumn(
            name = "requesting_user_id",
            nullable = false)
    private User requestingUser;

    // =========================================================
    // Claim status
    // =========================================================

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 30)
    private UnitClaimStatus status =
            UnitClaimStatus.PENDING;

    // =========================================================
    // Request message
    // =========================================================

    @Column(
            name = "request_message",
            length = 1000)
    private String requestMessage;

    // =========================================================
    // Reviewed by Super Admin
    // =========================================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    // =========================================================
    // Reviewed At
    // =========================================================

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    // =========================================================
    // Review message
    // =========================================================

    @Column(
            name = "review_message",
            length = 1000)
    private String reviewMessage;

    // =========================================================
    // Constructor
    // =========================================================

    public UnitClaim() {
    }

    // =========================================================
    // Getters and Setters
    // =========================================================

    public Unit getUnit() {
        return unit;
    }

    public void setUnit(Unit unit) {
        this.unit = unit;
    }

    public Organization getRequestingOrganization() {
        return requestingOrganization;
    }

    public void setRequestingOrganization(
            Organization requestingOrganization) {

        this.requestingOrganization =
                requestingOrganization;
    }

    public User getRequestingUser() {
        return requestingUser;
    }

    public void setRequestingUser(
            User requestingUser) {

        this.requestingUser =
                requestingUser;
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

    public User getReviewedBy() {
        return reviewedBy;
    }

    public void setReviewedBy(User reviewedBy) {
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

    public void setReviewMessage(
            String reviewMessage) {

        this.reviewMessage = reviewMessage;
    }
}
