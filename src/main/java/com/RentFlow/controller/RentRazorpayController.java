package com.RentFlow.controller;

import javax.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.RentFlow.dto.request.RazorpayPaymentVerificationDTO;
import com.RentFlow.dto.response.PaymentResponseDTO;
import com.RentFlow.dto.response.RentRazorpayOrderResponseDTO;
import com.RentFlow.response.ApiResponse;
import com.RentFlow.service.RentRazorpayService;

@RestController
@RequestMapping("/api/payments/my")
public class RentRazorpayController {

    private final RentRazorpayService rentRazorpayService;

    public RentRazorpayController(
            RentRazorpayService rentRazorpayService) {
        this.rentRazorpayService = rentRazorpayService;
    }

    @PostMapping("/{paymentId}/razorpay/order")
    public ResponseEntity<ApiResponse<RentRazorpayOrderResponseDTO>>
            createOrder(@PathVariable Long paymentId) {

        RentRazorpayOrderResponseDTO result =
                rentRazorpayService.createOrder(paymentId);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Payment order created",
                        result));
    }

    @PostMapping("/razorpay/verify")
    public ResponseEntity<ApiResponse<PaymentResponseDTO>>
            verifyPayment(
                    @Valid
                    @RequestBody
                    RazorpayPaymentVerificationDTO request) {

        PaymentResponseDTO result =
                rentRazorpayService.verifyPayment(request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Payment verified successfully",
                        result));
    }
}