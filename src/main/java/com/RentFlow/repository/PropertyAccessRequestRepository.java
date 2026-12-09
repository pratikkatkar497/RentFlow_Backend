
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
import com.RentFlow.entity.PropertyAccessRequest;
import com.RentFlow.enums.PropertyAccessRequestStatus;

public interface PropertyAccessRequestRepository
        extends JpaRepository<PropertyAccessRequest, Long> {

    Optional<PropertyAccessRequest>
    findByPropertyAndRequestingOrganizationAndStatus(
            Property property,
            Organization requestingOrganization,
            PropertyAccessRequestStatus status);

    Optional<PropertyAccessRequest>
    findByIdAndRequestingOrganization(
            Long id,
            Organization requestingOrganization);

    List<PropertyAccessRequest>
    findByProperty_Organization_IdAndStatusOrderByRequestedAtDesc(
            Long propertyOrganizationId,
            PropertyAccessRequestStatus status);

    List<PropertyAccessRequest>
    findByRequestingOrganization_IdOrderByRequestedAtDesc(
            Long requestingOrganizationId);

    // Find requests by status, newest first.
    List<PropertyAccessRequest>
    findByStatusOrderByRequestedAtDesc(
            PropertyAccessRequestStatus status);

    // Find all requests for Super Admin history.
    List<PropertyAccessRequest>
    findAllByOrderByRequestedAtDesc();

    // Count requests by status for dashboard statistics.
    long countByStatus(PropertyAccessRequestStatus status);

    // Find pending requests for a specific property.
    List<PropertyAccessRequest>
    findByProperty_IdAndStatusOrderByRequestedAtDesc(
            Long propertyId,
            PropertyAccessRequestStatus status);

    // Lock request during approval or rejection.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r
            FROM PropertyAccessRequest r
            WHERE r.id = :requestId
            """)
    Optional<PropertyAccessRequest> findByIdForUpdate(
            @Param("requestId") Long requestId);
}
