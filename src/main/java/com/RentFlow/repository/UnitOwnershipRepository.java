package com.RentFlow.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.RentFlow.entity.Organization;
import com.RentFlow.entity.Unit;
import com.RentFlow.entity.UnitOwnership;
import com.RentFlow.entity.User;
import com.RentFlow.enums.UnitOwnershipStatus;

public interface UnitOwnershipRepository
        extends JpaRepository<UnitOwnership, Long> {
	
	@Query("""
		    SELECT COUNT(DISTINCT ownership.unit.id)
		    FROM UnitOwnership ownership
		    WHERE ownership.organization.id = :organizationId
		      AND ownership.status = :status
		    """)
		long countDistinctUnitsByOrganizationIdAndStatus(
		        @Param("organizationId") Long organizationId,
		        @Param("status") UnitOwnershipStatus status);

    // =========================================================
    // Find active ownership of a unit
    // =========================================================

    Optional<UnitOwnership>
            findByUnitAndStatus(
                    Unit unit,
                    UnitOwnershipStatus status);

    // =========================================================
    // Find ownership for specific user
    // =========================================================

    Optional<UnitOwnership>
            findByUnitAndUserAndStatus(
                    Unit unit,
                    User user,
                    UnitOwnershipStatus status);

    // =========================================================
    // Find organization's active unit ownerships
    // =========================================================

    List<UnitOwnership>
            findByOrganizationAndStatus(
                    Organization organization,
                    UnitOwnershipStatus status);

    // =========================================================
    // Find user's active unit ownerships
    // =========================================================

    List<UnitOwnership>
            findByUserAndStatus(
                    User user,
                    UnitOwnershipStatus status);

    // =========================================================
    // Check if unit already has active ownership
    // =========================================================

    boolean existsByUnitAndStatus(
            Unit unit,
            UnitOwnershipStatus status);

    // =========================================================
    // Check organization's ownership
    // =========================================================

    boolean existsByUnitAndOrganizationAndStatus(
            Unit unit,
            Organization organization,
            UnitOwnershipStatus status);

    // =========================================================
    // Check user's ownership
    // =========================================================
    //
    // Prevents the same user from being associated with the
    // same unit more than once while an ownership record is
    // ACTIVE.
    //
    // Historical ownership remains possible because the query
    // checks ACTIVE status only.
    // =========================================================

    boolean existsByUnitAndUserAndStatus(
            Unit unit,
            User user,
            UnitOwnershipStatus status);
}