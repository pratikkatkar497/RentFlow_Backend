package com.RentFlow.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.RentFlow.entity.Payment;
import com.RentFlow.entity.UpiPaymentRequest;

public interface UpiPaymentRequestRepository
        extends JpaRepository<UpiPaymentRequest, Long> {

    Optional<UpiPaymentRequest> findByPayment(Payment payment);

    boolean existsByTransactionReference(String transactionReference);

    boolean existsBySubmittedUtrIgnoreCase(String submittedUtr);

    List<UpiPaymentRequest>
    findAllBySubmittedUtrIsNotNullOrderByUtrSubmittedAtDesc();
}