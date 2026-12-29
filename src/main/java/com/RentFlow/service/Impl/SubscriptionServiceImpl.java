
package com.RentFlow.service.Impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.request.RazorpayPaymentVerificationDTO;
import com.RentFlow.dto.request.SubscriptionRequestDTO;
import com.RentFlow.dto.response.RazorpayOrderResponseDTO;
import com.RentFlow.dto.response.SubscriptionDashboardResponseDTO;
import com.RentFlow.dto.response.SubscriptionResponseDTO;
import com.RentFlow.entity.Organization;
import com.RentFlow.entity.PaymentOrder;
import com.RentFlow.entity.Subscription;
import com.RentFlow.entity.SubscriptionPlan;
import com.RentFlow.enums.PaymentOrderStatus;
import com.RentFlow.enums.SubscriptionStatus;
import com.RentFlow.exception.BadRequestException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.OrganizationRepository;
import com.RentFlow.repository.PaymentOrderRepository;
import com.RentFlow.repository.SubscriptionPlanRepository;
import com.RentFlow.repository.SubscriptionRepository;
import com.RentFlow.service.RazorpayClientService;
import com.RentFlow.service.SubscriptionService;

@Service
@Transactional
public class SubscriptionServiceImpl implements SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionPlanRepository subscriptionPlanRepository;
    private final OrganizationRepository organizationRepository;
    private final PaymentOrderRepository paymentOrderRepository;
    private final RazorpayClientService razorpayClientService;

    public SubscriptionServiceImpl(
            SubscriptionRepository subscriptionRepository,
            SubscriptionPlanRepository subscriptionPlanRepository,
            OrganizationRepository organizationRepository,
            PaymentOrderRepository paymentOrderRepository,
            RazorpayClientService razorpayClientService) {

        this.subscriptionRepository = subscriptionRepository;
        this.subscriptionPlanRepository = subscriptionPlanRepository;
        this.organizationRepository = organizationRepository;
        this.paymentOrderRepository = paymentOrderRepository;
        this.razorpayClientService = razorpayClientService;
    }

    // ---------------------------------------------------------
    // FREE SUBSCRIPTION PURCHASE
    // ---------------------------------------------------------

    @Override
    public SubscriptionResponseDTO createSubscription(
            Long organizationId,
            SubscriptionRequestDTO request) {

        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Organization not found with id: "
                                        + organizationId));

        if (subscriptionRepository.existsByOrganizationId(
                organizationId)) {

            throw new BadRequestException(
                    "Organization already has a subscription. "
                            + "Use the plan-change flow.");
        }

        SubscriptionPlan plan = findPlan(request.getPlanId());

        validateActivePlan(plan);

        if (!isFreePlan(plan)) {
            throw new BadRequestException(
                    "Paid plans require verified payment "
                            + "before activation.");
        }

        Subscription subscription = new Subscription();

        subscription.setOrganization(organization);
        subscription.setPlan(plan);
        subscription.setPrice(getPlanPrice(plan));

        LocalDateTime now = LocalDateTime.now();

        subscription.setStartDate(now);
        subscription.setEndDate(null);
        subscription.setRenewalDate(null);
        subscription.setAutoRenew(false);
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setExternalSubscriptionId(null);
        subscription.setPaymentProvider(null);

        return mapToResponse(
                subscriptionRepository.save(subscription));
    }

    // ---------------------------------------------------------
    // READ SUBSCRIPTIONS
    // ---------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public SubscriptionResponseDTO getSubscriptionById(Long id) {

        Subscription subscription = subscriptionRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Subscription not found with id: " + id));

        return mapToResponse(subscription);
    }

    @Override
    @Transactional(readOnly = true)
    public SubscriptionResponseDTO getSubscriptionByOrganizationId(
            Long organizationId) {

        Subscription subscription = subscriptionRepository
                .findByOrganizationId(organizationId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Subscription not found for organization id: "
                                        + organizationId));

        return mapToResponse(subscription);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubscriptionResponseDTO> getAllSubscriptions() {

        return subscriptionRepository
                .findAllByOrderByIdDesc()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubscriptionResponseDTO> getSubscriptionsByStatus(
            String status) {

        if (status == null || status.trim().isEmpty()) {
            throw new BadRequestException(
                    "Subscription status is required");
        }

        SubscriptionStatus subscriptionStatus;

        try {
            subscriptionStatus = SubscriptionStatus.valueOf(
                    status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException(
                    "Invalid subscription status: " + status);
        }

        return subscriptionRepository
                .findByStatusOrderByIdDesc(subscriptionStatus)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    // ---------------------------------------------------------
    // UPDATE SUBSCRIPTION
    // ---------------------------------------------------------

    @Override
    public SubscriptionResponseDTO updateSubscription(
            Long id,
            SubscriptionRequestDTO request) {

        Subscription subscription = subscriptionRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Subscription not found with id: " + id));

        SubscriptionPlan plan = findPlan(request.getPlanId());

        validateActivePlan(plan);

        if (!isFreePlan(plan)) {
            throw new BadRequestException(
                    "Paid plan changes require verified payment. "
                            + "The subscription has not been changed.");
        }

        applyFreePlan(subscription, plan);

        return mapToResponse(
                subscriptionRepository.save(subscription));
    }

    // ---------------------------------------------------------
    // CHANGE SUBSCRIPTION PLAN
    // ---------------------------------------------------------

    @Override
    public SubscriptionResponseDTO changeSubscriptionPlan(
            Long organizationId,
            SubscriptionRequestDTO request) {

        Subscription subscription = subscriptionRepository
                .findByOrganizationId(organizationId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Subscription not found for organization id: "
                                        + organizationId));

        SubscriptionPlan plan = findPlan(request.getPlanId());

        validateActivePlan(plan);

        if (!isFreePlan(plan)) {
            throw new BadRequestException(
                    "Paid plan changes require the paid-plan "
                            + "payment flow. Your current subscription "
                            + "has not been changed.");
        }

        applyFreePlan(subscription, plan);

        return mapToResponse(
                subscriptionRepository.save(subscription));
    }

    private void applyFreePlan(
            Subscription subscription,
            SubscriptionPlan plan) {

        subscription.setPlan(plan);
        subscription.setPrice(getPlanPrice(plan));
        subscription.setStartDate(LocalDateTime.now());
        subscription.setEndDate(null);
        subscription.setRenewalDate(null);
        subscription.setAutoRenew(false);
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setExternalSubscriptionId(null);
        subscription.setPaymentProvider(null);
    }

    // ---------------------------------------------------------
    // CANCEL SUBSCRIPTION
    // ---------------------------------------------------------

    @Override
    public void cancelSubscription(Long id) {

        Subscription subscription = subscriptionRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Subscription not found with id: " + id));

        subscription.setStatus(SubscriptionStatus.CANCELLED);
        subscription.setAutoRenew(false);
        subscription.setRenewalDate(null);

        subscriptionRepository.save(subscription);
    }

    // ---------------------------------------------------------
    // ACTIVATE SUBSCRIPTION
    // ---------------------------------------------------------

    @Override
    public void activateSubscription(Long id) {

        Subscription subscription = subscriptionRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Subscription not found with id: " + id));

        if (subscription.getPlan() == null) {
            throw new BadRequestException(
                    "Cannot activate a subscription without a plan.");
        }

        if (!isFreePlan(subscription.getPlan())) {
            throw new BadRequestException(
                    "Paid subscriptions can only be activated "
                            + "after payment verification.");
        }

        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setStartDate(LocalDateTime.now());
        subscription.setEndDate(null);
        subscription.setRenewalDate(null);
        subscription.setAutoRenew(false);

        subscriptionRepository.save(subscription);
    }

    // ---------------------------------------------------------
    // SUBSCRIPTION DASHBOARD
    // ---------------------------------------------------------


@Override
@Transactional(readOnly = true)
public SubscriptionDashboardResponseDTO getSubscriptionDashboard(
        Long organizationId) {

    Subscription subscription = subscriptionRepository
            .findByOrganizationId(organizationId)
            .orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Subscription not found for organization id: "
                                    + organizationId));

    SubscriptionPlan originalPlan = subscription.getPlan();

    if (originalPlan == null) {
        throw new BadRequestException(
                "No subscription plan is configured");
    }

    LocalDateTime now = LocalDateTime.now();

    boolean expired =
            subscription.getStatus() == SubscriptionStatus.EXPIRED
            || (subscription.getStatus() == SubscriptionStatus.ACTIVE
                && subscription.getEndDate() != null
                && !subscription.getEndDate().isAfter(now));

    boolean freePlan = isFreePlan(originalPlan);

    boolean usingFreeFallback = expired && !freePlan;

    SubscriptionPlan effectivePlan = originalPlan;

    if (usingFreeFallback) {
        effectivePlan = subscriptionPlanRepository
                .findByName("FREE")
                .filter(plan -> Boolean.TRUE.equals(plan.getActive()))
                .orElseThrow(() ->
                        new BadRequestException(
                                "FREE subscription plan is not configured or active"));
    }

    SubscriptionDashboardResponseDTO response =
            new SubscriptionDashboardResponseDTO();

    // Original subscription details.
    response.setSubscriptionId(subscription.getId());
    response.setOrganizationId(
            subscription.getOrganization().getId());
    response.setOrganizationName(
            subscription.getOrganization().getName());

    response.setPlanId(originalPlan.getId());
    response.setPlanName(originalPlan.getName());
    response.setPrice(subscription.getPrice());

    response.setStatus(
            expired
                    ? SubscriptionStatus.EXPIRED.name()
                    : subscription.getStatus().name());

    response.setStartDate(subscription.getStartDate());
    response.setEndDate(subscription.getEndDate());
    response.setRenewalDate(subscription.getRenewalDate());
    response.setAutoRenew(subscription.getAutoRenew());

    // Effective plan details.
    response.setEffectivePlanId(effectivePlan.getId());
    response.setEffectivePlanName(effectivePlan.getName());

    response.setEffectiveMaxProperties(
            effectivePlan.getMaxProperties());
    response.setEffectiveMaxUnits(
            effectivePlan.getMaxUnits());
    response.setEffectiveMaxTenants(
            effectivePlan.getMaxTenants());
    response.setEffectiveMaxUsers(
            effectivePlan.getMaxUsers());

    response.setUsingFreePlanFallback(usingFreeFallback);

    return response;
}


    // ---------------------------------------------------------
    // RAZORPAY ORDER CREATION
    // ---------------------------------------------------------

    @Override
    @Transactional
    public RazorpayOrderResponseDTO createRazorpayOrder(
            Long organizationId,
            SubscriptionRequestDTO request) {

        if (organizationId == null || request == null
                || request.getPlanId() == null) {
            throw new BadRequestException(
                    "Organization and subscription plan are required");
        }

        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Organization not found with id: " + organizationId));

        SubscriptionPlan plan = subscriptionPlanRepository
                .findById(request.getPlanId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Subscription plan not found with id: "
                                + request.getPlanId()));

        if (!Boolean.TRUE.equals(plan.getActive())) {
            throw new BadRequestException(
                    "Selected subscription plan is inactive");
        }

        if (isFreePlan(plan)
                || plan.getPrice() == null
                || plan.getPrice().signum() <= 0) {
            throw new BadRequestException(
                    "Razorpay checkout is only available for paid plans");
        }

        // Razorpay accepts amounts in paise for INR.
        final long expectedAmountInPaise;

        try {
            expectedAmountInPaise = plan.getPrice()
                    .multiply(new BigDecimal("100"))
                    .longValueExact();
        } catch (ArithmeticException ex) {
            throw new BadRequestException(
                    "Plan price must be a valid INR amount with no fractional paise");
        }

        String receipt = "RF-" + organizationId + "-"
                + System.currentTimeMillis();

        Map<String, Object> razorpayOrder =
                razorpayClientService.createOrder(plan.getPrice(), receipt);

        Object razorpayOrderId = razorpayOrder.get("id");
        Object razorpayAmount = razorpayOrder.get("amount");
        Object razorpayCurrency = razorpayOrder.get("currency");

        if (razorpayOrderId == null
                || razorpayAmount == null
                || razorpayCurrency == null) {
            throw new IllegalStateException(
                    "Razorpay returned an incomplete order response");
        }

        long returnedAmount;

        try {
            returnedAmount = ((Number) razorpayAmount).longValue();
        } catch (ClassCastException ex) {
            throw new IllegalStateException(
                    "Razorpay returned an invalid order amount", ex);
        }

        if (returnedAmount != expectedAmountInPaise
                || !"INR".equals(String.valueOf(razorpayCurrency))) {
            throw new IllegalStateException(
                    "Razorpay order amount or currency does not match the plan");
        }

        PaymentOrder paymentOrder = new PaymentOrder();

        paymentOrder.setOrganization(organization);
        paymentOrder.setPlan(plan);

        // NEW: Preserve the owner who initiated this purchase.
        paymentOrder.setPurchaser(organization.getOwner());

        paymentOrder.setRazorpayOrderId(String.valueOf(razorpayOrderId));
        paymentOrder.setAmount(plan.getPrice());
        paymentOrder.setCurrency("INR");
        paymentOrder.setStatus(PaymentOrderStatus.CREATED);

        // createdAt is automatically populated by PaymentOrder.@PrePersist.
        paymentOrderRepository.save(paymentOrder);

        return new RazorpayOrderResponseDTO(
                razorpayClientService.getKeyId(),
                String.valueOf(razorpayOrderId),
                returnedAmount,
                "INR",
                plan.getName(),
                plan.getPrice());
    }

    // ---------------------------------------------------------
    // RAZORPAY PAYMENT VERIFICATION
    // ---------------------------------------------------------

    @Override
    @Transactional
    public SubscriptionResponseDTO verifyRazorpayPayment(
            Long organizationId,
            RazorpayPaymentVerificationDTO request) {

        if (organizationId == null || request == null
                || request.getRazorpayOrderId() == null
                || request.getRazorpayOrderId().trim().isEmpty()
                || request.getRazorpayPaymentId() == null
                || request.getRazorpayPaymentId().trim().isEmpty()
                || request.getRazorpaySignature() == null
                || request.getRazorpaySignature().trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Order ID, payment ID, and signature are required");
        }

        String orderId = request.getRazorpayOrderId().trim();
        String paymentId = request.getRazorpayPaymentId().trim();
        String signature = request.getRazorpaySignature().trim();

        // Lock the organization first to serialize verification attempts
        // for different orders belonging to the same organization.
        Organization organization = organizationRepository
                .findByIdForUpdate(organizationId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Organization not found"));

        PaymentOrder order = paymentOrderRepository
                .findByRazorpayOrderIdForUpdate(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Payment order not found"));

        if (order.getOrganization() == null
                || !organizationId.equals(order.getOrganization().getId())) {
            throw new IllegalArgumentException(
                    "Payment order does not belong to this organization");
        }

        if (order.getStatus() != PaymentOrderStatus.CREATED) {
            throw new IllegalArgumentException(
                    "Payment order has already been processed");
        }

        if (order.getPlan() == null
                || order.getAmount() == null
                || order.getAmount().signum() <= 0
                || !"INR".equals(order.getCurrency())) {
            throw new IllegalArgumentException(
                    "Saved payment order has invalid details");
        }

        if (!razorpayClientService.verifySignature(
                orderId, paymentId, signature)) {
            throw new IllegalArgumentException(
                    "Invalid Razorpay payment signature");
        }

        if (paymentOrderRepository.existsByRazorpayPaymentId(paymentId)) {
            throw new IllegalArgumentException(
                    "This payment has already been used");
        }

        Map<String, Object> payment =
                razorpayClientService.fetchPayment(paymentId);

        if (!orderId.equals(String.valueOf(payment.get("order_id")))) {
            throw new IllegalArgumentException(
                    "Payment does not match the order");
        }

        if (!"captured".equals(payment.get("status"))) {
            throw new IllegalArgumentException(
                    "Payment has not been captured");
        }

        if (!"INR".equals(payment.get("currency"))) {
            throw new IllegalArgumentException(
                    "Payment currency does not match INR");
        }

        Object amountObject = payment.get("amount");

        if (!(amountObject instanceof Number)) {
            throw new IllegalArgumentException(
                    "Invalid payment amount returned by Razorpay");
        }

        long expectedAmount = order.getAmount()
                .multiply(new BigDecimal("100"))
                .longValueExact();

        long paidAmount = ((Number) amountObject).longValue();

        if (expectedAmount != paidAmount) {
            throw new IllegalArgumentException(
                    "Payment amount does not match the saved order");
        }

        if (!Boolean.TRUE.equals(order.getPlan().getActive())) {
            throw new IllegalArgumentException(
                    "The selected plan is no longer active");
        }

        Subscription subscription = subscriptionRepository
                .findByOrganizationId(organizationId)
                .orElse(null);

        if (subscription == null) {
            subscription = new Subscription();
            subscription.setOrganization(organization);
        }

        LocalDateTime startDate = LocalDateTime.now();

        subscription.setPlan(order.getPlan());
        subscription.setPrice(order.getAmount());
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setStartDate(startDate);
        subscription.setEndDate(
                calculateEndDate(startDate, order.getPlan()));
        subscription.setRenewalDate(
                calculateRenewalDate(startDate, order.getPlan()));
        subscription.setAutoRenew(false);
        subscription.setExternalSubscriptionId(paymentId);
        subscription.setPaymentProvider("RAZORPAY");

        Subscription savedSubscription =
                subscriptionRepository.save(subscription);

        order.setRazorpayPaymentId(paymentId);
        order.setStatus(PaymentOrderStatus.PAID);

        // NEW: Record when Razorpay payment was successfully verified.
        order.setPaidAt(LocalDateTime.now());

        paymentOrderRepository.save(order);

        return mapToResponse(savedSubscription);
    }

    // ---------------------------------------------------------
    // DATE CALCULATION
    // ---------------------------------------------------------

    private LocalDateTime calculateEndDate(
            LocalDateTime startDate,
            SubscriptionPlan plan) {

        if (plan.getBillingCycle() == null) {
            return startDate.plusYears(1);
        }

        switch (plan.getBillingCycle()) {
            case MONTHLY:
                return startDate.plusMonths(1);

            case YEARLY:
                return startDate.plusYears(1);

            default:
                return startDate.plusYears(1);
        }
    }

    private LocalDate calculateRenewalDate(
            LocalDateTime startDate,
            SubscriptionPlan plan) {

        if (plan.getBillingCycle() == null) {
            return startDate.toLocalDate().plusYears(1);
        }

        switch (plan.getBillingCycle()) {
            case MONTHLY:
                return startDate.toLocalDate().plusMonths(1);

            case YEARLY:
                return startDate.toLocalDate().plusYears(1);

            default:
                return startDate.toLocalDate().plusYears(1);
        }
    }

    // ---------------------------------------------------------
    // COMMON VALIDATION HELPERS
    // ---------------------------------------------------------

    private SubscriptionPlan findPlan(Long planId) {

        if (planId == null) {
            throw new BadRequestException(
                    "Subscription plan ID is required.");
        }

        return subscriptionPlanRepository
                .findById(planId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Subscription plan not found with id: "
                                        + planId));
    }

    private void validateActivePlan(SubscriptionPlan plan) {

        if (!Boolean.TRUE.equals(plan.getActive())) {
            throw new BadRequestException(
                    "Selected subscription plan is inactive.");
        }
    }

    private boolean isFreePlan(SubscriptionPlan plan) {
        return plan.getName() != null
                && "FREE".equalsIgnoreCase(plan.getName().trim());
    }

    private BigDecimal getPlanPrice(SubscriptionPlan plan) {

        return plan.getPrice() != null
                ? plan.getPrice()
                : BigDecimal.ZERO;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    // ---------------------------------------------------------
    // ENTITY TO RESPONSE DTO
    // ---------------------------------------------------------

    private SubscriptionResponseDTO mapToResponse(
            Subscription subscription) {

        SubscriptionResponseDTO response =
                new SubscriptionResponseDTO();

        response.setId(subscription.getId());

        if (subscription.getOrganization() != null) {
            response.setOrganizationId(
                    subscription.getOrganization().getId());

            response.setOrganizationName(
                    subscription.getOrganization().getName());
        }

        if (subscription.getPlan() != null) {
            response.setPlanId(
                    subscription.getPlan().getId());

            response.setPlanName(
                    subscription.getPlan().getName());
        }

        response.setPrice(subscription.getPrice());
        response.setStatus(subscription.getStatus());
        response.setStartDate(subscription.getStartDate());
        response.setEndDate(subscription.getEndDate());
        response.setRenewalDate(subscription.getRenewalDate());
        response.setAutoRenew(subscription.getAutoRenew());

        response.setExternalSubscriptionId(
                subscription.getExternalSubscriptionId());

        response.setPaymentProvider(
                subscription.getPaymentProvider());

        response.setCreatedAt(subscription.getCreatedAt());
        response.setUpdatedAt(subscription.getUpdatedAt());

        return response;
    }
}
