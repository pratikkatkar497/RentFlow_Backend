
package com.RentFlow.dto.response;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AdminReportsResponseDTO {

    private LocalDate startDate;
    private LocalDate endDate;

    // Platform-wide organization statistics
    private long totalOrganizations;
    private long activeOrganizations;
    private long suspendedOrganizations;
    private long closedOrganizations;

    // Platform-wide owner statistics
    private long totalOwners;
    private long enabledOwners;
    private long disabledOwners;

    // Platform-wide subscription statistics
    private long totalSubscriptions;

    private Map<String, Long> subscriptionsByStatus =
            new LinkedHashMap<>();

    private Map<String, Long> subscriptionsByPlan =
            new LinkedHashMap<>();

    // Registration trends for the selected date range
    private List<MonthlyCount> monthlyOrganizationRegistrations;
    private List<MonthlyCount> monthlyOwnerRegistrations;

    // Platform-wide Property Access Request statistics
    private long totalPropertyAccessRequests;
    private long pendingPropertyAccessRequests;
    private long approvedPropertyAccessRequests;
    private long rejectedPropertyAccessRequests;
    private long cancelledPropertyAccessRequests;

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public long getTotalOrganizations() {
        return totalOrganizations;
    }

    public void setTotalOrganizations(long totalOrganizations) {
        this.totalOrganizations = totalOrganizations;
    }

    public long getActiveOrganizations() {
        return activeOrganizations;
    }

    public void setActiveOrganizations(long activeOrganizations) {
        this.activeOrganizations = activeOrganizations;
    }

    public long getSuspendedOrganizations() {
        return suspendedOrganizations;
    }

    public void setSuspendedOrganizations(long suspendedOrganizations) {
        this.suspendedOrganizations = suspendedOrganizations;
    }

    public long getClosedOrganizations() {
        return closedOrganizations;
    }

    public void setClosedOrganizations(long closedOrganizations) {
        this.closedOrganizations = closedOrganizations;
    }

    public long getTotalOwners() {
        return totalOwners;
    }

    public void setTotalOwners(long totalOwners) {
        this.totalOwners = totalOwners;
    }

    public long getEnabledOwners() {
        return enabledOwners;
    }

    public void setEnabledOwners(long enabledOwners) {
        this.enabledOwners = enabledOwners;
    }

    public long getDisabledOwners() {
        return disabledOwners;
    }

    public void setDisabledOwners(long disabledOwners) {
        this.disabledOwners = disabledOwners;
    }

    public long getTotalSubscriptions() {
        return totalSubscriptions;
    }

    public void setTotalSubscriptions(long totalSubscriptions) {
        this.totalSubscriptions = totalSubscriptions;
    }

    public Map<String, Long> getSubscriptionsByStatus() {
        return subscriptionsByStatus;
    }

    public void setSubscriptionsByStatus(
            Map<String, Long> subscriptionsByStatus) {
        this.subscriptionsByStatus = subscriptionsByStatus;
    }

    public Map<String, Long> getSubscriptionsByPlan() {
        return subscriptionsByPlan;
    }

    public void setSubscriptionsByPlan(
            Map<String, Long> subscriptionsByPlan) {
        this.subscriptionsByPlan = subscriptionsByPlan;
    }

    public List<MonthlyCount> getMonthlyOrganizationRegistrations() {
        return monthlyOrganizationRegistrations;
    }

    public void setMonthlyOrganizationRegistrations(
            List<MonthlyCount> monthlyOrganizationRegistrations) {
        this.monthlyOrganizationRegistrations =
                monthlyOrganizationRegistrations;
    }

    public List<MonthlyCount> getMonthlyOwnerRegistrations() {
        return monthlyOwnerRegistrations;
    }

    public void setMonthlyOwnerRegistrations(
            List<MonthlyCount> monthlyOwnerRegistrations) {
        this.monthlyOwnerRegistrations = monthlyOwnerRegistrations;
    }

    public long getTotalPropertyAccessRequests() {
        return totalPropertyAccessRequests;
    }

    public void setTotalPropertyAccessRequests(long value) {
        this.totalPropertyAccessRequests = value;
    }

    public long getPendingPropertyAccessRequests() {
        return pendingPropertyAccessRequests;
    }

    public void setPendingPropertyAccessRequests(long value) {
        this.pendingPropertyAccessRequests = value;
    }

    public long getApprovedPropertyAccessRequests() {
        return approvedPropertyAccessRequests;
    }

    public void setApprovedPropertyAccessRequests(long value) {
        this.approvedPropertyAccessRequests = value;
    }

    public long getRejectedPropertyAccessRequests() {
        return rejectedPropertyAccessRequests;
    }

    public void setRejectedPropertyAccessRequests(long value) {
        this.rejectedPropertyAccessRequests = value;
    }

    public long getCancelledPropertyAccessRequests() {
        return cancelledPropertyAccessRequests;
    }

    public void setCancelledPropertyAccessRequests(long value) {
        this.cancelledPropertyAccessRequests = value;
    }

    public static class MonthlyCount {

        private String month;
        private long count;

        public MonthlyCount() {
        }

        public MonthlyCount(String month, long count) {
            this.month = month;
            this.count = count;
        }

        public String getMonth() {
            return month;
        }

        public void setMonth(String month) {
            this.month = month;
        }

        public long getCount() {
            return count;
        }

        public void setCount(long count) {
            this.count = count;
        }
    }
}
