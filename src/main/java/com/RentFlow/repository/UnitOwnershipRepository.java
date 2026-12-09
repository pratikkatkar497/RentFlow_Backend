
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

    @Query("""
            SELECT COUNT(DISTINCT ownership.unit.property.id)
            FROM UnitOwnership ownership
            WHERE ownership.organization.id = :organizationId
              AND ownership.status = :status
            """)
    long countDistinctPropertiesByOrganizationIdAndStatus(
            @Param("organizationId") Long organizationId,
            @Param("status") UnitOwnershipStatus status);

    Optional<UnitOwnership> findByUnitAndStatus(
            Unit unit,
            UnitOwnershipStatus status);

    Optional<UnitOwnership> findByUnitAndUserAndStatus(
            Unit unit,
            User user,
            UnitOwnershipStatus status);

    List<UnitOwnership> findByOrganizationAndStatus(
            Organization organization,
            UnitOwnershipStatus status);

    List<UnitOwnership> findByUserAndStatus(
            User user,
            UnitOwnershipStatus status);

    boolean existsByUnitAndStatus(
            Unit unit,
            UnitOwnershipStatus status);

    boolean existsByUnitAndOrganizationAndStatus(
            Unit unit,
            Organization organization,
            UnitOwnershipStatus status);

    boolean existsByUnitAndUserAndStatus(
            Unit unit,
            User user,
            UnitOwnershipStatus status);
}
