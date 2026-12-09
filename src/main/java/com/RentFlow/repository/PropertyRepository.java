package com.RentFlow.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.RentFlow.entity.Property;
import com.RentFlow.entity.User;
import com.RentFlow.enums.PropertyStatus;
import com.RentFlow.enums.PropertyType;

public interface PropertyRepository
        extends JpaRepository<Property, Long>,
                JpaSpecificationExecutor<Property> {

    // =========================================================
    // ORGANIZATION PROPERTY COUNT
    // =========================================================

    long countByOrganizationId(
            Long organizationId);

    // =========================================================
    // TEMPORARY LEGACY COUNT
    // =========================================================

    long countByOwnerOrganizationId(
            Long organizationId);

    // =========================================================
    // ORGANIZATION PROPERTIES
    // =========================================================

    List<Property> findByOrganizationId(
            Long organizationId);

    Page<Property> findByOrganizationId(
            Long organizationId,
            Pageable pageable);

    // =========================================================
    // PROPERTY BY ID + ORGANIZATION
    // =========================================================

    Optional<Property> findByIdAndOrganizationId(
            Long id,
            Long organizationId);

    // =========================================================
    // MANAGER ACCESS
    // =========================================================

    @Query("""
            SELECT DISTINCT p
            FROM Property p
            JOIN PropertyAccess pa
                ON pa.property = p
            WHERE p.id = :propertyId
              AND p.organization.id = :organizationId
              AND pa.organization.id = :organizationId
              AND pa.user.id = :userId
              AND pa.status =
                    com.RentFlow.enums.PropertyAccessStatus.ACTIVE
            """)
    Optional<Property> findAccessibleProperty(
            @Param("propertyId")
            Long propertyId,

            @Param("organizationId")
            Long organizationId,

            @Param("userId")
            Long userId);

    // =========================================================
    // MANAGER ACCESS - PAGINATED
    // =========================================================

    @Query("""
            SELECT DISTINCT p
            FROM Property p
            JOIN PropertyAccess pa
                ON pa.property = p
            WHERE p.organization.id = :organizationId
              AND pa.organization.id = :organizationId
              AND pa.user.id = :userId
              AND pa.status =
                    com.RentFlow.enums.PropertyAccessStatus.ACTIVE
            """)
    Page<Property> findAccessibleProperties(
            @Param("organizationId")
            Long organizationId,

            @Param("userId")
            Long userId,

            Pageable pageable);

    // =========================================================
    // TEMPORARY LEGACY OWNER QUERIES
    // =========================================================

    List<Property> findByOwner(
            User owner);

    Page<Property> findByOwner(
            User owner,
            Pageable pageable);

    Page<Property>
    findByOwnerAndPropertyNameContainingIgnoreCase(
            User owner,
            String propertyName,
            Pageable pageable);

    Page<Property>
    findByOwnerAndCityContainingIgnoreCase(
            User owner,
            String city,
            Pageable pageable);

    Page<Property> findByOwnerAndPropertyType(
            User owner,
            PropertyType propertyType,
            Pageable pageable);

    Page<Property> findByOwnerAndStatus(
            User owner,
            PropertyStatus status,
            Pageable pageable);

    Optional<Property> findByIdAndOwner(
            Long id,
            User owner);

    // =========================================================
    // EXISTING ORGANIZATION-SCOPED PHYSICAL DUPLICATE CHECK
    //
    // IMPORTANT:
    // This is NOT being removed yet.
    //
    // Existing Property creation still uses this until the
    // new property relationship architecture is migrated.
    // =========================================================

    boolean existsByOrganizationIdAndPhysicalIdentityKey(
            Long organizationId,
            String physicalIdentityKey);

    Optional<Property>
    findByOrganizationIdAndPhysicalIdentityKey(
            Long organizationId,
            String physicalIdentityKey);

    // =========================================================
    // NEW GLOBAL PHYSICAL PROPERTY DISCOVERY
    //
    // This is READ-ONLY duplicate discovery.
    //
    // It does NOT mean that matching properties are definitely
    // the same legal/physical property.
    //
    // The result is used to show the user:
    //
    // "A property with this physical address may already exist."
    //
    // Do NOT add a UNIQUE constraint based on this field yet.
    // =========================================================

    List<Property> findByPhysicalIdentityKey(
            String physicalIdentityKey);
    
 // =========================================================
 // OWNER ACCESS - OWNED + APPROVED SHARED PROPERTIES
 // =========================================================

 @Query("""
         SELECT DISTINCT p
         FROM Property p
         WHERE p.organization.id = :organizationId
            OR EXISTS (
                 SELECT pa.id
                 FROM PropertyAccess pa
                 WHERE pa.property = p
                   AND pa.organization.id = :organizationId
                   AND pa.user.id = :userId
                   AND pa.status =
                       com.RentFlow.enums.PropertyAccessStatus.ACTIVE
            )
         """)
 Page<Property> findPropertiesAccessibleToOwner(
         @Param("organizationId") Long organizationId,
         @Param("userId") Long userId,
         Pageable pageable);

 @Query("""
         SELECT DISTINCT p
         FROM Property p
         WHERE p.id = :propertyId
           AND (
                 p.organization.id = :organizationId
                 OR EXISTS (
                     SELECT pa.id
                     FROM PropertyAccess pa
                     WHERE pa.property = p
                       AND pa.organization.id = :organizationId
                       AND pa.user.id = :userId
                       AND pa.status =
                           com.RentFlow.enums.PropertyAccessStatus.ACTIVE
                 )
           )
         """)
 Optional<Property> findPropertyAccessibleToOwner(
         @Param("propertyId") Long propertyId,
         @Param("organizationId") Long organizationId,
         @Param("userId") Long userId);
}