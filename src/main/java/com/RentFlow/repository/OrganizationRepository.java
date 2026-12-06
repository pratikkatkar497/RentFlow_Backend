
package com.RentFlow.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import javax.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.RentFlow.entity.Organization;
import com.RentFlow.enums.OrganizationStatus;

public interface OrganizationRepository
        extends JpaRepository<Organization, Long> {

    Optional<Organization> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<Organization> findByStatus(
            OrganizationStatus status);

    List<Organization> findAllByOrderByIdDesc();

    long countByStatus(OrganizationStatus status);

    List<Organization> findByCreatedAtBetween(
            LocalDateTime start,
            LocalDateTime end);

    /**
     * Locks an organization row for the duration of the
     * surrounding transaction.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Organization o WHERE o.id = :organizationId")
    Optional<Organization> findByIdForUpdate(
            @Param("organizationId") Long organizationId);
    
    
}
