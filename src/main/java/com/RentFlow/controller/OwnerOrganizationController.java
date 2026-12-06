package com.RentFlow.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.RentFlow.dto.response.OrganizationResponseDTO;
import com.RentFlow.response.ApiResponse;
import com.RentFlow.service.OrganizationService;

@RestController
@RequestMapping("/api/organization")
public class OwnerOrganizationController {

    private final OrganizationService organizationService;

    public OwnerOrganizationController(
            OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<OrganizationResponseDTO>>
            getMyOrganization() {

        OrganizationResponseDTO organization =
                organizationService.getMyOrganization();

        ApiResponse<OrganizationResponseDTO> response =
                new ApiResponse<>(
                        true,
                        "Organization fetched successfully",
                        organization);

        return ResponseEntity.ok(response);
    }
}