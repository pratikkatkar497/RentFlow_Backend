package com.RentFlow.repository;

import java.util.List;
import java.util.Optional;

import javax.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;

import com.RentFlow.entity.Property;
import com.RentFlow.entity.Unit;
import com.RentFlow.entity.User;
import com.RentFlow.enums.UnitOwnershipStatus;
import com.RentFlow.enums.UnitStatus;
import com.RentFlow.repository.projection.PropertyUnitSummaryProjection;

public interface UnitRepository
        extends JpaRepository<Unit, Long>,
                JpaSpecificationExecutor<Unit> {

    List<Unit> findByProperty(
            Property property);

    Page<Unit> findByProperty(
            Property property,
            Pageable pageable);

    List<Unit> findByPropertyAndStatus(
            Property property,
            UnitStatus status);

    Optional<Unit> findByPropertyAndUnitNumber(
            Property property,
            String unitNumber);

    boolean existsByPropertyAndUnitNumber(
            Property property,
            String unitNumber);

    long countByProperty(
            Property property);

    long countByPropertyId(
            Long propertyId);

    long countByPropertyOrganizationId(
            Long organizationId);

    long countByPropertyIdAndStatus(
            Long propertyId,
            UnitStatus status);

    long countByPropertyAndStatus(
            Property property,
            UnitStatus status);

    Optional<Unit> findByIdAndPropertyOwner(
            Long unitId,
            User owner);
    List<Unit> findByOwner(User owner);
    // =========================================================
    // Find units in a property that are actively owned by user
    //
    // Important:
    // Property ownership and Unit ownership are different.
    //
    // This allows:
    //
    // Pratik Properties
    //     Green Residency
    //         Unit 101 -> Pratik
    //
    // Amit Properties
    //     Unit 102 -> Amit
    //
    // Amit can retrieve Unit 102 without becoming owner of the
    // entire property.
    // =========================================================

    @Query("""
            SELECT u
            FROM Unit u
            WHERE u.property.id = :propertyId
              AND EXISTS (
                    SELECT 1
                    FROM UnitOwnership ownership
                    WHERE ownership.unit.id = u.id
                      AND ownership.user.id = :userId
                      AND ownership.status = :status
              )
            ORDER BY u.id ASC
            """)
    List<Unit> findOwnedUnitsByPropertyAndUser(
            @Param("propertyId")
            Long propertyId,

            @Param("userId")
            Long userId,

            @Param("status")
            UnitOwnershipStatus status);
    

    @Query("""
            SELECT DISTINCT u
            FROM Unit u
            JOIN UnitOwnership ownership
                ON ownership.unit = u
            WHERE u.property.id = :propertyId
              AND ownership.organization.id = :organizationId
              AND ownership.status = :status
            ORDER BY u.id ASC
            """)
    List<Unit> findOwnedUnitsByPropertyAndOrganization(
            @Param("propertyId") Long propertyId,
            @Param("organizationId") Long organizationId,
            @Param("status") UnitOwnershipStatus status);

    
    
    @Query("""
            SELECT u
            FROM Unit u
            WHERE u.property.id = :propertyId
              AND EXISTS (
                  SELECT o.id
                  FROM UnitOwnership o
                  WHERE o.unit = u
                    AND o.organization.id = :organizationId
                    AND o.status = :status
              )
            """)
    List<Unit> findByPropertyAndOwningOrganization(
            @Param("propertyId") Long propertyId,
            @Param("organizationId") Long organizationId,
            @Param("status") UnitOwnershipStatus status);

    // =========================================================
    // Property Unit Summary
    // =========================================================

    @Query("""
            SELECT
                u.property.id AS propertyId,

                COUNT(u.id) AS totalUnits,

                SUM(
                    CASE
                        WHEN u.status =
                            com.RentFlow.enums.UnitStatus.AVAILABLE
                        THEN 1
                        ELSE 0
                    END
                ) AS availableUnits,

                SUM(
                    CASE
                        WHEN u.status =
                            com.RentFlow.enums.UnitStatus.OCCUPIED
                        THEN 1
                        ELSE 0
                    END
                ) AS occupiedUnits,

                SUM(
                    CASE
                        WHEN u.status =
                            com.RentFlow.enums.UnitStatus.MAINTENANCE
                        THEN 1
                        ELSE 0
                    END
                ) AS maintenanceUnits,

                SUM(
                    CASE
                        WHEN u.status =
                            com.RentFlow.enums.UnitStatus.INACTIVE
                        THEN 1
                        ELSE 0
                    END
                ) AS inactiveUnits,

                MIN(u.monthlyRent) AS minRent,

                MAX(u.monthlyRent) AS maxRent,

                MIN(u.area) AS minArea,

                MAX(u.area) AS maxArea,

                MIN(u.bedrooms) AS minBedrooms,

                MAX(u.bedrooms) AS maxBedrooms

            FROM Unit u

            WHERE u.property.id IN :propertyIds

            GROUP BY u.property.id
            """)
    List<PropertyUnitSummaryProjection>
            getPropertyUnitSummaries(
                    @Param("propertyIds")
                    List<Long> propertyIds);

    // =========================================================
    // Pessimistic lock
    // =========================================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT u
            FROM Unit u
            WHERE u.id = :unitId
            """)
    Optional<Unit> findByIdForUpdate(
            @Param("unitId")
            Long unitId);
}