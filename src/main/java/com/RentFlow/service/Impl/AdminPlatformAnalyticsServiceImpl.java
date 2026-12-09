
package com.RentFlow.service.Impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.response.PlatformOverviewAnalyticsDTO;
import com.RentFlow.dto.response.PlatformOverviewAnalyticsDTO.MonthlyOrganizationGrowthDTO;
import com.RentFlow.dto.response.PlatformOverviewAnalyticsDTO.MonthlyRevenueDTO;
import com.RentFlow.repository.PlatformAnalyticsRepository;
import com.RentFlow.service.AdminPlatformAnalyticsService;

@Service
@Transactional(readOnly = true)
public class AdminPlatformAnalyticsServiceImpl
        implements AdminPlatformAnalyticsService {

    private static final int DEFAULT_MONTHS = 12;
    private static final int MAX_MONTHS = 120;

    private static final DateTimeFormatter LABEL_FORMATTER =
            DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);

    private final PlatformAnalyticsRepository platformAnalyticsRepository;

    public AdminPlatformAnalyticsServiceImpl(
            PlatformAnalyticsRepository platformAnalyticsRepository) {
        this.platformAnalyticsRepository = platformAnalyticsRepository;
    }

    private static class DateRange {

        private final LocalDate startDate;
        private final LocalDate endDate;
        private final String filterType;
        private final String filterLabel;

        private DateRange(
                LocalDate startDate,
                LocalDate endDate,
                String filterType,
                String filterLabel) {
            this.startDate = startDate;
            this.endDate = endDate;
            this.filterType = filterType;
            this.filterLabel = filterLabel;
        }
    }

    @Override
    public PlatformOverviewAnalyticsDTO getPlatformOverviewAnalytics() {
        return getPlatformOverviewAnalytics(DEFAULT_MONTHS, null, null, null);
    }

    @Override
    public PlatformOverviewAnalyticsDTO getPlatformOverviewAnalytics(
            Integer months,
            Integer year,
            LocalDate startDate,
            LocalDate endDate) {

        DateRange range = resolveDateRange(
                months, year, startDate, endDate);

        LocalDateTime rangeStart = range.startDate.atStartOfDay();

        // Exclusive upper boundary includes the complete end date.
        LocalDateTime rangeEndExclusive =
                range.endDate.plusDays(1).atStartOfDay();

        LocalDateTime now = LocalDateTime.now();
        YearMonth currentMonth = YearMonth.from(now);

        LocalDateTime currentMonthStart =
                currentMonth.atDay(1).atStartOfDay();

        LocalDateTime nextMonthStart =
                currentMonth.plusMonths(1).atDay(1).atStartOfDay();

        PlatformOverviewAnalyticsDTO response =
                new PlatformOverviewAnalyticsDTO();

        // -----------------------------------------------------
        // FILTER INFORMATION
        // -----------------------------------------------------

        response.setFilterType(range.filterType);
        response.setFilterLabel(range.filterLabel);
        response.setPeriodStartDate(range.startDate.toString());
        response.setPeriodEndDate(range.endDate.toString());

        // -----------------------------------------------------
        // LIFETIME REVENUE
        // -----------------------------------------------------

        BigDecimal totalRevenue =
                platformAnalyticsRepository
                        .findTotalPaidSubscriptionRevenue();

        response.setTotalSubscriptionRevenue(
                totalRevenue != null ? totalRevenue : BigDecimal.ZERO);

        // -----------------------------------------------------
        // CURRENT MONTH REVENUE - RETAINED
        // -----------------------------------------------------

        BigDecimal currentMonthRevenue =
                platformAnalyticsRepository
                        .findPaidSubscriptionRevenueBetween(
                                currentMonthStart,
                                nextMonthStart);

        response.setCurrentMonthSubscriptionRevenue(
                currentMonthRevenue != null
                        ? currentMonthRevenue
                        : BigDecimal.ZERO);

        // -----------------------------------------------------
        // SELECTED PERIOD REVENUE
        // -----------------------------------------------------

        BigDecimal selectedRevenue =
                platformAnalyticsRepository
                        .findPaidSubscriptionRevenueBetween(
                                rangeStart,
                                rangeEndExclusive);

        response.setSelectedPeriodSubscriptionRevenue(
                selectedRevenue != null
                        ? selectedRevenue
                        : BigDecimal.ZERO);

        // -----------------------------------------------------
        // MANAGED UNITS
        // -----------------------------------------------------

        response.setTotalManagedUnits(
                platformAnalyticsRepository
                        .countDistinctActivelyManagedUnits());

        // -----------------------------------------------------
        // CURRENT MONTH ORGANIZATIONS - RETAINED
        // -----------------------------------------------------

        response.setCurrentMonthNewOrganizations(
                platformAnalyticsRepository
                        .countOrganizationsCreatedBetween(
                                currentMonthStart,
                                nextMonthStart));

        // -----------------------------------------------------
        // SELECTED PERIOD ORGANIZATION GROWTH
        // -----------------------------------------------------

        response.setSelectedPeriodNewOrganizations(
                platformAnalyticsRepository
                        .countOrganizationsCreatedBetween(
                                rangeStart,
                                rangeEndExclusive));

        // -----------------------------------------------------
        // MONTHLY REVENUE QUERY
        // -----------------------------------------------------

        List<Object[]> revenueRows =
                platformAnalyticsRepository
                        .findMonthlyPaidSubscriptionRevenue(
                                rangeStart,
                                rangeEndExclusive);

        Map<String, BigDecimal> revenueByMonth = new HashMap<>();
        Map<String, Long> transactionsByMonth = new HashMap<>();

        for (Object[] row : revenueRows) {
            String period = String.valueOf(row[0]);

            revenueByMonth.put(period, toBigDecimal(row[1]));

            transactionsByMonth.put(
                    period,
                    ((Number) row[2]).longValue());
        }

        // -----------------------------------------------------
        // MONTHLY ORGANIZATION GROWTH QUERY
        // -----------------------------------------------------

        List<Object[]> organizationRows =
                platformAnalyticsRepository
                        .findMonthlyOrganizationGrowth(
                                rangeStart,
                                rangeEndExclusive);

        Map<String, Long> organizationsByMonth = new HashMap<>();

        for (Object[] row : organizationRows) {
            String period = String.valueOf(row[0]);

            organizationsByMonth.put(
                    period,
                    ((Number) row[1]).longValue());
        }

        // -----------------------------------------------------
        // BUILD MONTHLY CHART DATA
        // -----------------------------------------------------

        List<MonthlyRevenueDTO> monthlyRevenue = new ArrayList<>();

        List<MonthlyOrganizationGrowthDTO> monthlyOrganizationGrowth =
                new ArrayList<>();

        YearMonth firstMonth = YearMonth.from(range.startDate);
        YearMonth lastMonth = YearMonth.from(range.endDate);

        for (YearMonth month = firstMonth;
                !month.isAfter(lastMonth);
                month = month.plusMonths(1)) {

            String period = month.toString();
            String label = month.format(LABEL_FORMATTER);

            BigDecimal amount = revenueByMonth.getOrDefault(
                    period, BigDecimal.ZERO);

            long transactions = transactionsByMonth.getOrDefault(
                    period, 0L);

            long newOrganizations = organizationsByMonth.getOrDefault(
                    period, 0L);

            monthlyRevenue.add(
                    new MonthlyRevenueDTO(
                            period,
                            label,
                            amount,
                            transactions));

            monthlyOrganizationGrowth.add(
                    new MonthlyOrganizationGrowthDTO(
                            period,
                            label,
                            newOrganizations));
        }

        response.setMonthlyRevenue(monthlyRevenue);
        response.setMonthlyOrganizationGrowth(
                monthlyOrganizationGrowth);

        return response;
    }

    private DateRange resolveDateRange(
            Integer months,
            Integer year,
            LocalDate startDate,
            LocalDate endDate) {

        int selectedFilters = 0;

        if (months != null) {
            selectedFilters++;
        }

        if (year != null) {
            selectedFilters++;
        }

        if (startDate != null || endDate != null) {
            selectedFilters++;
        }

        if (selectedFilters > 1) {
            throw new IllegalArgumentException(
                    "Choose only one filter: months, year or custom dates.");
        }

        if (startDate != null || endDate != null) {

            if (startDate == null || endDate == null) {
                throw new IllegalArgumentException(
                        "Both startDate and endDate are required.");
            }

            if (endDate.isBefore(startDate)) {
                throw new IllegalArgumentException(
                        "End date cannot be before start date.");
            }

            if (startDate.isAfter(LocalDate.now())) {
                throw new IllegalArgumentException(
                        "Start date cannot be in the future.");
            }

            if (endDate.isAfter(LocalDate.now())) {
                throw new IllegalArgumentException(
                        "End date cannot be in the future.");
            }

            return new DateRange(
                    startDate,
                    endDate,
                    "CUSTOM",
                    startDate + " to " + endDate);
        }

        if (year != null) {

            int currentYear = LocalDate.now().getYear();

            if (year < 2000 || year > currentYear) {
                throw new IllegalArgumentException(
                        "Year must be between 2000 and " + currentYear + ".");
            }

            return new DateRange(
                    LocalDate.of(year, 1, 1),
                    LocalDate.of(year, 12, 31),
                    "YEAR",
                    String.valueOf(year));
        }

        int selectedMonths = months != null
                ? months
                : DEFAULT_MONTHS;

        if (selectedMonths < 1 || selectedMonths > MAX_MONTHS) {
            throw new IllegalArgumentException(
                    "Months must be between 1 and " + MAX_MONTHS + ".");
        }

        YearMonth currentMonth = YearMonth.now();

        LocalDate firstDay = currentMonth
                .minusMonths(selectedMonths - 1)
                .atDay(1);

        LocalDate lastDay = currentMonth.atEndOfMonth();

        return new DateRange(
                firstDay,
                lastDay,
                "MONTHS",
                "Last " + selectedMonths + " months");
    }

    private BigDecimal toBigDecimal(Object value) {

        if (value == null) {
            return BigDecimal.ZERO;
        }

        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }

        return new BigDecimal(value.toString());
    }
}
