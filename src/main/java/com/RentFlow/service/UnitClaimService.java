
package com.RentFlow.service;

import java.util.List;

import org.springframework.data.domain.Pageable;

import com.RentFlow.dto.request.CreateUnitClaimRequestDTO;
import com.RentFlow.dto.response.PageResponseDTO;
import com.RentFlow.dto.response.UnitClaimResponseDTO;
import com.RentFlow.enums.UnitClaimStatus;

public interface UnitClaimService {

    // =========================================================
    // OWNER / ORGANIZATION
    // =========================================================

    UnitClaimResponseDTO createClaim(
            Long unitId,
            CreateUnitClaimRequestDTO request);

    List<UnitClaimResponseDTO> getMyClaims();

    // =========================================================
    // SUPER ADMIN
    // =========================================================

    /*
     * Existing endpoint.
     *
     * Kept for backward compatibility.
     */
    List<UnitClaimResponseDTO> getPendingClaims();

    /*
     * New paginated Admin claim search.
     *
     * Supports:
     * - status filtering
     * - free-text search
     * - pagination
     */
    PageResponseDTO<UnitClaimResponseDTO> getAdminClaims(
            UnitClaimStatus status,
            String search,
            Pageable pageable);

    // =========================================================
    // SUPER ADMIN - APPROVE
    // =========================================================

    UnitClaimResponseDTO approveClaim(
            Long claimId,
            String reviewMessage);

    // =========================================================
    // SUPER ADMIN - REJECT
    // =========================================================

    UnitClaimResponseDTO rejectClaim(
            Long claimId,
            String reviewMessage);
}

