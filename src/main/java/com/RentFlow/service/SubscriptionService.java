package com.RentFlow.service;

import java.util.List;

import com.RentFlow.dto.request.RazorpayPaymentVerificationDTO;
import com.RentFlow.dto.request.SubscriptionRequestDTO;
import com.RentFlow.dto.response.RazorpayOrderResponseDTO;
import com.RentFlow.dto.response.SubscriptionDashboardResponseDTO;
import com.RentFlow.dto.response.SubscriptionResponseDTO;

public interface SubscriptionService {

    // Free subscription purchase
    SubscriptionResponseDTO createSubscription(
            Long organizationId,
            SubscriptionRequestDTO request);

    // Subscription retrieval
    SubscriptionResponseDTO getSubscriptionById(Long id);

    SubscriptionResponseDTO getSubscriptionByOrganizationId(
            Long organizationId);

    List<SubscriptionResponseDTO> getAllSubscriptions();

    List<SubscriptionResponseDTO> getSubscriptionsByStatus(
            String status);

    // Subscription updates
    SubscriptionResponseDTO updateSubscription(
            Long id,
            SubscriptionRequestDTO request);

    SubscriptionResponseDTO changeSubscriptionPlan(
            Long organizationId,
            SubscriptionRequestDTO request);

    void cancelSubscription(Long id);

    void activateSubscription(Long id);

    // Subscription dashboard
    SubscriptionDashboardResponseDTO getSubscriptionDashboard(
            Long organizationId);

    // Razorpay paid subscription flow
    RazorpayOrderResponseDTO createRazorpayOrder(
            Long organizationId,
            SubscriptionRequestDTO request);

    SubscriptionResponseDTO verifyRazorpayPayment(
            Long organizationId,
            RazorpayPaymentVerificationDTO request);
}