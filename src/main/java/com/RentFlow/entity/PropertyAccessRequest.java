
package com.RentFlow.entity;

import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.Index;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

import com.RentFlow.enums.PropertyAccessRequestStatus;

@Entity
@Table(
    name = "property_access_requests",
    indexes = {
        @Index(
            name = "idx_par_property_status",
            columnList = "property_id,status"
        ),
        @Index(
            name = "idx_par_requesting_org_status",
            columnList = "requesting_organization_id,status"
        )
    }
)
public class PropertyAccessRequest extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "property_id", nullable = false)
    private Property property;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "requesting_organization_id",
        nullable = false
    )
    private Organization requestingOrganization;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requesting_user_id", nullable = false)
    private User requestingUser;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PropertyAccessRequestStatus status =
        PropertyAccessRequestStatus.PENDING;

    @Column(name = "request_message", length = 1000)
    private String requestMessage;

    @Column(name = "requested_at", nullable = false)
    private LocalDateTime requestedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_user_id")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "review_note", length = 1000)
    private String reviewNote;

    public PropertyAccessRequest() {
    }

    public Property getProperty() {
        return property;
    }

    public void setProperty(Property property) {
        this.property = property;
    }

    public Organization getRequestingOrganization() {
        return requestingOrganization;
    }

    public void setRequestingOrganization(
            Organization requestingOrganization) {
        this.requestingOrganization = requestingOrganization;
    }

    public User getRequestingUser() {
        return requestingUser;
    }

    public void setRequestingUser(User requestingUser) {
        this.requestingUser = requestingUser;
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

    public User getReviewedBy() {
        return reviewedBy;
    }

    public void setReviewedBy(User reviewedBy) {
        this.reviewedBy = reviewedBy;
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
