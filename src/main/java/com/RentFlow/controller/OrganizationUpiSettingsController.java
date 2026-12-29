
package com.RentFlow.controller;

import javax.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.RentFlow.dto.request.OrganizationUpiSettingsRequestDTO;
import com.RentFlow.dto.response.OrganizationUpiSettingsResponseDTO;
import com.RentFlow.response.ApiResponse;
import com.RentFlow.service.OrganizationUpiSettingsService;

@RestController
@RequestMapping("/api/owner/payment-settings/upi")
public class OrganizationUpiSettingsController {

    private final OrganizationUpiSettingsService settingsService;

    public OrganizationUpiSettingsController(
            OrganizationUpiSettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<OrganizationUpiSettingsResponseDTO>>
            getMySettings() {

        OrganizationUpiSettingsResponseDTO response =
                settingsService.getMySettings();

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "UPI settings fetched successfully",
                        response
                )
        );
    }

    @PutMapping
    public ResponseEntity<ApiResponse<OrganizationUpiSettingsResponseDTO>>
            saveMySettings(
                    @Valid @RequestBody
                    OrganizationUpiSettingsRequestDTO request) {

        OrganizationUpiSettingsResponseDTO response =
                settingsService.saveMySettings(request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "UPI settings saved successfully",
                        response
                )
        );
    }
}
