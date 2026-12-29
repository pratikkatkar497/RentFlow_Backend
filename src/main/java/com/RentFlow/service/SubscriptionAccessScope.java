
package com.RentFlow.service;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class SubscriptionAccessScope {

    private final boolean restricted;
    private final Long propertyId;
    private final Long unitId;
    private final Long tenantId;

    private final Set<Long> allowedLeaseIds;
    private final Set<Long> allowedPropertyIds;
    private final Set<Long> allowedUnitIds;
    private final Set<Long> allowedTenantIds;

    public SubscriptionAccessScope(
            boolean restricted,
            Long propertyId,
            Long unitId,
            Long tenantId,
            Set<Long> allowedLeaseIds) {

        this.restricted = restricted;
        this.propertyId = propertyId;
        this.unitId = unitId;
        this.tenantId = tenantId;

        this.allowedLeaseIds = allowedLeaseIds == null
                ? Collections.emptySet()
                : Collections.unmodifiableSet(
                        new HashSet<>(allowedLeaseIds));

        this.allowedPropertyIds = propertyId == null
                ? Collections.emptySet()
                : Collections.singleton(propertyId);

        this.allowedUnitIds = unitId == null
                ? Collections.emptySet()
                : Collections.singleton(unitId);

        this.allowedTenantIds = tenantId == null
                ? Collections.emptySet()
                : Collections.singleton(tenantId);
    }

    public boolean isRestricted() {
        return restricted;
    }

    public Long getPropertyId() {
        return propertyId;
    }

    public Long getUnitId() {
        return unitId;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public Set<Long> getAllowedLeaseIds() {
        return allowedLeaseIds;
    }

    public Set<Long> getAllowedPropertyIds() {
        return allowedPropertyIds;
    }

    public Set<Long> getAllowedUnitIds() {
        return allowedUnitIds;
    }

    public Set<Long> getAllowedTenantIds() {
        return allowedTenantIds;
    }

    public boolean allowsProperty(Long id) {
        return !restricted || allowedPropertyIds.contains(id);
    }

    public boolean allowsUnit(Long id) {
        return !restricted || allowedUnitIds.contains(id);
    }

    public boolean allowsTenant(Long id) {
        return !restricted || allowedTenantIds.contains(id);
    }

    public boolean allowsLease(Long id) {
        return !restricted || allowedLeaseIds.contains(id);
    }

    public boolean hasAccessibleResources() {
        return !allowedPropertyIds.isEmpty()
                && !allowedUnitIds.isEmpty()
                && !allowedTenantIds.isEmpty();
    }
}
