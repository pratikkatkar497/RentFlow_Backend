
package com.RentFlow.repository;

import java.util.List;
import java.util.Optional;

import javax.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.RentFlow.entity.Property;
import com.RentFlow.entity.Tenant;
import com.RentFlow.entity.Unit;
import com.RentFlow.entity.User;
import com.RentFlow.enums.TenantStatus;
import com.RentFlow.enums.UnitOwnershipStatus;

public interface TenantRepository
        extends JpaRepository<Tenant, Long>,
                JpaSpecificationExecutor<Tenant> {

    Optional<Tenant> findByEmail(String email);

    Optional<Tenant> findByPhone(String phone);

    Optional<Tenant> findByUser(User user);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    boolean existsByProperty(Property property);

    boolean existsByPropertyAndStatus(
            Property property,
            TenantStatus status);

    boolean existsByUnitAndStatus(
            Unit unit,
            TenantStatus status);

    Optional<Tenant> findByUnit(Unit unit);

    Optional<Tenant> findByUnitAndStatus(
            Unit unit,
            TenantStatus status);

    List<Tenant> findByProperty(Property property);

    Page<Tenant> findByPropertyOwner(
            User owner,
            Pageable pageable);

    Page<Tenant> findByPropertyOwnerAndStatus(
            User owner,
            TenantStatus status,
            Pageable pageable);

    Optional<Tenant> findByIdAndPropertyOwner(
            Long tenantId,
            User owner);

    long countByPropertyOrganizationId(Long organizationId);

    @Query("""
            SELECT COUNT(DISTINCT t.id)
            FROM Tenant t
            WHERE t.unit IS NOT NULL
              AND EXISTS (
                  SELECT ownership.id
                  FROM UnitOwnership ownership
                  WHERE ownership.unit = t.unit
                    AND ownership.organization.id = :organizationId
                    AND ownership.status = :ownershipStatus
              )
            """)
    long countByOrganizationAndActiveUnitOwnership(
            @Param("organizationId") Long organizationId,
            @Param("ownershipStatus") UnitOwnershipStatus ownershipStatus);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT t
            FROM Tenant t
            WHERE t.id = :tenantId
            """)
    Optional<Tenant> findByIdForUpdate(
            @Param("tenantId") Long tenantId);

    @Query("""
            SELECT COUNT(DISTINCT t.id)
            FROM Tenant t
            JOIN t.user tenantUser
            WHERE tenantUser.organization.id = :organizationId
            """)
    long countByTenantUserOrganizationId(
            @Param("organizationId") Long organizationId);

    @Query(
        value = """
            SELECT t
            FROM Tenant t
            WHERE t.unit IS NOT NULL
              AND EXISTS (
                  SELECT ownership.id
                  FROM UnitOwnership ownership
                  WHERE ownership.unit = t.unit
                    AND ownership.organization.id = :organizationId
                    AND ownership.status = :ownershipStatus
              )
              AND (:tenantStatus IS NULL OR t.status = :tenantStatus)
            """,
        countQuery = """
            SELECT COUNT(t.id)
            FROM Tenant t
            WHERE t.unit IS NOT NULL
              AND EXISTS (
                  SELECT ownership.id
                  FROM UnitOwnership ownership
                  WHERE ownership.unit = t.unit
                    AND ownership.organization.id = :organizationId
                    AND ownership.status = :ownershipStatus
              )
              AND (:tenantStatus IS NULL OR t.status = :tenantStatus)
            """
    )
    Page<Tenant> findAllByOrganizationAndOwnershipStatus(
            @Param("organizationId") Long organizationId,
            @Param("ownershipStatus") UnitOwnershipStatus ownershipStatus,
            @Param("tenantStatus") TenantStatus tenantStatus,
            Pageable pageable);

    @Query("""
            SELECT t
            FROM Tenant t
            WHERE t.id = :tenantId
              AND t.unit IS NOT NULL
              AND EXISTS (
                  SELECT ownership.id
                  FROM UnitOwnership ownership
                  WHERE ownership.unit = t.unit
                    AND ownership.organization.id = :organizationId
                    AND ownership.status = :ownershipStatus
              )
            """)
    Optional<Tenant> findByIdAndOrganizationAndOwnershipStatus(
            @Param("tenantId") Long tenantId,
            @Param("organizationId") Long organizationId,
            @Param("ownershipStatus") UnitOwnershipStatus ownershipStatus);
}
