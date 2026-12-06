package com.RentFlow.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.RentFlow.entity.Lease;
import com.RentFlow.entity.Tenant;
import com.RentFlow.entity.Unit;
import com.RentFlow.entity.User;
import com.RentFlow.enums.LeaseStatus;

public interface LeaseRepository
        extends JpaRepository<Lease, Long>,
                JpaSpecificationExecutor<Lease> {

    // =========================================================
    // STATUS
    // =========================================================
	
	List<Lease> findByStatusAndEndDate(
	        LeaseStatus status,
	        LocalDate endDate);
	
	List<Lease> findByUnit_Property_OwnerAndStatus(
	        User owner,
	        LeaseStatus status);

    long countByStatus(
            LeaseStatus status);

    List<Lease> findByStatus(
            LeaseStatus status);

    List<Lease> findByStatusAndEndDateBefore(
            LeaseStatus status,
            LocalDate date);

    List<Lease> findByStatusAndEndDateLessThan(
            LeaseStatus status,
            LocalDate date);

    List<Lease> findByStatusAndEndDateLessThanEqual(
            LeaseStatus status,
            LocalDate date);

    // =========================================================
    // UNIT
    // =========================================================

    List<Lease> findByUnit(
            Unit unit);

    List<Lease> findByUnitAndStatus(
            Unit unit,
            LeaseStatus status);

    boolean existsByUnitAndStatus(
            Unit unit,
            LeaseStatus status);

    Optional<Lease> findFirstByUnitAndStatus(
            Unit unit,
            LeaseStatus status);

    // =========================================================
    // TENANT
    // =========================================================

    List<Lease> findByTenant(
            Tenant tenant);

    Page<Lease> findByTenant(
            Tenant tenant,
            Pageable pageable);

    Page<Lease> findByTenantAndStatus(
            Tenant tenant,
            LeaseStatus status,
            Pageable pageable);

    Optional<Lease> findByTenantAndStatus(
            Tenant tenant,
            LeaseStatus status);

    Optional<Lease>
    findFirstByTenantAndStatusOrderByEndDateDesc(
            Tenant tenant,
            LeaseStatus status);
    
    List<Lease> findByUnit_Property_OwnerAndStartDateBetween(
            User owner,
            LocalDate startDate,
            LocalDate endDate);
    List<Lease> findByUnit_Owner(User owner);
    
    List<Lease> findByUnit_OwnerAndStartDateBetween(
            User owner, LocalDate startDate, LocalDate endDate);
}