
package com.RentFlow.dto.response;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class PlatformOverviewAnalyticsDTO {

    // Lifetime revenue - independent of selected filter
    private BigDecimal totalSubscriptionRevenue = BigDecimal.ZERO;

    // Existing current-month metric - retained for compatibility
    private BigDecimal currentMonthSubscriptionRevenue = BigDecimal.ZERO;

    // Revenue for the selected filter
    private BigDecimal selectedPeriodSubscriptionRevenue = BigDecimal.ZERO;

    private long totalManagedUnits;

    // Existing current-month metric - retained for compatibility
    private long currentMonthNewOrganizations;

    // New organizations for the selected filter
    private long selectedPeriodNewOrganizations;

    private String filterType;
    private String filterLabel;
    private String periodStartDate;
    private String periodEndDate;

    private List<MonthlyRevenueDTO> monthlyRevenue = new ArrayList<>();

    private List<MonthlyOrganizationGrowthDTO> monthlyOrganizationGrowth =
            new ArrayList<>();

    public PlatformOverviewAnalyticsDTO() {
    }

    public BigDecimal getTotalSubscriptionRevenue() {
        return totalSubscriptionRevenue;
    }

    public void setTotalSubscriptionRevenue(BigDecimal totalSubscriptionRevenue) {
        this.totalSubscriptionRevenue = totalSubscriptionRevenue;
    }

    public BigDecimal getCurrentMonthSubscriptionRevenue() {
        return currentMonthSubscriptionRevenue;
    }

    public void setCurrentMonthSubscriptionRevenue(
            BigDecimal currentMonthSubscriptionRevenue) {
        this.currentMonthSubscriptionRevenue = currentMonthSubscriptionRevenue;
    }

    public BigDecimal getSelectedPeriodSubscriptionRevenue() {
        return selectedPeriodSubscriptionRevenue;
    }

    public void setSelectedPeriodSubscriptionRevenue(
            BigDecimal selectedPeriodSubscriptionRevenue) {
        this.selectedPeriodSubscriptionRevenue = selectedPeriodSubscriptionRevenue;
    }

    public long getTotalManagedUnits() {
        return totalManagedUnits;
    }

    public void setTotalManagedUnits(long totalManagedUnits) {
        this.totalManagedUnits = totalManagedUnits;
    }

    public long getCurrentMonthNewOrganizations() {
        return currentMonthNewOrganizations;
    }

    public void setCurrentMonthNewOrganizations(
            long currentMonthNewOrganizations) {
        this.currentMonthNewOrganizations = currentMonthNewOrganizations;
    }

    public long getSelectedPeriodNewOrganizations() {
        return selectedPeriodNewOrganizations;
    }

    public void setSelectedPeriodNewOrganizations(
            long selectedPeriodNewOrganizations) {
        this.selectedPeriodNewOrganizations = selectedPeriodNewOrganizations;
    }

    public String getFilterType() {
        return filterType;
    }

    public void setFilterType(String filterType) {
        this.filterType = filterType;
    }

    public String getFilterLabel() {
        return filterLabel;
    }

    public void setFilterLabel(String filterLabel) {
        this.filterLabel = filterLabel;
    }

    public String getPeriodStartDate() {
        return periodStartDate;
    }

    public void setPeriodStartDate(String periodStartDate) {
        this.periodStartDate = periodStartDate;
    }

    public String getPeriodEndDate() {
        return periodEndDate;
    }

    public void setPeriodEndDate(String periodEndDate) {
        this.periodEndDate = periodEndDate;
    }

    public List<MonthlyRevenueDTO> getMonthlyRevenue() {
        return monthlyRevenue;
    }

    public void setMonthlyRevenue(List<MonthlyRevenueDTO> monthlyRevenue) {
        this.monthlyRevenue = monthlyRevenue;
    }

    public List<MonthlyOrganizationGrowthDTO> getMonthlyOrganizationGrowth() {
        return monthlyOrganizationGrowth;
    }

    public void setMonthlyOrganizationGrowth(
            List<MonthlyOrganizationGrowthDTO> monthlyOrganizationGrowth) {
        this.monthlyOrganizationGrowth = monthlyOrganizationGrowth;
    }

    public static class MonthlyRevenueDTO {

        private String period;
        private String label;
        private BigDecimal amount;
        private long transactions;

        public MonthlyRevenueDTO() {
        }

        public MonthlyRevenueDTO(
                String period,
                String label,
                BigDecimal amount,
                long transactions) {
            this.period = period;
            this.label = label;
            this.amount = amount;
            this.transactions = transactions;
        }

        public String getPeriod() {
            return period;
        }

        public void setPeriod(String period) {
            this.period = period;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public void setAmount(BigDecimal amount) {
            this.amount = amount;
        }

        public long getTransactions() {
            return transactions;
        }

        public void setTransactions(long transactions) {
            this.transactions = transactions;
        }
    }

    public static class MonthlyOrganizationGrowthDTO {

        private String period;
        private String label;
        private long newOrganizations;

        public MonthlyOrganizationGrowthDTO() {
        }

        public MonthlyOrganizationGrowthDTO(
                String period,
                String label,
                long newOrganizations) {
            this.period = period;
            this.label = label;
            this.newOrganizations = newOrganizations;
        }

        public String getPeriod() {
            return period;
        }

        public void setPeriod(String period) {
            this.period = period;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public long getNewOrganizations() {
            return newOrganizations;
        }

        public void setNewOrganizations(long newOrganizations) {
            this.newOrganizations = newOrganizations;
        }
    }
}
