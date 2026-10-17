package com.RentFlow.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.RentFlow.constant.AppConstants;
import com.RentFlow.dto.response.PropertyAccessResponseDTO;
import com.RentFlow.response.ApiResponse;
import com.RentFlow.service.PropertyAccessService;

@RestController
@RequestMapping("/api/properties/{propertyId}/access")
public class PropertyAccessController {

    private final PropertyAccessService propertyAccessService;

    public PropertyAccessController(
            PropertyAccessService propertyAccessService) {

        this.propertyAccessService =
                propertyAccessService;
    }

    // =========================================================
    // GRANT MANAGER ACCESS
    //
    // POST
    // /api/properties/{propertyId}/access/manager
    // ?managerUserId=10
    // =========================================================

    @PostMapping("/manager")
    public ResponseEntity<
            ApiResponse<PropertyAccessResponseDTO>>
            grantManagerAccess(

                    @PathVariable Long propertyId,

                    @RequestParam Long managerUserId) {

        PropertyAccessResponseDTO response =
                propertyAccessService
                        .grantManagerAccess(
                                propertyId,
                                managerUserId);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        new ApiResponse<>(
                                true,
                                AppConstants.CREATED,
                                response));
    }

    // =========================================================
    // REVOKE MANAGER ACCESS
    // =========================================================

    @DeleteMapping("/manager/{managerUserId}")
    public ResponseEntity<ApiResponse<Void>>
            revokeManagerAccess(

                    @PathVariable Long propertyId,

                    @PathVariable Long managerUserId) {

        propertyAccessService
                .revokeManagerAccess(
                        propertyId,
                        managerUserId);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        AppConstants.DELETED,
                        null));
    }

    // =========================================================
    // GET ACTIVE PROPERTY ACCESS
    // =========================================================

    @GetMapping
    public ResponseEntity<
            ApiResponse<List<PropertyAccessResponseDTO>>>
            getPropertyAccess(
                    @PathVariable Long propertyId) {

        List<PropertyAccessResponseDTO> response =
                propertyAccessService
                        .getPropertyAccess(
                                propertyId);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        AppConstants.SUCCESS,
                        response));
    }
}