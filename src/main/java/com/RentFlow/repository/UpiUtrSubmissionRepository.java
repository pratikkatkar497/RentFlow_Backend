
package com.RentFlow.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.RentFlow.entity.UpiPaymentRequest;
import com.RentFlow.entity.UpiUtrSubmission;

public interface UpiUtrSubmissionRepository
        extends JpaRepository<UpiUtrSubmission, Long> {

    boolean existsByUtrIgnoreCase(String utr);

    Optional<UpiUtrSubmission>
    findFirstByUpiPaymentRequestAndStatusOrderByCreatedAtDesc(
            UpiPaymentRequest upiPaymentRequest,
            String status
    );

    List<UpiUtrSubmission> findAllByStatusOrderByCreatedAtDesc(
            String status
    );

    List<UpiUtrSubmission>
    findAllByUpiPaymentRequestOrderByCreatedAtDesc(
            UpiPaymentRequest upiPaymentRequest
    );
}
