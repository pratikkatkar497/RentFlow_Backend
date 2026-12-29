package com.RentFlow.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import javax.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.RentFlow.entity.Lease;
import com.RentFlow.entity.Payment;
import com.RentFlow.entity.Tenant;
import com.RentFlow.entity.Unit;
import com.RentFlow.entity.User;
import com.RentFlow.enums.PaymentStatus;
import com.RentFlow.enums.PaymentType;

public interface PaymentRepository
        extends JpaRepository<Payment, Long>,
                JpaSpecificationExecutor<Payment> {
	
	boolean existsByLeaseAndDueDateAndPaymentType(
	        Lease lease,
	        LocalDate dueDate,
	        PaymentType paymentType);
	
	boolean existsByLeaseAndDueDateAndPaymentTypeAndIdNot(
	        Lease lease,
	        LocalDate dueDate,
	        PaymentType paymentType,
	        Long id);
	
	
	List<Payment> findByLease_TenantAndLease_UnitAndPaymentType(
	        Tenant tenant,
	        Unit unit,
	        PaymentType paymentType
	);
	
	List<Payment> findByLease_Unit_Property_Owner(
	        User owner);

    List<Payment> findByLease(Lease lease);

    Page<Payment> findByLease(
            Lease lease,
            Pageable pageable);

    List<Payment> findByStatus(
            PaymentStatus status);

    Page<Payment> findByStatus(
            PaymentStatus status,
            Pageable pageable);

    List<Payment> findByLeaseAndStatus(
            Lease lease,
            PaymentStatus status);

    Optional<Payment> findFirstByLeaseAndStatusOrderByDueDateAsc(
            Lease lease,
            PaymentStatus status);

    boolean existsByLeaseAndDueDate(
            Lease lease,
            LocalDate dueDate);

    List<Payment> findByDueDateBefore(
            LocalDate date);

    List<Payment> findByDueDateLessThanEqual(
            LocalDate date);

    List<Payment> findByStatusAndDueDateBefore(
            PaymentStatus status,
            LocalDate date);

    List<Payment> findByStatusAndDueDateLessThanEqual(
            PaymentStatus status,
            LocalDate date);

    List<Payment> findByLeaseTenant(
            Tenant tenant);

    Page<Payment> findByLeaseTenant(
            Tenant tenant,
            Pageable pageable);

    List<Payment> findByLeaseTenantAndStatus(
            Tenant tenant,
            PaymentStatus status);

    Page<Payment> findByLeaseTenantAndStatus(
            Tenant tenant,
            PaymentStatus status,
            Pageable pageable);

    Optional<Payment> findByIdAndLeaseTenant(
            Long paymentId,
            Tenant tenant);

    Optional<Payment> findByTransactionReference(
            String transactionReference);

    boolean existsByTransactionReference(
            String transactionReference);

    long countByStatus(
            PaymentStatus status);

    long countByLease(
            Lease lease);

    long countByLeaseTenant(
            Tenant tenant);
    List<Payment> findByLease_Unit_Property_OwnerAndDueDateBetween(
            User owner,
            LocalDate startDate,
            LocalDate endDate);
    boolean existsByLeaseAndPaymentType(
            Lease lease,
            PaymentType paymentType);

    List<Payment> findByLease_Unit_Owner(User owner);
    
    
    
    List<Payment> findByLease_Unit_OwnerAndDueDateBetween(
            User owner, LocalDate startDate, LocalDate endDate);

    List<Payment> findByLease_Unit_OwnerAndPaymentDateBetween(
            User owner, LocalDate startDate, LocalDate endDate);
    /*
     * =========================================================
     * CONCURRENCY PROTECTION
     * =========================================================
     *
     * Locks the selected payment row for writing.
     *
     * Example:
     *
     * Request A -> reads payment 10 -> obtains lock
     * Request B -> tries payment 10 -> waits
     *
     * Request A -> marks PAID -> commits
     *
     * Request B -> continues and sees PAID
     *           -> rejected
     *
     * This prevents two simultaneous requests from processing
     * the same payment as if both were still PENDING.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payment p WHERE p.id = :paymentId")
    Optional<Payment> findByIdForUpdate(
            @Param("paymentId") Long paymentId);
}