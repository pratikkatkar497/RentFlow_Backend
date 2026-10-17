
package com.RentFlow.repository;

import java.util.List;
import java.util.Optional;

import javax.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.RentFlow.entity.Organization;
import com.RentFlow.entity.Unit;
import com.RentFlow.entity.UnitClaim;
import com.RentFlow.entity.User;
import com.RentFlow.enums.UnitClaimStatus;

public interface UnitClaimRepository
        extends JpaRepository<UnitClaim, Long>,
                JpaSpecificationExecutor<UnitClaim> {

    // =========================================================
    // Find specific claim
    // =========================================================

    Optional<UnitClaim> findByUnitAndRequestingOrganizationAndStatus(
            Unit unit,
            Organization organization,
            UnitClaimStatus status);

    // =========================================================
    // Organization claims
    // =========================================================

    List<UnitClaim> findByRequestingOrganizationOrderByIdDesc(
            Organization organization);

    // =========================================================
    // User claims
    // =========================================================

    List<UnitClaim> findByRequestingUserOrderByIdDesc(
            User user);

    // =========================================================
    // Claims by status
    // =========================================================

    List<UnitClaim> findByStatusOrderByIdDesc(
            UnitClaimStatus status);

    // =========================================================
    // Check duplicate pending claim
    // =========================================================

    boolean existsByUnitAndRequestingOrganizationAndStatus(
            Unit unit,
            Organization organization,
            UnitClaimStatus status);
    
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM UnitClaim c WHERE c.id = :claimId")
    Optional<UnitClaim> findByIdForUpdate(
            @Param("claimId") Long claimId);
    
    @Query("SELECT c.unit.id FROM UnitClaim c WHERE c.id = :claimId")
    Optional<Long> findUnitIdByClaimId(
            @Param("claimId") Long claimId);
}

