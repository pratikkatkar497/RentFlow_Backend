package com.RentFlow.dto.response;

public class AdminDashboardResponseDTO {

    // =========================================================
    // ORGANIZATIONS
    // =========================================================

    private long totalOrganizations;

    private long activeOrganizations;

    private long suspendedOrganizations;

    private long closedOrganizations;

    // =========================================================
    // USERS
    // =========================================================

    private long totalUsers;

    private long totalSuperAdmins;

    private long totalOwners;

    private long totalManagers;

    private long totalTenants;

    private long activeOwners;

    private long activeManagers;

    private long activeTenants;

    // =========================================================
    // PROPERTY
    // =========================================================

    private long totalProperties;

    // =========================================================
    // TENANT DOMAIN RECORDS
    // =========================================================

    private long totalTenantRecords;

    // =========================================================
    // LEASES
    // =========================================================

    private long totalLeases;

    private long activeLeases;

    private long terminatedLeases;

    private long expiredLeases;

    // =========================================================
    // PAYMENTS
    // =========================================================

    private long totalPayments;

    private long paidPayments;

    private long pendingPayments;

    private long overduePayments;

    // =========================================================
    // SUBSCRIPTIONS
    // =========================================================

    private long totalSubscriptions;

    private long activeSubscriptions;

    private long trialSubscriptions;

    private long expiredSubscriptions;

    private long cancelledSubscriptions;

    public AdminDashboardResponseDTO() {
    }

    // =========================================================
    // ORGANIZATIONS
    // =========================================================

    public long getTotalOrganizations() {
        return totalOrganizations;
    }

    public void setTotalOrganizations(
            long totalOrganizations) {

        this.totalOrganizations =
                totalOrganizations;
    }

    public long getActiveOrganizations() {
        return activeOrganizations;
    }

    public void setActiveOrganizations(
            long activeOrganizations) {

        this.activeOrganizations =
                activeOrganizations;
    }

    public long getSuspendedOrganizations() {
        return suspendedOrganizations;
    }

    public void setSuspendedOrganizations(
            long suspendedOrganizations) {

        this.suspendedOrganizations =
                suspendedOrganizations;
    }

    public long getClosedOrganizations() {
        return closedOrganizations;
    }

    public void setClosedOrganizations(
            long closedOrganizations) {

        this.closedOrganizations =
                closedOrganizations;
    }

    // =========================================================
    // USERS
    // =========================================================

    public long getTotalUsers() {
        return totalUsers;
    }

    public void setTotalUsers(
            long totalUsers) {

        this.totalUsers =
                totalUsers;
    }

    public long getTotalSuperAdmins() {
        return totalSuperAdmins;
    }

    public void setTotalSuperAdmins(
            long totalSuperAdmins) {

        this.totalSuperAdmins =
                totalSuperAdmins;
    }

    public long getTotalOwners() {
        return totalOwners;
    }

    public void setTotalOwners(
            long totalOwners) {

        this.totalOwners =
                totalOwners;
    }

    public long getTotalManagers() {
        return totalManagers;
    }

    public void setTotalManagers(
            long totalManagers) {

        this.totalManagers =
                totalManagers;
    }

    public long getTotalTenants() {
        return totalTenants;
    }

    public void setTotalTenants(
            long totalTenants) {

        this.totalTenants =
                totalTenants;
    }

    public long getActiveOwners() {
        return activeOwners;
    }

    public void setActiveOwners(
            long activeOwners) {

        this.activeOwners =
                activeOwners;
    }

    public long getActiveManagers() {
        return activeManagers;
    }

    public void setActiveManagers(
            long activeManagers) {

        this.activeManagers =
                activeManagers;
    }

    public long getActiveTenants() {
        return activeTenants;
    }

    public void setActiveTenants(
            long activeTenants) {

        this.activeTenants =
                activeTenants;
    }

    // =========================================================
    // PROPERTY
    // =========================================================

    public long getTotalProperties() {
        return totalProperties;
    }

    public void setTotalProperties(
            long totalProperties) {

        this.totalProperties =
                totalProperties;
    }

    // =========================================================
    // TENANT RECORDS
    // =========================================================

    public long getTotalTenantRecords() {
        return totalTenantRecords;
    }

    public void setTotalTenantRecords(
            long totalTenantRecords) {

        this.totalTenantRecords =
                totalTenantRecords;
    }

    // =========================================================
    // LEASES
    // =========================================================

    public long getTotalLeases() {
        return totalLeases;
    }

    public void setTotalLeases(
            long totalLeases) {

        this.totalLeases =
                totalLeases;
    }

    public long getActiveLeases() {
        return activeLeases;
    }

    public void setActiveLeases(
            long activeLeases) {

        this.activeLeases =
                activeLeases;
    }

    public long getTerminatedLeases() {
        return terminatedLeases;
    }

    public void setTerminatedLeases(
            long terminatedLeases) {

        this.terminatedLeases =
                terminatedLeases;
    }

    public long getExpiredLeases() {
        return expiredLeases;
    }

    public void setExpiredLeases(
            long expiredLeases) {

        this.expiredLeases =
                expiredLeases;
    }

    // =========================================================
    // PAYMENTS
    // =========================================================

    public long getTotalPayments() {
        return totalPayments;
    }

    public void setTotalPayments(
            long totalPayments) {

        this.totalPayments =
                totalPayments;
    }

    public long getPaidPayments() {
        return paidPayments;
    }

    public void setPaidPayments(
            long paidPayments) {

        this.paidPayments =
                paidPayments;
    }

    public long getPendingPayments() {
        return pendingPayments;
    }

    public void setPendingPayments(
            long pendingPayments) {

        this.pendingPayments =
                pendingPayments;
    }

    public long getOverduePayments() {
        return overduePayments;
    }

    public void setOverduePayments(
            long overduePayments) {

        this.overduePayments =
                overduePayments;
    }

    // =========================================================
    // SUBSCRIPTIONS
    // =========================================================

    public long getTotalSubscriptions() {
        return totalSubscriptions;
    }

    public void setTotalSubscriptions(
            long totalSubscriptions) {

        this.totalSubscriptions =
                totalSubscriptions;
    }

    public long getActiveSubscriptions() {
        return activeSubscriptions;
    }

    public void setActiveSubscriptions(
            long activeSubscriptions) {

        this.activeSubscriptions =
                activeSubscriptions;
    }

    public long getTrialSubscriptions() {
        return trialSubscriptions;
    }

    public void setTrialSubscriptions(
            long trialSubscriptions) {

        this.trialSubscriptions =
                trialSubscriptions;
    }

    public long getExpiredSubscriptions() {
        return expiredSubscriptions;
    }

    public void setExpiredSubscriptions(
            long expiredSubscriptions) {

        this.expiredSubscriptions =
                expiredSubscriptions;
    }

    public long getCancelledSubscriptions() {
        return cancelledSubscriptions;
    }

    public void setCancelledSubscriptions(
            long cancelledSubscriptions) {

        this.cancelledSubscriptions =
                cancelledSubscriptions;
    }
}