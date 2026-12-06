package com.RentFlow.repository;

import java.util.Optional;
import javax.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.RentFlow.entity.RentPaymentOrder;

public interface RentPaymentOrderRepository
        extends JpaRepository<RentPaymentOrder, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM RentPaymentOrder o WHERE o.razorpayOrderId = :orderId")
    Optional<RentPaymentOrder> findByRazorpayOrderIdForUpdate(
            @Param("orderId") String orderId);

    boolean existsByRazorpayPaymentId(String paymentId);
}