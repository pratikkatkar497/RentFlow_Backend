package com.RentFlow.repository;

import java.util.List;
import java.util.Optional;

import javax.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.RentFlow.entity.Organization;
import com.RentFlow.entity.Property;
import com.RentFlow.entity.PropertyAccess;
import com.RentFlow.entity.User;
import com.RentFlow.enums.PropertyAccessStatus;

public interface PropertyAccessRepository
        extends JpaRepository<PropertyAccess, Long> {

    // =========================================================
    // Find access for property + user
    // =========================================================

    Optional<PropertyAccess> findByPropertyAndUser(
            Property property,
            User user);

    // =========================================================
    // Find access for property + organization + user
    // =========================================================

    Optional<PropertyAccess> findByPropertyAndOrganizationAndUser(
            Property property,
            Organization organization,
            User user);

    // =========================================================
    // LOCK EXISTING ACCESS RECORD
    //
    // Used when granting/reactivating access.
    //
    // Prevents two concurrent requests from modifying the
    // same existing access record simultaneously.
    // =========================================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT pa
            FROM PropertyAccess pa
            WHERE pa.property = :property
              AND pa.user = :user
            """)
    Optional<PropertyAccess> findByPropertyAndUserForUpdate(
            @Param("property") Property property,
            @Param("user") User user);

    // =========================================================
    // Find access records for property
    // =========================================================

    List<PropertyAccess> findByPropertyAndStatus(
            Property property,
            PropertyAccessStatus status);

    // =========================================================
    // Find access records for organization
    // =========================================================

    List<PropertyAccess> findByOrganizationAndStatus(
            Organization organization,
            PropertyAccessStatus status);

    // =========================================================
    // Check user access
    // =========================================================

    boolean existsByPropertyAndUserAndStatus(
            Property property,
            User user,
            PropertyAccessStatus status);

    // =========================================================
    // Check organization access
    // =========================================================

    boolean existsByPropertyAndOrganizationAndStatus(
            Property property,
            Organization organization,
            PropertyAccessStatus status);

    // =========================================================
    // Delete access records
    //
    // Kept for legacy property deletion flow.
    // Eventually properties should be archived/inactivated
    // instead of physically deleted.
    // =========================================================

    void deleteByProperty(Property property);
}