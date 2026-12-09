
package com.RentFlow.controller;

import java.util.List;

import javax.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.RentFlow.dto.request.OrganizationRequestDTO;
import com.RentFlow.dto.response.OrganizationOverviewDTO;
import com.RentFlow.dto.response.OrganizationResponseDTO;
import com.RentFlow.response.ApiResponse;
import com.RentFlow.service.OrganizationService;

@RestController
@RequestMapping("/api/admin/organizations")
public class OrganizationController {

    private final OrganizationService organizationService;

    public OrganizationController(
            OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<OrganizationResponseDTO>>
            createOrganization(
                    @Valid @RequestBody OrganizationRequestDTO request) {

        OrganizationResponseDTO data =
                organizationService.createOrganization(request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Organization created successfully",
                        data));
    }

    // ORGANIZATION 360 OVERVIEW
    @GetMapping("/{id}/overview")
    public ResponseEntity<ApiResponse<OrganizationOverviewDTO>>
            getOrganizationOverview(@PathVariable Long id) {

        OrganizationOverviewDTO data =
                organizationService.getOrganizationOverview(id);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Organization overview fetched successfully",
                        data));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<OrganizationResponseDTO>>>
            getAllOrganizations() {

        List<OrganizationResponseDTO> data =
                organizationService.getAllOrganizations();

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Organizations fetched successfully",
                        data));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<OrganizationResponseDTO>>
            getOrganizationById(@PathVariable Long id) {

        OrganizationResponseDTO data =
                organizationService.getOrganizationById(id);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Organization fetched successfully",
                        data));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<OrganizationResponseDTO>>
            updateOrganization(
                    @PathVariable Long id,
                    @Valid @RequestBody OrganizationRequestDTO request) {

        OrganizationResponseDTO data =
                organizationService.updateOrganization(id, request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Organization updated successfully",
                        data));
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<ApiResponse<String>>
            deactivateOrganization(@PathVariable Long id) {

        organizationService.deactivateOrganization(id);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Organization deactivated successfully",
                        null));
    }

    @PatchMapping("/{id}/activate")
    public ResponseEntity<ApiResponse<String>>
            activateOrganization(@PathVariable Long id) {

        organizationService.activateOrganization(id);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Organization activated successfully",
                        null));
    }

    @PatchMapping("/{organizationId}/owner/{ownerId}")
    public ResponseEntity<ApiResponse<String>>
            assignOwner(
                    @PathVariable Long organizationId,
                    @PathVariable Long ownerId) {

        organizationService.assignOwner(organizationId, ownerId);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Owner assigned successfully",
                        null));
    }
}
