package com.RentFlow.dto.response;

import java.time.LocalDateTime;

import com.RentFlow.enums.PropertyAccessStatus;
import com.RentFlow.enums.PropertyAccessType;

public class PropertyAccessResponseDTO {

    private Long id;

    private Long propertyId;

    private Long organizationId;

    private Long userId;

    private String userName;

    private String userEmail;

    private PropertyAccessType accessType;

    private PropertyAccessStatus status;

    private LocalDateTime grantedAt;

    private LocalDateTime revokedAt;

    public PropertyAccessResponseDTO() {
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

    public Long getOrganizationId() {
        return organizationId;
    }

    public void setOrganizationId(Long organizationId) {
        this.organizationId = organizationId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public PropertyAccessType getAccessType() {
        return accessType;
    }

    public void setAccessType(PropertyAccessType accessType) {
        this.accessType = accessType;
    }

    public PropertyAccessStatus getStatus() {
        return status;
    }

    public void setStatus(PropertyAccessStatus status) {
        this.status = status;
    }

    public LocalDateTime getGrantedAt() {
        return grantedAt;
    }

    public void setGrantedAt(LocalDateTime grantedAt) {
        this.grantedAt = grantedAt;
    }

    public LocalDateTime getRevokedAt() {
        return revokedAt;
    }

    public void setRevokedAt(LocalDateTime revokedAt) {
        this.revokedAt = revokedAt;
    }
}