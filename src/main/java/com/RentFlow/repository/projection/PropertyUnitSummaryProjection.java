package com.RentFlow.repository.projection;

import java.math.BigDecimal;

public interface PropertyUnitSummaryProjection {

    Long getPropertyId();

    Long getTotalUnits();

    Long getAvailableUnits();

    Long getOccupiedUnits();

    Long getMaintenanceUnits();

    Long getInactiveUnits();

    BigDecimal getMinRent();

    BigDecimal getMaxRent();

    BigDecimal getMinArea();

    BigDecimal getMaxArea();

    Integer getMinBedrooms();

    Integer getMaxBedrooms();
}