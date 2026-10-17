package com.RentFlow.service.Impl;

import java.time.LocalDateTime;
import java.util.Arrays;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.entity.Subscription;
import com.RentFlow.enums.RoleType;
import com.RentFlow.enums.SubscriptionStatus;
import com.RentFlow.exception.BadRequestException;
import com.RentFlow.exception.SubscriptionLimitExceededException;
import com.RentFlow.repository.PropertyRepository;
import com.RentFlow.repository.SubscriptionRepository;
import com.RentFlow.repository.TenantRepository;
import com.RentFlow.repository.UnitRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.SubscriptionLimitService;

@Service
@Transactional
public class SubscriptionLimitServiceImpl
        implements SubscriptionLimitService {

    private final SubscriptionRepository
            subscriptionRepository;

    private final PropertyRepository
            propertyRepository;

    private final TenantRepository
            tenantRepository;

    private final UnitRepository
            unitRepository;

    private final UserRepository
            userRepository;

    public SubscriptionLimitServiceImpl(
            SubscriptionRepository subscriptionRepository,
            PropertyRepository propertyRepository,
            TenantRepository tenantRepository,
            UnitRepository unitRepository,
            UserRepository userRepository) {

        this.subscriptionRepository =
                subscriptionRepository;

        this.propertyRepository =
                propertyRepository;

        this.tenantRepository =
                tenantRepository;

        this.unitRepository =
                unitRepository;

        this.userRepository =
                userRepository;
    }

    @Override
    public void checkPropertyLimit(
            Long organizationId) {

        Subscription subscription =
                getActiveSubscription(
                        organizationId);

        long currentCount =
                propertyRepository
                        .countByOwnerOrganizationId(
                                organizationId);

        Integer maxProperties =
                subscription
                        .getPlan()
                        .getMaxProperties();

        validateConfiguredLimit(
                maxProperties,
                "Property");

        if (currentCount >= maxProperties) {

            throw new SubscriptionLimitExceededException(
                    "Property limit reached for your subscription plan");
        }
    }

    @Override
    public void checkUnitLimit(
            Long organizationId) {

        Subscription subscription =
                getActiveSubscription(
                        organizationId);

        long currentCount =
                unitRepository
                        .countByPropertyOwnerOrganizationId(
                                organizationId);

        Integer maxUnits =
                subscription
                        .getPlan()
                        .getMaxUnits();

        validateConfiguredLimit(
                maxUnits,
                "Unit");

        if (currentCount >= maxUnits) {

            throw new SubscriptionLimitExceededException(
                    "Unit limit reached for your subscription plan");
        }
    }

    @Override
    public void checkTenantLimit(
            Long organizationId) {

        Subscription subscription =
                getActiveSubscription(
                        organizationId);

        long currentCount =
                tenantRepository
                        .countByPropertyOwnerOrganizationId(
                                organizationId);

        Integer maxTenants =
                subscription
                        .getPlan()
                        .getMaxTenants();

        validateConfiguredLimit(
                maxTenants,
                "Tenant");

        if (currentCount >= maxTenants) {

            throw new SubscriptionLimitExceededException(
                    "Tenant limit reached for your subscription plan");
        }
    }

    @Override
    public void checkUserLimit(
            Long organizationId) {

        Subscription subscription =
                getActiveSubscription(
                        organizationId);

        /*
         * Subscription user limit means
         * organization staff users.
         *
         * TENANT accounts are controlled by
         * maxTenants and therefore do not consume
         * staff-user seats.
         */
        long currentCount =
                userRepository
                        .countStaffUsersByOrganizationId(
                                organizationId,
                                Arrays.asList(
                                        RoleType.OWNER,
                                        RoleType.MANAGER));

        Integer maxUsers =
                subscription
                        .getPlan()
                        .getMaxUsers();

        validateConfiguredLimit(
                maxUsers,
                "User");

        if (currentCount >= maxUsers) {

            throw new SubscriptionLimitExceededException(
                    "User limit reached for your subscription plan");
        }
    }

    @Override
    public void checkSubscriptionActive(
            Long organizationId) {

        Subscription subscription =
                subscriptionRepository
                        .findByOrganizationId(
                                organizationId)
                        .orElseThrow(() ->
                                new BadRequestException(
                                        "No subscription found"));

        if (subscription.getStatus()
                != SubscriptionStatus.ACTIVE) {

            throw new BadRequestException(
                    "Your subscription is not active");
        }

        if (subscription.getEndDate() != null
                && subscription.getEndDate()
                        .isBefore(
                                LocalDateTime.now())) {

            throw new BadRequestException(
                    "Your subscription has expired");
        }
    }

    private Subscription getActiveSubscription(
            Long organizationId) {

        Subscription subscription =
                subscriptionRepository
                        .findByOrganizationIdAndStatus(
                                organizationId,
                                SubscriptionStatus.ACTIVE)
                        .orElseThrow(() ->
                                new BadRequestException(
                                        "No active subscription found"));

        if (subscription.getEndDate() != null
                && subscription.getEndDate()
                        .isBefore(
                                LocalDateTime.now())) {

            throw new BadRequestException(
                    "Your subscription has expired");
        }

        return subscription;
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