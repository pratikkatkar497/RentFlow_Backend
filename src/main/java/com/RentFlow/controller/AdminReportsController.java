
package com.RentFlow.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.RentFlow.constant.AppConstants;
import com.RentFlow.dto.response.AdminReportsResponseDTO;
import com.RentFlow.response.ApiResponse;
import com.RentFlow.service.AdminReportsService;

@RestController
@RequestMapping("/api/admin/reports")
public class AdminReportsController {

    private final AdminReportsService adminReportsService;

    public AdminReportsController(
            AdminReportsService adminReportsService) {
        this.adminReportsService = adminReportsService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<AdminReportsResponseDTO>> getReports(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate) {

        LocalDate effectiveEndDate =
                endDate != null ? endDate : LocalDate.now();

        LocalDate effectiveStartDate =
                startDate != null
                        ? startDate
                        : effectiveEndDate.minusDays(29);

        if (effectiveStartDate.isAfter(effectiveEndDate)) {
            throw new IllegalArgumentException(
                    "startDate must be on or before endDate");
        }

        AdminReportsResponseDTO response =
                adminReportsService.getReports(
                        effectiveStartDate,
                        effectiveEndDate);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        AppConstants.SUCCESS,
                        response));
    }
}
