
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

    // All pending requests for the Super Admin review queue.
    List<PropertyAccessRequest>
    findByStatusOrderByRequestedAtDesc(
            PropertyAccessRequestStatus status);

    // Pending requests for one specific property.
    List<PropertyAccessRequest>
    findByProperty_IdAndStatusOrderByRequestedAtDesc(
            Long propertyId,
            PropertyAccessRequestStatus status);

    // Lock the request while approving or rejecting it.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r
            FROM PropertyAccessRequest r
            WHERE r.id = :requestId
            """)
    Optional<PropertyAccessRequest> findByIdForUpdate(
            @Param("requestId") Long requestId);
}
