
package com.RentFlow.controller;

import java.util.List;

import javax.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.RentFlow.dto.request.CreateUnitClaimRequestDTO;
import com.RentFlow.dto.request.ReviewUnitClaimRequestDTO;
import com.RentFlow.dto.response.UnitClaimResponseDTO;
import com.RentFlow.response.ApiResponse;
import com.RentFlow.service.UnitClaimService;

import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.RequestParam;

import com.RentFlow.dto.response.PageResponseDTO;
import com.RentFlow.enums.UnitClaimStatus;

@RestController
@RequestMapping("/api/unit-claims")
public class UnitClaimController {

    private final UnitClaimService unitClaimService;

    public UnitClaimController(
            UnitClaimService unitClaimService) {

        this.unitClaimService =
                unitClaimService;
    }

    // =========================================================
    // Owner/Organization
    // =========================================================

    @PostMapping("/unit/{unitId}")
    public ResponseEntity<ApiResponse<UnitClaimResponseDTO>>
            createClaim(
                    @PathVariable Long unitId,
                    @Valid @RequestBody
                    CreateUnitClaimRequestDTO request) {

        UnitClaimResponseDTO response =
                unitClaimService.createClaim(
                        unitId,
                        request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        new ApiResponse<>(
                                true,
                                "Unit claim submitted successfully",
                                response));
    }

    @GetMapping("/admin")
    public ResponseEntity<ApiResponse<PageResponseDTO<UnitClaimResponseDTO>>>
            getAdminClaims(
                    @RequestParam(required = false) UnitClaimStatus status,
                    @RequestParam(required = false) String search,
                    Pageable pageable) {

        PageResponseDTO<UnitClaimResponseDTO> claims =
                unitClaimService.getAdminClaims(
                        status,
                        search,
                        pageable);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Claims fetched successfully",
                        claims));
    }
    
    // =========================================================
    // My Claims
    // =========================================================

    @GetMapping("/my")
    public ResponseEntity<
            ApiResponse<List<UnitClaimResponseDTO>>>
            getMyClaims() {

        List<UnitClaimResponseDTO> claims =
                unitClaimService.getMyClaims();

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Claims fetched successfully",
                        claims));
    }

    // =========================================================
    // SUPER ADMIN
    // =========================================================

    @GetMapping("/admin/pending")
    public ResponseEntity<
            ApiResponse<List<UnitClaimResponseDTO>>>
            getPendingClaims() {

        List<UnitClaimResponseDTO> claims =
                unitClaimService.getPendingClaims();

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Pending claims fetched successfully",
                        claims));
    }

    // =========================================================
    // SUPER ADMIN - APPROVE
    // =========================================================

    @PostMapping(
            "/admin/{claimId}/approve")
    public ResponseEntity<
            ApiResponse<UnitClaimResponseDTO>>
            approveClaim(
                    @PathVariable Long claimId,
                    @Valid @RequestBody
                    ReviewUnitClaimRequestDTO request) {

        UnitClaimResponseDTO response =
                unitClaimService.approveClaim(
                        claimId,
                        request != null
                                ? request.getReviewMessage()
                                : null);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Unit claim approved successfully",
                        response));
    }

    // =========================================================
    // SUPER ADMIN - REJECT
    // =========================================================

    @PostMapping(
            "/admin/{claimId}/reject")
    public ResponseEntity<
            ApiResponse<UnitClaimResponseDTO>>
            rejectClaim(
                    @PathVariable Long claimId,
                    @Valid @RequestBody
                    ReviewUnitClaimRequestDTO request) {

        UnitClaimResponseDTO response =
                unitClaimService.rejectClaim(
                        claimId,
                        request != null
                                ? request.getReviewMessage()
                                : null);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Unit claim rejected successfully",
                        response));
    }
}
