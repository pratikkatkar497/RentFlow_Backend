
package com.RentFlow.repository;

import java.util.Optional;

import javax.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.RentFlow.entity.PaymentOrder;

public interface PaymentOrderRepository
        extends JpaRepository<PaymentOrder, Long> {

    /**
     * Locks the matching payment order while it is being verified.
     * The lock is held until the surrounding transaction completes.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PaymentOrder p "
            + "WHERE p.razorpayOrderId = :orderId")
    Optional<PaymentOrder> findByRazorpayOrderIdForUpdate(
            @Param("orderId") String orderId);

    /**
     * Checks whether a Razorpay payment ID is already associated
     * with a saved payment order.
     */
    boolean existsByRazorpayPaymentId(String paymentId);

	boolean existsByPlan_Id(Long id);
}
