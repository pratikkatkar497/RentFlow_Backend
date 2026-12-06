
package com.RentFlow.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.RentFlow.constant.AppConstants;
import com.RentFlow.dto.response.OwnerReportResponseDTO;
import com.RentFlow.response.ApiResponse;
import com.RentFlow.service.OwnerReportService;

@RestController
@RequestMapping("/api/owner/reports")
public class OwnerReportController {

    private final OwnerReportService ownerReportService;

    public OwnerReportController(OwnerReportService ownerReportService) {
        this.ownerReportService = ownerReportService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<OwnerReportResponseDTO>> getOwnerReport(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate) {

        OwnerReportResponseDTO report =
                ownerReportService.getOwnerReport(startDate, endDate);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        AppConstants.SUCCESS,
                        report));
    }
}
