package com.RentFlow.controller;

import javax.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.RentFlow.dto.request.RazorpayPaymentVerificationDTO;
import com.RentFlow.dto.request.SubscriptionRequestDTO;
import com.RentFlow.dto.response.OrganizationResponseDTO;
import com.RentFlow.dto.response.RazorpayOrderResponseDTO;
import com.RentFlow.dto.response.SubscriptionDashboardResponseDTO;
import com.RentFlow.dto.response.SubscriptionResponseDTO;
import com.RentFlow.response.ApiResponse;
import com.RentFlow.service.OrganizationService;
import com.RentFlow.service.SubscriptionService;

@RestController
@RequestMapping("/api/organization/subscription")
public class OwnerSubscriptionController {

    private final OrganizationService organizationService;
    private final SubscriptionService subscriptionService;

    public OwnerSubscriptionController(
            OrganizationService organizationService,
            SubscriptionService subscriptionService) {

        this.organizationService = organizationService;
        this.subscriptionService = subscriptionService;
    }

    /**
     * Get the authenticated owner's subscription dashboard.
     */
    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<SubscriptionDashboardResponseDTO>>
            getMySubscriptionDashboard() {

        OrganizationResponseDTO organization =
                organizationService.getMyOrganization();

        SubscriptionDashboardResponseDTO dashboard =
                subscriptionService.getSubscriptionDashboard(
                        organization.getId());

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Subscription dashboard fetched successfully",
                        dashboard));
    }

    /**
     * Purchase a FREE plan.
     * Paid plans are rejected by the service.
     */
    @PostMapping("/purchase")
    public ResponseEntity<ApiResponse<SubscriptionResponseDTO>>
            purchaseSubscription(
                    @Valid @RequestBody
                    SubscriptionRequestDTO request) {

        OrganizationResponseDTO organization =
                organizationService.getMyOrganization();

        SubscriptionResponseDTO subscription =
                subscriptionService.createSubscription(
                        organization.getId(),
                        request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Free subscription activated successfully",
                        subscription));
    }

    /**
     * Change to an eligible FREE plan.
     * Paid changes must use a payment flow.
     */
    @PostMapping("/change-plan")
    public ResponseEntity<ApiResponse<SubscriptionResponseDTO>>
            changePlan(
                    @Valid @RequestBody
                    SubscriptionRequestDTO request) {

        OrganizationResponseDTO organization =
                organizationService.getMyOrganization();

        SubscriptionResponseDTO subscription =
                subscriptionService.changeSubscriptionPlan(
                        organization.getId(),
                        request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Subscription plan changed successfully",
                        subscription));
    }

    /**
     * Create a Razorpay order for a PAID plan.
     */
    @PostMapping("/razorpay/order")
    public ResponseEntity<ApiResponse<RazorpayOrderResponseDTO>>
            createRazorpayOrder(
                    @Valid @RequestBody
                    SubscriptionRequestDTO request) {

        OrganizationResponseDTO organization =
                organizationService.getMyOrganization();

        RazorpayOrderResponseDTO order =
                subscriptionService.createRazorpayOrder(
                        organization.getId(),
                        request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Razorpay order created successfully",
                        order));
    }

    /**
     * Verify a Razorpay payment and activate the paid plan.
     */
    @PostMapping("/razorpay/verify")
    public ResponseEntity<ApiResponse<SubscriptionResponseDTO>>
            verifyRazorpayPayment(
                    @Valid @RequestBody
                    RazorpayPaymentVerificationDTO request) {

        OrganizationResponseDTO organization =
                organizationService.getMyOrganization();

        SubscriptionResponseDTO subscription =
                subscriptionService.verifyRazorpayPayment(
                        organization.getId(),
                        request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Payment verified and subscription activated",
                        subscription));
    }
}