
package com.RentFlow.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

public class OwnerReportResponseDTO {

    private LocalDate startDate;
    private LocalDate endDate;

    // Property and unit statistics
    private long totalProperties;
    private long totalUnits;
    private long occupiedUnits;
    private long vacantUnits;
    private long maintenanceUnits;
    private long inactiveUnits;
    private double occupancyRate;

    // Tenant and lease statistics
    private long totalTenants;
    private long activeLeases;
    private long expiredLeases;
    private long terminatedLeases;
    private long upcomingExpirations;

    // Existing aggregate financial fields (backward compatibility)
    private BigDecimal monthlyRent = BigDecimal.ZERO;
    private BigDecimal paidAmount = BigDecimal.ZERO;
    private BigDecimal pendingAmount = BigDecimal.ZERO;
    private BigDecimal overdueAmount = BigDecimal.ZERO;

    // RENT
    private BigDecimal rentPaidAmount = BigDecimal.ZERO;
    private BigDecimal rentPendingAmount = BigDecimal.ZERO;
    private BigDecimal rentOverdueAmount = BigDecimal.ZERO;

    // SECURITY_DEPOSIT
    private BigDecimal securityDepositPaidAmount = BigDecimal.ZERO;
    private BigDecimal securityDepositPendingAmount = BigDecimal.ZERO;
    private BigDecimal securityDepositOverdueAmount = BigDecimal.ZERO;

    // MAINTENANCE
    private BigDecimal maintenancePaidAmount = BigDecimal.ZERO;
    private BigDecimal maintenancePendingAmount = BigDecimal.ZERO;
    private BigDecimal maintenanceOverdueAmount = BigDecimal.ZERO;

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

    public long getTotalProperties() {
        return totalProperties;
    }

    public void setTotalProperties(long totalProperties) {
        this.totalProperties = totalProperties;
    }

    public long getTotalUnits() {
        return totalUnits;
    }

    public void setTotalUnits(long totalUnits) {
        this.totalUnits = totalUnits;
    }

    public long getOccupiedUnits() {
        return occupiedUnits;
    }

    public void setOccupiedUnits(long occupiedUnits) {
        this.occupiedUnits = occupiedUnits;
    }

    public long getVacantUnits() {
        return vacantUnits;
    }

    public void setVacantUnits(long vacantUnits) {
        this.vacantUnits = vacantUnits;
    }

    public long getMaintenanceUnits() {
        return maintenanceUnits;
    }

    public void setMaintenanceUnits(long maintenanceUnits) {
        this.maintenanceUnits = maintenanceUnits;
    }

    public long getInactiveUnits() {
        return inactiveUnits;
    }

    public void setInactiveUnits(long inactiveUnits) {
        this.inactiveUnits = inactiveUnits;
    }

    public double getOccupancyRate() {
        return occupancyRate;
    }

    public void setOccupancyRate(double occupancyRate) {
        this.occupancyRate = occupancyRate;
    }

    public long getTotalTenants() {
        return totalTenants;
    }

    public void setTotalTenants(long totalTenants) {
        this.totalTenants = totalTenants;
    }

    public long getActiveLeases() {
        return activeLeases;
    }

    public void setActiveLeases(long activeLeases) {
        this.activeLeases = activeLeases;
    }

    public long getExpiredLeases() {
        return expiredLeases;
    }

    public void setExpiredLeases(long expiredLeases) {
        this.expiredLeases = expiredLeases;
    }

    public long getTerminatedLeases() {
        return terminatedLeases;
    }

    public void setTerminatedLeases(long terminatedLeases) {
        this.terminatedLeases = terminatedLeases;
    }

    public long getUpcomingExpirations() {
        return upcomingExpirations;
    }

    public void setUpcomingExpirations(long upcomingExpirations) {
        this.upcomingExpirations = upcomingExpirations;
    }

    public BigDecimal getMonthlyRent() {
        return monthlyRent;
    }

    public void setMonthlyRent(BigDecimal monthlyRent) {
        this.monthlyRent = monthlyRent;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public void setPaidAmount(BigDecimal paidAmount) {
        this.paidAmount = paidAmount;
    }

    public BigDecimal getPendingAmount() {
        return pendingAmount;
    }

    public void setPendingAmount(BigDecimal pendingAmount) {
        this.pendingAmount = pendingAmount;
    }

    public BigDecimal getOverdueAmount() {
        return overdueAmount;
    }

    public void setOverdueAmount(BigDecimal overdueAmount) {
        this.overdueAmount = overdueAmount;
    }

    public BigDecimal getRentPaidAmount() {
        return rentPaidAmount;
    }

    public void setRentPaidAmount(BigDecimal rentPaidAmount) {
        this.rentPaidAmount = rentPaidAmount;
    }

    public BigDecimal getRentPendingAmount() {
        return rentPendingAmount;
    }

    public void setRentPendingAmount(BigDecimal rentPendingAmount) {
        this.rentPendingAmount = rentPendingAmount;
    }

    public BigDecimal getRentOverdueAmount() {
        return rentOverdueAmount;
    }

    public void setRentOverdueAmount(BigDecimal rentOverdueAmount) {
        this.rentOverdueAmount = rentOverdueAmount;
    }

    public BigDecimal getSecurityDepositPaidAmount() {
        return securityDepositPaidAmount;
    }

    public void setSecurityDepositPaidAmount(BigDecimal securityDepositPaidAmount) {
        this.securityDepositPaidAmount = securityDepositPaidAmount;
    }

    public BigDecimal getSecurityDepositPendingAmount() {
        return securityDepositPendingAmount;
    }

    public void setSecurityDepositPendingAmount(BigDecimal securityDepositPendingAmount) {
        this.securityDepositPendingAmount = securityDepositPendingAmount;
    }

    public BigDecimal getSecurityDepositOverdueAmount() {
        return securityDepositOverdueAmount;
    }

    public void setSecurityDepositOverdueAmount(BigDecimal securityDepositOverdueAmount) {
        this.securityDepositOverdueAmount = securityDepositOverdueAmount;
    }

    public BigDecimal getMaintenancePaidAmount() {
        return maintenancePaidAmount;
    }

    public void setMaintenancePaidAmount(BigDecimal maintenancePaidAmount) {
        this.maintenancePaidAmount = maintenancePaidAmount;
    }

    public BigDecimal getMaintenancePendingAmount() {
        return maintenancePendingAmount;
    }

    public void setMaintenancePendingAmount(BigDecimal maintenancePendingAmount) {
        this.maintenancePendingAmount = maintenancePendingAmount;
    }

    public BigDecimal getMaintenanceOverdueAmount() {
        return maintenanceOverdueAmount;
    }

    public void setMaintenanceOverdueAmount(BigDecimal maintenanceOverdueAmount) {
        this.maintenanceOverdueAmount = maintenanceOverdueAmount;
    }
}
