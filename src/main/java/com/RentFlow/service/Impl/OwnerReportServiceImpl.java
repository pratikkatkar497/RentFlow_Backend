
package com.RentFlow.service.Impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.response.OwnerReportResponseDTO;
import com.RentFlow.entity.Lease;
import com.RentFlow.entity.Payment;
import com.RentFlow.entity.Property;
import com.RentFlow.entity.Unit;
import com.RentFlow.entity.Tenant;
import com.RentFlow.entity.User;
import com.RentFlow.enums.LeaseStatus;
import com.RentFlow.enums.PaymentStatus;
import com.RentFlow.enums.PaymentType;
import com.RentFlow.enums.UnitStatus;
import com.RentFlow.repository.LeaseRepository;
import com.RentFlow.repository.PaymentRepository;
import com.RentFlow.repository.PropertyRepository;
import com.RentFlow.repository.UnitRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.OwnerReportService;

@Service
@Transactional(readOnly = true)
public class OwnerReportServiceImpl implements OwnerReportService {

    private final UserRepository userRepository;
    private final PropertyRepository propertyRepository;
    private final UnitRepository unitRepository;
    private final LeaseRepository leaseRepository;
    private final PaymentRepository paymentRepository;

    public OwnerReportServiceImpl(
            UserRepository userRepository,
            PropertyRepository propertyRepository,
            UnitRepository unitRepository,
            LeaseRepository leaseRepository,
            PaymentRepository paymentRepository) {

        this.userRepository = userRepository;
        this.propertyRepository = propertyRepository;
        this.unitRepository = unitRepository;
        this.leaseRepository = leaseRepository;
        this.paymentRepository = paymentRepository;
    }

    @Override
    public OwnerReportResponseDTO getOwnerReport(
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

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || "anonymousUser".equals(authentication.getName())) {

            throw new IllegalStateException("User is not authenticated.");
        }

        User owner = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Authenticated owner was not found."));

        OwnerReportResponseDTO report = new OwnerReportResponseDTO();

        report.setStartDate(startDate);
        report.setEndDate(endDate);

        // =========================================
        // PROPERTY REPORT
        // =========================================

        List<Property> properties = propertyRepository.findByOwner(owner);
        List<Unit> units = unitRepository.findByOwner(owner);

        report.setTotalProperties(properties.size());
        report.setTotalUnits(units.size());

        long occupied = 0;
        long vacant = 0;
        long maintenance = 0;
        long inactive = 0;

        for (Unit unit : units) {

            if (unit.getStatus() == UnitStatus.OCCUPIED) {
                occupied++;
            } else if (unit.getStatus() == UnitStatus.AVAILABLE) {
                vacant++;
            } else if (unit.getStatus() == UnitStatus.MAINTENANCE) {
                maintenance++;
            } else if (unit.getStatus() == UnitStatus.INACTIVE) {
                inactive++;
            }
        }

        report.setOccupiedUnits(occupied);
        report.setVacantUnits(vacant);
        report.setMaintenanceUnits(maintenance);
        report.setInactiveUnits(inactive);

        double occupancyRate = units.isEmpty()
                ? 0.0
                : (occupied * 100.0) / units.size();

        report.setOccupancyRate(
                Math.round(occupancyRate * 100.0) / 100.0);

        // =========================================
        // LEASE AND TENANT REPORT
        // =========================================

        List<Lease> leases = leaseRepository.findByUnit_Owner(owner);

        Set<Long> tenantIds = new HashSet<>();

        long activeLeases = 0;
        long expiredLeases = 0;
        long terminatedLeases = 0;
        long upcomingExpirations = 0;

        LocalDate today = LocalDate.now();
        LocalDate expirationLimit = today.plusDays(30);

        BigDecimal monthlyRent = BigDecimal.ZERO;

        for (Lease lease : leases) {

            Tenant tenant = lease.getTenant();

            if (tenant != null && tenant.getId() != null) {
                tenantIds.add(tenant.getId());
            }

            if (lease.getStatus() == LeaseStatus.ACTIVE) {

                activeLeases++;

                if (lease.getMonthlyRent() != null) {
                    monthlyRent = monthlyRent.add(
                            lease.getMonthlyRent());
                }

                LocalDate leaseEndDate = lease.getEndDate();

                if (leaseEndDate != null
                        && !leaseEndDate.isBefore(today)
                        && !leaseEndDate.isAfter(expirationLimit)) {

                    upcomingExpirations++;
                }

            } else if (lease.getStatus() == LeaseStatus.EXPIRED) {
                expiredLeases++;

            } else if (lease.getStatus() == LeaseStatus.TERMINATED) {
                terminatedLeases++;
            }
        }

        report.setTotalTenants(tenantIds.size());
        report.setActiveLeases(activeLeases);
        report.setExpiredLeases(expiredLeases);
        report.setTerminatedLeases(terminatedLeases);
        report.setUpcomingExpirations(upcomingExpirations);
        report.setMonthlyRent(monthlyRent);

        // =========================================
        // PAYMENT REPORT
        // =========================================

        List<Payment> payments =
                paymentRepository.findByLease_Unit_Owner(owner);

        // Existing aggregate totals retained.
        BigDecimal paidAmount = BigDecimal.ZERO;
        BigDecimal pendingAmount = BigDecimal.ZERO;
        BigDecimal overdueAmount = BigDecimal.ZERO;

        // RENT totals.
        BigDecimal rentPaid = BigDecimal.ZERO;
        BigDecimal rentPending = BigDecimal.ZERO;
        BigDecimal rentOverdue = BigDecimal.ZERO;

        // SECURITY_DEPOSIT totals.
        BigDecimal depositPaid = BigDecimal.ZERO;
        BigDecimal depositPending = BigDecimal.ZERO;
        BigDecimal depositOverdue = BigDecimal.ZERO;

        // MAINTENANCE totals.
        BigDecimal maintenancePaid = BigDecimal.ZERO;
        BigDecimal maintenancePending = BigDecimal.ZERO;
        BigDecimal maintenanceOverdue = BigDecimal.ZERO;

        for (Payment payment : payments) {

            PaymentStatus status = payment.getStatus();
            PaymentType type = payment.getPaymentType();
            BigDecimal amount = payment.getAmount();

            if (status == null || amount == null) {
                continue;
            }

            // Keep the original date-filter rules:
            // PAID -> paymentDate
            // PENDING / OVERDUE -> dueDate

            boolean includedInPeriod = false;

            if (status == PaymentStatus.PAID) {

                LocalDate paymentDate = payment.getPaymentDate();

                includedInPeriod =
                        paymentDate != null
                        && !paymentDate.isBefore(startDate)
                        && !paymentDate.isAfter(endDate);

            } else if (status == PaymentStatus.PENDING
                    || status == PaymentStatus.OVERDUE) {

                LocalDate dueDate = payment.getDueDate();

                includedInPeriod =
                        dueDate != null
                        && !dueDate.isBefore(startDate)
                        && !dueDate.isAfter(endDate);
            }

            if (!includedInPeriod) {
                continue;
            }

            // Maintain the original aggregate totals.
            if (status == PaymentStatus.PAID) {
                paidAmount = paidAmount.add(amount);
            } else if (status == PaymentStatus.PENDING) {
                pendingAmount = pendingAmount.add(amount);
            } else if (status == PaymentStatus.OVERDUE) {
                overdueAmount = overdueAmount.add(amount);
            }

            // Separate payment totals by payment type.
            if (type == PaymentType.RENT) {

                if (status == PaymentStatus.PAID) {
                    rentPaid = rentPaid.add(amount);
                } else if (status == PaymentStatus.PENDING) {
                    rentPending = rentPending.add(amount);
                } else if (status == PaymentStatus.OVERDUE) {
                    rentOverdue = rentOverdue.add(amount);
                }

            } else if (type == PaymentType.SECURITY_DEPOSIT) {

                if (status == PaymentStatus.PAID) {
                    depositPaid = depositPaid.add(amount);
                } else if (status == PaymentStatus.PENDING) {
                    depositPending = depositPending.add(amount);
                } else if (status == PaymentStatus.OVERDUE) {
                    depositOverdue = depositOverdue.add(amount);
                }

            } else if (type == PaymentType.MAINTENANCE) {

                if (status == PaymentStatus.PAID) {
                    maintenancePaid = maintenancePaid.add(amount);
                } else if (status == PaymentStatus.PENDING) {
                    maintenancePending = maintenancePending.add(amount);
                } else if (status == PaymentStatus.OVERDUE) {
                    maintenanceOverdue = maintenanceOverdue.add(amount);
                }
            }
        }

        // Existing aggregate fields.
        report.setPaidAmount(paidAmount);
        report.setPendingAmount(pendingAmount);
        report.setOverdueAmount(overdueAmount);

        // Rent.
        report.setRentPaidAmount(rentPaid);
        report.setRentPendingAmount(rentPending);
        report.setRentOverdueAmount(rentOverdue);

        // Security deposit.
        report.setSecurityDepositPaidAmount(depositPaid);
        report.setSecurityDepositPendingAmount(depositPending);
        report.setSecurityDepositOverdueAmount(depositOverdue);

        // Maintenance.
        report.setMaintenancePaidAmount(maintenancePaid);
        report.setMaintenancePendingAmount(maintenancePending);
        report.setMaintenanceOverdueAmount(maintenanceOverdue);

        return report;
    }
}
