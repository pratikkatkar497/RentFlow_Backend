
package com.RentFlow.service;

import java.time.LocalDate;

import com.RentFlow.dto.response.PlatformOverviewAnalyticsDTO;

public interface AdminPlatformAnalyticsService {

    PlatformOverviewAnalyticsDTO getPlatformOverviewAnalytics();

    PlatformOverviewAnalyticsDTO getPlatformOverviewAnalytics(
            Integer months,
            Integer year,
            LocalDate startDate,
            LocalDate endDate);
}
