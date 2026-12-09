
package com.RentFlow.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.RentFlow.constant.AppConstants;
import com.RentFlow.dto.response.PlatformOverviewAnalyticsDTO;
import com.RentFlow.response.ApiResponse;
import com.RentFlow.service.AdminPlatformAnalyticsService;

@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminPlatformAnalyticsController {

    private final AdminPlatformAnalyticsService adminPlatformAnalyticsService;

    public AdminPlatformAnalyticsController(
            AdminPlatformAnalyticsService adminPlatformAnalyticsService) {
        this.adminPlatformAnalyticsService = adminPlatformAnalyticsService;
    }

    @GetMapping("/analytics")
    public ResponseEntity<ApiResponse<PlatformOverviewAnalyticsDTO>>
            getPlatformOverviewAnalytics(

                    @RequestParam(required = false)
                    Integer months,

                    @RequestParam(required = false)
                    Integer year,

                    @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate startDate,

                    @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate endDate) {

        PlatformOverviewAnalyticsDTO response =
                adminPlatformAnalyticsService.getPlatformOverviewAnalytics(
                        months,
                        year,
                        startDate,
                        endDate);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        AppConstants.SUCCESS,
                        response));
    }
}
