package com.RentFlow.service;

import com.RentFlow.entity.SubscriptionPlan;

public interface SubscriptionLimitService {

    void checkSubscriptionActive(
            Long organizationId);

    void checkPropertyLimit(
            Long organizationId);

    void checkUnitLimit(
            Long organizationId);

    void checkTenantLimit(
            Long organizationId);

    void checkUserLimit(
            Long organizationId);

    /**
     * Returns the plan currently effective for this organization.
     *
     * If a paid subscription has expired, this returns the configured
     * FREE plan without replacing the original subscription plan.
     */
    SubscriptionPlan getEffectivePlan(
            Long organizationId);
}