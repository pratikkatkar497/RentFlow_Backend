
package com.RentFlow.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class SubscriptionDashboardResponseDTO {

    private Long subscriptionId;

    private Long organizationId;
    private String organizationName;

    // Original subscription details - preserved for billing history.
    private Long planId;
    private String planName;
    private BigDecimal price;

    private String status;

    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private LocalDate renewalDate;

    private Boolean autoRenew;

    // Plan whose limits currently apply.
    private Long effectivePlanId;
    private String effectivePlanName;

    private Integer effectiveMaxProperties;
    private Integer effectiveMaxUnits;
    private Integer effectiveMaxTenants;
    private Integer effectiveMaxUsers;

    private Boolean usingFreePlanFallback;

    public SubscriptionDashboardResponseDTO() {
    }

    public Long getSubscriptionId() {
        return subscriptionId;
    }

    public void setSubscriptionId(Long subscriptionId) {
        this.subscriptionId = subscriptionId;
    }

    public Long getOrganizationId() {
        return organizationId;
    }

    public void setOrganizationId(Long organizationId) {
        this.organizationId = organizationId;
    }

    public String getOrganizationName() {
        return organizationName;
    }

    public void setOrganizationName(String organizationName) {
        this.organizationName = organizationName;
    }

    public Long getPlanId() {
        return planId;
    }

    public void setPlanId(Long planId) {
        this.planId = planId;
    }

    public String getPlanName() {
        return planName;
    }

    public void setPlanName(String planName) {
        this.planName = planName;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    public LocalDateTime getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDateTime endDate) {
        this.endDate = endDate;
    }

    public LocalDate getRenewalDate() {
        return renewalDate;
    }

    public void setRenewalDate(LocalDate renewalDate) {
        this.renewalDate = renewalDate;
    }

    public Boolean getAutoRenew() {
        return autoRenew;
    }

    public void setAutoRenew(Boolean autoRenew) {
        this.autoRenew = autoRenew;
    }

    public Long getEffectivePlanId() {
        return effectivePlanId;
    }

    public void setEffectivePlanId(Long effectivePlanId) {
        this.effectivePlanId = effectivePlanId;
    }

    public String getEffectivePlanName() {
        return effectivePlanName;
    }

    public void setEffectivePlanName(String effectivePlanName) {
        this.effectivePlanName = effectivePlanName;
    }

    public Integer getEffectiveMaxProperties() {
        return effectiveMaxProperties;
    }

    public void setEffectiveMaxProperties(Integer effectiveMaxProperties) {
        this.effectiveMaxProperties = effectiveMaxProperties;
    }

    public Integer getEffectiveMaxUnits() {
        return effectiveMaxUnits;
    }

    public void setEffectiveMaxUnits(Integer effectiveMaxUnits) {
        this.effectiveMaxUnits = effectiveMaxUnits;
    }

    public Integer getEffectiveMaxTenants() {
        return effectiveMaxTenants;
    }

    public void setEffectiveMaxTenants(Integer effectiveMaxTenants) {
        this.effectiveMaxTenants = effectiveMaxTenants;
    }

    public Integer getEffectiveMaxUsers() {
        return effectiveMaxUsers;
    }

    public void setEffectiveMaxUsers(Integer effectiveMaxUsers) {
        this.effectiveMaxUsers = effectiveMaxUsers;
    }

    public Boolean getUsingFreePlanFallback() {
        return usingFreePlanFallback;
    }

    public void setUsingFreePlanFallback(Boolean usingFreePlanFallback) {
        this.usingFreePlanFallback = usingFreePlanFallback;
    }
}
