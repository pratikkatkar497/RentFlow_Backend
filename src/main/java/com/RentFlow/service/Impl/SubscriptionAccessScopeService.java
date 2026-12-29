
package com.RentFlow.service.Impl;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.entity.Lease;
import com.RentFlow.entity.Subscription;
import com.RentFlow.entity.SubscriptionPlan;
import com.RentFlow.entity.Tenant;
import com.RentFlow.entity.Unit;
import com.RentFlow.entity.UnitOwnership;
import com.RentFlow.enums.SubscriptionStatus;
import com.RentFlow.enums.TenantStatus;
import com.RentFlow.enums.UnitOwnershipStatus;
import com.RentFlow.repository.LeaseRepository;
import com.RentFlow.repository.SubscriptionRepository;
import com.RentFlow.repository.TenantRepository;
import com.RentFlow.repository.UnitOwnershipRepository;
import com.RentFlow.service.SubscriptionAccessScope;
import com.RentFlow.service.SubscriptionLimitService;

@Service
@Transactional
public class SubscriptionAccessScopeService {

    private final SubscriptionRepository subscriptionRepository;
    private final UnitOwnershipRepository unitOwnershipRepository;
    private final TenantRepository tenantRepository;
    private final LeaseRepository leaseRepository;
    private final SubscriptionLimitService subscriptionLimitService;

    public SubscriptionAccessScopeService(
            SubscriptionRepository subscriptionRepository,
            UnitOwnershipRepository unitOwnershipRepository,
            TenantRepository tenantRepository,
            LeaseRepository leaseRepository,
            SubscriptionLimitService subscriptionLimitService) {

        this.subscriptionRepository = subscriptionRepository;
        this.unitOwnershipRepository = unitOwnershipRepository;
        this.tenantRepository = tenantRepository;
        this.leaseRepository = leaseRepository;
        this.subscriptionLimitService = subscriptionLimitService;
    }

    /**
     * Resolves the resources accessible to an organization.
     *
     * An expired paid subscription receives restricted FREE-plan
     * fallback access.
     *
     * The original subscription and its plan are never replaced.
     */
    public SubscriptionAccessScope getAccessScope(Long organizationId) {

        if (organizationId == null) {
            throw new IllegalArgumentException(
                    "Organization ID is required");
        }

        Subscription subscription = subscriptionRepository
                .findByOrganizationId(organizationId)
                .orElseThrow(() -> new IllegalStateException(
                        "No subscription found for organization"));

        /*
         * Capture the original subscription information before resolving
         * the effective plan.
         *
         * getEffectivePlan() may update the subscription status to EXPIRED
         * and returns the configured FREE plan for expired paid accounts.
         */
        SubscriptionPlan originalPlan = subscription.getPlan();

        boolean expiredByStatus =
                subscription.getStatus() == SubscriptionStatus.EXPIRED;

        boolean expiredByDate =
                subscription.getStatus() == SubscriptionStatus.ACTIVE
                && subscription.getEndDate() != null
                && !subscription.getEndDate().isAfter(LocalDateTime.now());

        boolean expiredPaidSubscription =
                (expiredByStatus || expiredByDate)
                && originalPlan != null
                && !isFreePlan(originalPlan.getName());

        /*
         * Resolve effective plan so expiry status and subscription
         * limit handling continue to work as before.
         */
        subscriptionLimitService.getEffectivePlan(organizationId);

        /*
         * Active subscriptions and normal FREE subscriptions
         * retain their existing access behavior.
         */
        if (!expiredPaidSubscription) {
            return unrestrictedScope();
        }

        return buildRestrictedScope(subscription);
    }

    /**
     * Builds the restricted resource hierarchy:
     *
     * Organization
     *    -> Active UnitOwnership
     *       -> Property
     *       -> Unit
     *          -> Active Tenant
     *             -> Historical and active Leases
     */
    private SubscriptionAccessScope buildRestrictedScope(
            Subscription subscription) {

        Long organizationId =
                subscription.getOrganization().getId();

        List<UnitOwnership> ownerships =
                unitOwnershipRepository.findByOrganizationAndStatus(
                        subscription.getOrganization(),
                        UnitOwnershipStatus.ACTIVE);

        if (ownerships == null || ownerships.isEmpty()) {
            return emptyRestrictedScope();
        }

        /*
         * Deterministic selection:
         * Prefer the earliest granted ownership.
         * Use ownership ID as a tie-breaker.
         */
        Optional<UnitOwnership> selectedOwnership = ownerships.stream()
                .filter(ownership ->
                        ownership.getUnit() != null
                        && ownership.getUnit().getProperty() != null
                        && ownership.getOrganization() != null
                        && organizationId.equals(
                                ownership.getOrganization().getId()))
                .min(
                        Comparator.comparing(
                                UnitOwnership::getGrantedAt,
                                Comparator.nullsLast(
                                        Comparator.naturalOrder()))
                        .thenComparing(
                                UnitOwnership::getId,
                                Comparator.nullsLast(
                                        Comparator.naturalOrder()))
                );

        if (!selectedOwnership.isPresent()) {
            return emptyRestrictedScope();
        }

        Unit selectedUnit = selectedOwnership.get().getUnit();

        Long unitId = selectedUnit.getId();
        Long propertyId = selectedUnit.getProperty().getId();

        /*
         * Only an ACTIVE tenant assigned to the selected unit
         * can be included in the restricted subscription scope.
         */
        Optional<Tenant> selectedTenantOptional =
                tenantRepository.findByUnitAndStatus(
                        selectedUnit,
                        TenantStatus.ACTIVE);

        if (!selectedTenantOptional.isPresent()) {
            return new SubscriptionAccessScope(
                    true,
                    propertyId,
                    unitId,
                    null,
                    Collections.emptySet());
        }

        Tenant selectedTenant = selectedTenantOptional.get();

        /*
         * Validate the tenant's unit and property relationships.
         * The legacy property field must not contradict the unit.
         */
        if (selectedTenant.getUnit() == null
                || !unitId.equals(selectedTenant.getUnit().getId())
                || selectedTenant.getProperty() == null
                || !propertyId.equals(
                        selectedTenant.getProperty().getId())) {

            return new SubscriptionAccessScope(
                    true,
                    propertyId,
                    unitId,
                    null,
                    Collections.emptySet());
        }

        Long tenantId = selectedTenant.getId();

        /*
         * Retrieve all leases for the selected unit.
         * Retain only leases that match all three relationships.
         *
         * Historical leases are intentionally included so
         * existing lease history is preserved.
         */
        List<Lease> leases =
                leaseRepository.findByUnit(selectedUnit);

        Set<Long> allowedLeaseIds = new HashSet<>();

        if (leases != null) {
            for (Lease lease : leases) {

                if (lease == null
                        || lease.getId() == null
                        || lease.getUnit() == null
                        || lease.getTenant() == null
                        || lease.getProperty() == null) {
                    continue;
                }

                boolean matchingUnit =
                        unitId.equals(lease.getUnit().getId());

                boolean matchingTenant =
                        tenantId.equals(lease.getTenant().getId());

                boolean matchingProperty =
                        propertyId.equals(lease.getProperty().getId());

                if (matchingUnit
                        && matchingTenant
                        && matchingProperty) {

                    allowedLeaseIds.add(lease.getId());
                }
            }
        }

        return new SubscriptionAccessScope(
                true,
                propertyId,
                unitId,
                tenantId,
                allowedLeaseIds);
    }

    /**
     * Returns an unrestricted scope.
     *
     * Existing authorization and subscription limit checks
     * continue to apply.
     */
    private SubscriptionAccessScope unrestrictedScope() {

        return new SubscriptionAccessScope(
                false,
                null,
                null,
                null,
                Collections.emptySet());
    }

    /**
     * Returns a restricted scope with no accessible resources.
     */
    private SubscriptionAccessScope emptyRestrictedScope() {

        return new SubscriptionAccessScope(
                true,
                null,
                null,
                null,
                Collections.emptySet());
    }

    private boolean isFreePlan(String planName) {

        return planName != null
                && "FREE".equalsIgnoreCase(planName.trim());
    }
}
