
package com.RentFlow.service.Impl;

import java.time.LocalDateTime;
import java.util.Arrays;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.entity.Subscription;
import com.RentFlow.entity.SubscriptionPlan;
import com.RentFlow.enums.RoleType;
import com.RentFlow.enums.SubscriptionStatus;
import com.RentFlow.enums.UnitOwnershipStatus;
import com.RentFlow.exception.BadRequestException;
import com.RentFlow.exception.SubscriptionLimitExceededException;
import com.RentFlow.repository.PropertyRepository;
import com.RentFlow.repository.SubscriptionPlanRepository;
import com.RentFlow.repository.SubscriptionRepository;
import com.RentFlow.repository.TenantRepository;
import com.RentFlow.repository.UnitOwnershipRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.SubscriptionLimitService;

@Service
@Transactional
public class SubscriptionLimitServiceImpl implements SubscriptionLimitService {

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionPlanRepository subscriptionPlanRepository;
    private final PropertyRepository propertyRepository;
    private final TenantRepository tenantRepository;
    private final UnitOwnershipRepository unitOwnershipRepository;
    private final UserRepository userRepository;

    public SubscriptionLimitServiceImpl(
            SubscriptionRepository subscriptionRepository,
            SubscriptionPlanRepository subscriptionPlanRepository,
            PropertyRepository propertyRepository,
            TenantRepository tenantRepository,
            UnitOwnershipRepository unitOwnershipRepository,
            UserRepository userRepository) {

        this.subscriptionRepository = subscriptionRepository;
        this.subscriptionPlanRepository = subscriptionPlanRepository;
        this.propertyRepository = propertyRepository;
        this.tenantRepository = tenantRepository;
        this.unitOwnershipRepository = unitOwnershipRepository;
        this.userRepository = userRepository;
    }

    @Override
    public void checkPropertyLimit(Long organizationId) {

        SubscriptionPlan plan = getEffectivePlan(organizationId);

        long currentCount =
                propertyRepository.countByOrganizationId(organizationId);

        Integer maxProperties = plan.getMaxProperties();

        validateConfiguredLimit(maxProperties, "Property");

        if (currentCount >= maxProperties) {
            throw new SubscriptionLimitExceededException(
                    "Property limit reached for your subscription plan");
        }
    }

    @Override
    public void checkUnitLimit(Long organizationId) {

        SubscriptionPlan plan = getEffectivePlan(organizationId);

        long currentCount =
                unitOwnershipRepository
                        .countDistinctUnitsByOrganizationIdAndStatus(
                                organizationId,
                                UnitOwnershipStatus.ACTIVE);

        Integer maxUnits = plan.getMaxUnits();

        validateConfiguredLimit(maxUnits, "Unit");

        if (currentCount >= maxUnits) {
            throw new SubscriptionLimitExceededException(
                    "Unit limit reached for your subscription plan");
        }
    }

    @Override
    public void checkTenantLimit(Long organizationId) {

        SubscriptionPlan plan = getEffectivePlan(organizationId);

        long currentCount =
                tenantRepository.countByTenantUserOrganizationId(
                        organizationId);

        Integer maxTenants = plan.getMaxTenants();

        validateConfiguredLimit(maxTenants, "Tenant");

        if (currentCount >= maxTenants) {
            throw new SubscriptionLimitExceededException(
                    "Tenant limit reached for your subscription plan");
        }
    }

    @Override
    public void checkUserLimit(Long organizationId) {

        SubscriptionPlan plan = getEffectivePlan(organizationId);

        // Tenant accounts do not consume staff-user seats.
        long currentCount =
                userRepository.countStaffUsersByOrganizationId(
                        organizationId,
                        Arrays.asList(
                                RoleType.OWNER,
                                RoleType.MANAGER));

        Integer maxUsers = plan.getMaxUsers();

        validateConfiguredLimit(maxUsers, "User");

        if (currentCount >= maxUsers) {
            throw new SubscriptionLimitExceededException(
                    "User limit reached for your subscription plan");
        }
    }

    @Override
    public void checkSubscriptionActive(Long organizationId) {

        // Resolving the effective plan also handles expired subscriptions.
        // Existing organizations can continue using their existing data.
        getEffectivePlan(organizationId);
    }

    /**
     * Returns the plan whose limits currently apply to the organization.
     *
     * A paid subscription that has expired keeps its original plan and
     * payment details. Only its effective resource limits fall back to FREE.
     */
    @Override
    public SubscriptionPlan getEffectivePlan(Long organizationId) {

        Subscription subscription = subscriptionRepository
                .findByOrganizationId(organizationId)
                .orElseThrow(() ->
                        new BadRequestException("No subscription found"));

        LocalDateTime now = LocalDateTime.now();

        boolean subscriptionExpired =
                subscription.getStatus() == SubscriptionStatus.EXPIRED
                || (subscription.getStatus() == SubscriptionStatus.ACTIVE
                    && subscription.getEndDate() != null
                    && !subscription.getEndDate().isAfter(now));

        if (subscriptionExpired) {

            if (subscription.getStatus() != SubscriptionStatus.EXPIRED) {

                subscription.setStatus(SubscriptionStatus.EXPIRED);
                subscription.setAutoRenew(false);
                subscription.setRenewalDate(null);

                subscriptionRepository.save(subscription);
            }

            if (subscription.getPlan() != null
                    && isFreePlan(subscription.getPlan())) {

                return subscription.getPlan();
            }

            return getFreePlan();
        }

        if (subscription.getStatus() != SubscriptionStatus.ACTIVE) {
            throw new BadRequestException(
                    "Your subscription is not active");
        }

        if (subscription.getPlan() == null) {
            throw new BadRequestException(
                    "No subscription plan is configured");
        }

        return subscription.getPlan();
    }
    private SubscriptionPlan getFreePlan() {

        SubscriptionPlan freePlan = subscriptionPlanRepository
                .findByName("FREE")
                .orElseThrow(() ->
                        new BadRequestException(
                                "FREE subscription plan is not configured"));

        if (!Boolean.TRUE.equals(freePlan.getActive())) {
            throw new BadRequestException(
                    "FREE subscription plan is currently unavailable");
        }

        return freePlan;
    }

    private boolean isFreePlan(SubscriptionPlan plan) {

        return plan.getName() != null
                && "FREE".equalsIgnoreCase(plan.getName().trim());
    }

    private void validateConfiguredLimit(
            Integer limit,
            String resourceName) {

        if (limit == null || limit < 1) {
            throw new BadRequestException(
                    resourceName
                            + " limit is not configured for your subscription plan");
        }
    }
}
