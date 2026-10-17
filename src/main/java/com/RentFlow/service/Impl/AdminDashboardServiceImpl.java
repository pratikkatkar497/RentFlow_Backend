package com.RentFlow.service.Impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.response.AdminDashboardResponseDTO;
import com.RentFlow.enums.LeaseStatus;
import com.RentFlow.enums.OrganizationStatus;
import com.RentFlow.enums.PaymentStatus;
import com.RentFlow.enums.RoleType;
import com.RentFlow.enums.SubscriptionStatus;
import com.RentFlow.repository.LeaseRepository;
import com.RentFlow.repository.OrganizationRepository;
import com.RentFlow.repository.PaymentRepository;
import com.RentFlow.repository.PropertyRepository;
import com.RentFlow.repository.SubscriptionRepository;
import com.RentFlow.repository.TenantRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.AdminDashboardService;

@Service
@Transactional(readOnly = true)
public class AdminDashboardServiceImpl
        implements AdminDashboardService {

    private final OrganizationRepository organizationRepository;

    private final UserRepository userRepository;

    private final PropertyRepository propertyRepository;

    private final TenantRepository tenantRepository;

    private final LeaseRepository leaseRepository;

    private final PaymentRepository paymentRepository;

    private final SubscriptionRepository subscriptionRepository;

    public AdminDashboardServiceImpl(
            OrganizationRepository organizationRepository,
            UserRepository userRepository,
            PropertyRepository propertyRepository,
            TenantRepository tenantRepository,
            LeaseRepository leaseRepository,
            PaymentRepository paymentRepository,
            SubscriptionRepository subscriptionRepository) {

        this.organizationRepository =
                organizationRepository;

        this.userRepository =
                userRepository;

        this.propertyRepository =
                propertyRepository;

        this.tenantRepository =
                tenantRepository;

        this.leaseRepository =
                leaseRepository;

        this.paymentRepository =
                paymentRepository;

        this.subscriptionRepository =
                subscriptionRepository;
    }

    @Override
    public AdminDashboardResponseDTO getAdminDashboard() {

        AdminDashboardResponseDTO response =
                new AdminDashboardResponseDTO();

        // =====================================================
        // ORGANIZATIONS
        // =====================================================

        long totalOrganizations =
                organizationRepository.count();

        long activeOrganizations =
                organizationRepository.countByStatus(
                        OrganizationStatus.ACTIVE);

        long suspendedOrganizations =
                organizationRepository.countByStatus(
                        OrganizationStatus.SUSPENDED);

        long closedOrganizations =
                organizationRepository.countByStatus(
                        OrganizationStatus.CLOSED);

        // =====================================================
        // USERS
        // =====================================================

        long totalUsers =
                userRepository.count();

        long totalSuperAdmins =
                userRepository.countByRole_Name(
                        RoleType.SUPER_ADMIN);

        long totalOwners =
                userRepository.countByRole_Name(
                        RoleType.OWNER);

        long totalManagers =
                userRepository.countByRole_Name(
                        RoleType.MANAGER);

        long totalTenants =
                userRepository.countByRole_Name(
                        RoleType.TENANT);

        long activeOwners =
                countActiveUsers(
                        RoleType.OWNER);

        long activeManagers =
                countActiveUsers(
                        RoleType.MANAGER);

        long activeTenants =
                countActiveUsers(
                        RoleType.TENANT);

        // =====================================================
        // PROPERTIES
        // =====================================================

        long totalProperties =
                propertyRepository.count();

        // =====================================================
        // TENANT DOMAIN
        // =====================================================

        /*
         * Tenant records are different from TENANT login users.
         *
         * We keep this count separately because the Tenant entity
         * represents the rental-domain tenant.
         */
        long totalTenantRecords =
                tenantRepository.count();

        // =====================================================
        // LEASES
        // =====================================================

        long totalLeases =
                leaseRepository.count();

        long activeLeases =
                leaseRepository.countByStatus(
                        LeaseStatus.ACTIVE);

        long terminatedLeases =
                leaseRepository.countByStatus(
                        LeaseStatus.TERMINATED);

        long expiredLeases =
                leaseRepository.countByStatus(
                        LeaseStatus.EXPIRED);

        // =====================================================
        // PAYMENTS
        // =====================================================

        long totalPayments =
                paymentRepository.count();

        long paidPayments =
                paymentRepository.countByStatus(
                        PaymentStatus.PAID);

        long pendingPayments =
                paymentRepository.countByStatus(
                        PaymentStatus.PENDING);

        long overduePayments =
                paymentRepository.countByStatus(
                        PaymentStatus.OVERDUE);

        // =====================================================
        // SUBSCRIPTIONS
        // =====================================================

        long totalSubscriptions =
                subscriptionRepository.count();

        long activeSubscriptions =
                subscriptionRepository.countByStatus(
                        SubscriptionStatus.ACTIVE);

        long trialSubscriptions =
                subscriptionRepository.countByStatus(
                        SubscriptionStatus.TRIAL);

        long expiredSubscriptions =
                subscriptionRepository.countByStatus(
                        SubscriptionStatus.EXPIRED);

        long cancelledSubscriptions =
                subscriptionRepository.countByStatus(
                        SubscriptionStatus.CANCELLED);

        // =====================================================
        // BUILD RESPONSE
        // =====================================================

        response.setTotalOrganizations(
                totalOrganizations);

        response.setActiveOrganizations(
                activeOrganizations);

        response.setSuspendedOrganizations(
                suspendedOrganizations);

        response.setClosedOrganizations(
                closedOrganizations);

        response.setTotalUsers(
                totalUsers);

        response.setTotalSuperAdmins(
                totalSuperAdmins);

        response.setTotalOwners(
                totalOwners);

        response.setTotalManagers(
                totalManagers);

        response.setTotalTenants(
                totalTenants);

        response.setActiveOwners(
                activeOwners);

        response.setActiveManagers(
                activeManagers);

        response.setActiveTenants(
                activeTenants);

        response.setTotalProperties(
                totalProperties);

        response.setTotalTenantRecords(
                totalTenantRecords);

        response.setTotalLeases(
                totalLeases);

        response.setActiveLeases(
                activeLeases);

        response.setTerminatedLeases(
                terminatedLeases);

        response.setExpiredLeases(
                expiredLeases);

        response.setTotalPayments(
                totalPayments);

        response.setPaidPayments(
                paidPayments);

        response.setPendingPayments(
                pendingPayments);

        response.setOverduePayments(
                overduePayments);

        response.setTotalSubscriptions(
                totalSubscriptions);

        response.setActiveSubscriptions(
                activeSubscriptions);

        response.setTrialSubscriptions(
                trialSubscriptions);

        response.setExpiredSubscriptions(
                expiredSubscriptions);

        response.setCancelledSubscriptions(
                cancelledSubscriptions);

        return response;
    }

    /*
     * Counts only enabled users for the requested role.
     *
     * This is intentionally kept separate from total role
     * counts so the Super Admin dashboard can distinguish
     * registered users from currently active users.
     */
    private long countActiveUsers(
            RoleType roleType) {

        return userRepository
                .countByRole_NameAndEnabledTrue(
                        roleType);
    }
}