package com.RentFlow.service;

import java.util.List;

import com.RentFlow.dto.request.CreatePaymentRequestDTO;
import com.RentFlow.dto.request.GeneratePaymentRequestDTO;
import com.RentFlow.dto.request.MarkPaymentPaidRequestDTO;
import com.RentFlow.dto.request.RejectUpiPaymentRequestDTO;
import com.RentFlow.dto.request.SubmitUpiUtrRequestDTO;
import com.RentFlow.dto.request.UpdatePaymentRequestDTO;
import com.RentFlow.dto.request.VerifyUpiPaymentRequestDTO;
import com.RentFlow.dto.response.OwnerUpiVerificationResponseDTO;
import com.RentFlow.dto.response.PageResponseDTO;
import com.RentFlow.dto.response.PaymentResponseDTO;
import com.RentFlow.dto.response.UpiPaymentRequestResponseDTO;
import com.RentFlow.dto.response.UpiUtrHistoryResponseDTO;
import com.RentFlow.dto.response.UpiUtrSubmissionResponseDTO;
import com.RentFlow.enums.PaymentStatus;

public interface PaymentService {

    // =========================================================
    // Create Payment
    // =========================================================

    PaymentResponseDTO createPayment(
            CreatePaymentRequestDTO request);

    // =========================================================
    // Generate Payment
    // =========================================================

    PaymentResponseDTO generatePayment(
            GeneratePaymentRequestDTO request);

    // =========================================================
    // Scheduled Monthly Payments
    // =========================================================

    void generateMonthlyPayments();

    // =========================================================
    // OWNER - Get All Payments
    // =========================================================

    PageResponseDTO<PaymentResponseDTO> getAllPayments(
            int page,
            int size,
            String sortBy,
            String direction,
            PaymentStatus status);

    // =========================================================
    // OWNER - Get Payment By ID
    // =========================================================

    PaymentResponseDTO getPaymentById(
            Long paymentId);

    // =========================================================
    // OWNER - Update Payment
    // =========================================================

    PaymentResponseDTO updatePayment(
            Long paymentId,
            UpdatePaymentRequestDTO request);

    // =========================================================
    // TENANT - Get My Payments
    // =========================================================

    PageResponseDTO<PaymentResponseDTO> getMyPayments(
            int page,
            int size,
            String sortBy,
            String direction,
            PaymentStatus status);

    // =========================================================
    // TENANT - Get My Payment By ID
    // =========================================================

    PaymentResponseDTO getMyPaymentById(
            Long paymentId);

    // =========================================================
    // OWNER - Mark Payment As Paid
    // =========================================================

    PaymentResponseDTO markPaymentAsPaid(
            Long paymentId,
            MarkPaymentPaidRequestDTO request);

    // =========================================================
    // OWNER - Get Payments By Status
    // =========================================================

    PageResponseDTO<PaymentResponseDTO> getPaymentsByStatus(
            PaymentStatus status,
            int page,
            int size,
            String sortBy,
            String direction);

    // =========================================================
    // Scheduled Overdue Payments
    // =========================================================

    void updateOverduePayments();
    /**
     * Finalize a tenant rent payment only after server-side
     * Razorpay verification.
     */
    PaymentResponseDTO confirmVerifiedOnlinePayment(
            Long paymentId,
            String gatewayPaymentId
    );
    PaymentResponseDTO generateSecurityDepositPayment(
            GeneratePaymentRequestDTO request);
    
    UpiPaymentRequestResponseDTO generateUpiPaymentRequest(
            Long paymentId);
 // TENANT - Get complete UPI UTR submission history
    List<UpiUtrHistoryResponseDTO> getMyUpiUtrHistory(
            Long paymentId);
 // TENANT - Submit actual UPI UTR
    UpiUtrSubmissionResponseDTO submitUpiUtr(
            Long paymentId,
            SubmitUpiUtrRequestDTO request);
    
 // OWNER - Get submitted UPI payments awaiting verification
    List<OwnerUpiVerificationResponseDTO> getPendingUpiVerifications();

    // OWNER - Confirm UPI payment receipt
    PaymentResponseDTO verifyUpiPayment(
            Long paymentId,
            VerifyUpiPaymentRequestDTO request);
    
    void rejectUpiPayment(
            Long paymentId,
            RejectUpiPaymentRequestDTO request
    );
	
}