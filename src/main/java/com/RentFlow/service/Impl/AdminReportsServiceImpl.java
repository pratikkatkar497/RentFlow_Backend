
package com.RentFlow.service.Impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.response.AdminReportsResponseDTO;
import com.RentFlow.dto.response.AdminReportsResponseDTO.MonthlyCount;
import com.RentFlow.entity.Organization;
import com.RentFlow.entity.Subscription;
import com.RentFlow.entity.User;
import com.RentFlow.enums.OrganizationStatus;
import com.RentFlow.enums.PropertyAccessRequestStatus;
import com.RentFlow.enums.RoleType;
import com.RentFlow.enums.SubscriptionStatus;
import com.RentFlow.repository.OrganizationRepository;
import com.RentFlow.repository.PropertyAccessRequestRepository;
import com.RentFlow.repository.SubscriptionRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.AdminReportsService;

@Service
@Transactional(readOnly = true)
public class AdminReportsServiceImpl implements AdminReportsService {

    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PropertyAccessRequestRepository propertyAccessRequestRepository;

    private static final DateTimeFormatter MONTH_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM");

    public AdminReportsServiceImpl(
            OrganizationRepository organizationRepository,
            UserRepository userRepository,
            SubscriptionRepository subscriptionRepository,
            PropertyAccessRequestRepository propertyAccessRequestRepository) {

        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.propertyAccessRequestRepository =
                propertyAccessRequestRepository;
    }

    @Override
    public AdminReportsResponseDTO getReports(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date are required.");
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date.");
        }

        LocalDateTime start = startDate.atStartOfDay();

        LocalDateTime end = endDate
                .plusDays(1)
                .atStartOfDay()
                .minusNanos(1);

        /*
         * PLATFORM-WIDE DATA
         *
         * Summary cards and status charts show all existing
         * organizations, owners and subscriptions.
         *
         * They are not restricted by the selected date range.
         */
        List<Organization> allOrganizations =
                organizationRepository.findAllByOrderByIdDesc();

        List<User> allOwners =
                userRepository.findByRole_NameOrderByIdDesc(
                        RoleType.OWNER);

        List<Subscription> allSubscriptions =
                subscriptionRepository.findAllByOrderByIdDesc();

        /*
         * PERIOD-BASED REGISTRATION DATA
         *
         * Only registration trend charts use the selected dates.
         */
        List<Organization> periodOrganizations =
                organizationRepository.findByCreatedAtBetween(
                        start, end);

        List<User> periodOwners =
                userRepository.findByRole_NameAndCreatedAtBetween(
                        RoleType.OWNER,
                        start,
                        end);

        AdminReportsResponseDTO response =
                new AdminReportsResponseDTO();

        response.setStartDate(startDate);
        response.setEndDate(endDate);

        populateOrganizationReport(
                response, allOrganizations);

        populateOwnerReport(
                response, allOwners);

        populateSubscriptionReport(
                response, allSubscriptions);

        populatePropertyAccessRequestReport(response);

        response.setMonthlyOrganizationRegistrations(
                buildMonthlyCounts(
                        periodOrganizations.stream()
                                .map(Organization::getCreatedAt)
                                .filter(date -> date != null)
                                .map(YearMonth::from)
                                .collect(Collectors.toList()),
                        startDate,
                        endDate));

        response.setMonthlyOwnerRegistrations(
                buildMonthlyCounts(
                        periodOwners.stream()
                                .map(User::getCreatedAt)
                                .filter(date -> date != null)
                                .map(YearMonth::from)
                                .collect(Collectors.toList()),
                        startDate,
                        endDate));

        return response;
    }

    private void populateOrganizationReport(
            AdminReportsResponseDTO response,
            List<Organization> organizations) {

        response.setTotalOrganizations(organizations.size());

        response.setActiveOrganizations(
                countOrganizationsByStatus(
                        organizations,
                        OrganizationStatus.ACTIVE));

        response.setSuspendedOrganizations(
                countOrganizationsByStatus(
                        organizations,
                        OrganizationStatus.SUSPENDED));

        response.setClosedOrganizations(
                countOrganizationsByStatus(
                        organizations,
                        OrganizationStatus.CLOSED));
    }

    private long countOrganizationsByStatus(
            List<Organization> organizations,
            OrganizationStatus status) {

        return organizations.stream()
                .filter(org -> org.getStatus() == status)
                .count();
    }

    private void populateOwnerReport(
            AdminReportsResponseDTO response,
            List<User> owners) {

        response.setTotalOwners(owners.size());

        response.setEnabledOwners(
                owners.stream()
                        .filter(owner ->
                                Boolean.TRUE.equals(owner.getEnabled()))
                        .count());

        response.setDisabledOwners(
                owners.stream()
                        .filter(owner ->
                                !Boolean.TRUE.equals(owner.getEnabled()))
                        .count());
    }

    private void populateSubscriptionReport(
            AdminReportsResponseDTO response,
            List<Subscription> subscriptions) {

        response.setTotalSubscriptions(subscriptions.size());

        Map<String, Long> statusCounts =
                new LinkedHashMap<>();

        for (SubscriptionStatus status :
                SubscriptionStatus.values()) {

            long count = subscriptions.stream()
                    .filter(subscription ->
                            subscription.getStatus() == status)
                    .count();

            statusCounts.put(status.name(), count);
        }

        Map<String, Long> planCounts =
                subscriptions.stream()
                        .filter(subscription ->
                                subscription.getPlan() != null)
                        .collect(Collectors.groupingBy(
                                subscription ->
                                        subscription.getPlan().getName(),
                                TreeMap::new,
                                Collectors.counting()));

        response.setSubscriptionsByStatus(statusCounts);
        response.setSubscriptionsByPlan(planCounts);
    }

    private void populatePropertyAccessRequestReport(
            AdminReportsResponseDTO response) {

        long pending =
                propertyAccessRequestRepository.countByStatus(
                        PropertyAccessRequestStatus.PENDING);

        long approved =
                propertyAccessRequestRepository.countByStatus(
                        PropertyAccessRequestStatus.APPROVED);

        long rejected =
                propertyAccessRequestRepository.countByStatus(
                        PropertyAccessRequestStatus.REJECTED);

        long cancelled =
                propertyAccessRequestRepository.countByStatus(
                        PropertyAccessRequestStatus.CANCELLED);

        response.setPendingPropertyAccessRequests(pending);
        response.setApprovedPropertyAccessRequests(approved);
        response.setRejectedPropertyAccessRequests(rejected);
        response.setCancelledPropertyAccessRequests(cancelled);

        response.setTotalPropertyAccessRequests(
                pending + approved + rejected + cancelled);
    }

    private List<MonthlyCount> buildMonthlyCounts(
            List<YearMonth> registeredMonths,
            LocalDate startDate,
            LocalDate endDate) {

        Map<YearMonth, Long> counts =
                new LinkedHashMap<>();

        YearMonth current = YearMonth.from(startDate);
        YearMonth last = YearMonth.from(endDate);

        while (!current.isAfter(last)) {
            counts.put(current, 0L);
            current = current.plusMonths(1);
        }

        for (YearMonth month : registeredMonths) {
            if (counts.containsKey(month)) {
                counts.put(
                        month,
                        counts.get(month) + 1);
            }
        }

        List<MonthlyCount> result =
                new ArrayList<>();

        counts.forEach((month, count) ->
                result.add(new MonthlyCount(
                        month.format(MONTH_FORMAT),
                        count)));

        return result;
    }
}
