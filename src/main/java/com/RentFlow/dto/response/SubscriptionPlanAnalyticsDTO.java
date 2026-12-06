
package com.RentFlow.dto.response;

public class SubscriptionPlanAnalyticsDTO {

    private Long planId;
    private String planName;
    private Long totalOrganizations;
    private Long totalOwners;
    private Long activeSubscriptions;
    private Long trialSubscriptions;
    private Long expiredSubscriptions;
    private Long cancelledSubscriptions;

    public SubscriptionPlanAnalyticsDTO(
            Long planId,
            String planName,
            Long totalOrganizations,
            Long totalOwners,
            Long activeSubscriptions,
            Long trialSubscriptions,
            Long expiredSubscriptions,
            Long cancelledSubscriptions) {

        this.planId = planId;
        this.planName = planName;
        this.totalOrganizations = totalOrganizations;
        this.totalOwners = totalOwners;
        this.activeSubscriptions = activeSubscriptions;
        this.trialSubscriptions = trialSubscriptions;
        this.expiredSubscriptions = expiredSubscriptions;
        this.cancelledSubscriptions = cancelledSubscriptions;
    }

    public Long getPlanId() {
        return planId;
    }

    public String getPlanName() {
        return planName;
    }

    public Long getTotalOrganizations() {
        return totalOrganizations;
    }

    public Long getTotalOwners() {
        return totalOwners;
    }

    public Long getActiveSubscriptions() {
        return activeSubscriptions;
    }

    public Long getTrialSubscriptions() {
        return trialSubscriptions;
    }

    public Long getExpiredSubscriptions() {
        return expiredSubscriptions;
    }

    public Long getCancelledSubscriptions() {
        return cancelledSubscriptions;
    }
}
