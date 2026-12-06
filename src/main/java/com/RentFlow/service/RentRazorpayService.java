
package com.RentFlow.service;

import java.math.BigDecimal;
import java.util.Map;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.request.RazorpayPaymentVerificationDTO;
import com.RentFlow.dto.response.PaymentResponseDTO;
import com.RentFlow.dto.response.RentRazorpayOrderResponseDTO;
import com.RentFlow.entity.Payment;
import com.RentFlow.entity.RentPaymentOrder;
import com.RentFlow.entity.Tenant;
import com.RentFlow.enums.PaymentOrderStatus;
import com.RentFlow.enums.PaymentStatus;
import com.RentFlow.enums.PaymentType;
import com.RentFlow.exception.BadRequestException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.PaymentRepository;
import com.RentFlow.repository.RentPaymentOrderRepository;
import com.RentFlow.repository.TenantRepository;

@Service
public class RentRazorpayService {

    private final PaymentRepository paymentRepository;
    private final TenantRepository tenantRepository;
    private final RentPaymentOrderRepository orderRepository;
    private final RazorpayClientService razorpayClientService;
    private final PaymentService paymentService;

    public RentRazorpayService(
            PaymentRepository paymentRepository,
            TenantRepository tenantRepository,
            RentPaymentOrderRepository orderRepository,
            RazorpayClientService razorpayClientService,
            PaymentService paymentService) {

        this.paymentRepository = paymentRepository;
        this.tenantRepository = tenantRepository;
        this.orderRepository = orderRepository;
        this.razorpayClientService = razorpayClientService;
        this.paymentService = paymentService;
    }

    @Transactional
    public RentRazorpayOrderResponseDTO createOrder(Long paymentId) {

        Tenant tenant = getCurrentTenant();

        Payment payment = paymentRepository
                .findByIdAndLeaseTenant(paymentId, tenant)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Payment not found"));

        validatePayableType(payment);

        if (payment.getStatus() != PaymentStatus.PENDING
                && payment.getStatus() != PaymentStatus.OVERDUE) {
            throw new BadRequestException(
                    "Only pending or overdue payments can be paid online");
        }

        if (payment.getAmount() == null
                || payment.getAmount().signum() <= 0) {
            throw new BadRequestException(
                    "Payment amount must be greater than zero");
        }

        String receipt = "RF-" + payment.getId()
                + "-" + System.currentTimeMillis();

        Map<String, Object> gatewayOrder =
                razorpayClientService.createOrder(
                        payment.getAmount(),
                        receipt);

        String orderId = String.valueOf(gatewayOrder.get("id"));

        long amountInPaise =
                ((Number) gatewayOrder.get("amount")).longValue();

        RentPaymentOrder order = new RentPaymentOrder();
        order.setPayment(payment);
        order.setRazorpayOrderId(orderId);
        order.setAmount(payment.getAmount());
        order.setCurrency("INR");
        order.setStatus(PaymentOrderStatus.CREATED);

        orderRepository.save(order);

        String description;

        if (payment.getPaymentType() == PaymentType.SECURITY_DEPOSIT) {
            description = "Security deposit payment #" + payment.getId();
        } else if (payment.getPaymentType() == PaymentType.MAINTENANCE) {
            description = "Maintenance payment #" + payment.getId();
        } else {
            description = "Rent payment #" + payment.getId();
        }

        return new RentRazorpayOrderResponseDTO(
                razorpayClientService.getKeyId(),
                orderId,
                amountInPaise,
                "INR",
                payment.getId(),
                description);
    }

    @Transactional
    public PaymentResponseDTO verifyPayment(
            RazorpayPaymentVerificationDTO request) {

        if (request == null
                || isBlank(request.getRazorpayOrderId())
                || isBlank(request.getRazorpayPaymentId())
                || isBlank(request.getRazorpaySignature())) {
            throw new BadRequestException(
                    "Razorpay verification details are required");
        }

        String orderId = request.getRazorpayOrderId().trim();
        String gatewayPaymentId =
                request.getRazorpayPaymentId().trim();
        String signature = request.getRazorpaySignature().trim();

        if (!razorpayClientService.verifySignature(
                orderId, gatewayPaymentId, signature)) {
            throw new BadRequestException(
                    "Razorpay payment signature is invalid");
        }

        RentPaymentOrder order = orderRepository
                .findByRazorpayOrderIdForUpdate(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Payment order not found"));

        Tenant tenant = getCurrentTenant();

        Payment payment = paymentRepository
                .findByIdAndLeaseTenant(
                        order.getPayment().getId(), tenant)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Payment not found"));

        validatePayableType(payment);

        if (order.getStatus() == PaymentOrderStatus.PAID) {
            if (gatewayPaymentId.equals(order.getRazorpayPaymentId())) {
                return paymentService.getMyPaymentById(payment.getId());
            }

            throw new BadRequestException(
                    "This order was already paid using another transaction");
        }

        if (order.getStatus() != PaymentOrderStatus.CREATED) {
            throw new BadRequestException(
                    "This payment order is no longer payable");
        }

        if (payment.getStatus() == PaymentStatus.PAID) {
            throw new BadRequestException(
                    "This payment has already been marked as paid");
        }

        if (orderRepository.existsByRazorpayPaymentId(gatewayPaymentId)) {
            throw new BadRequestException(
                    "This Razorpay transaction has already been used");
        }

        Map<String, Object> gatewayPayment =
                razorpayClientService.fetchPayment(gatewayPaymentId);

        if (!orderId.equals(
                String.valueOf(gatewayPayment.get("order_id")))) {
            throw new BadRequestException(
                    "Razorpay payment does not belong to this order");
        }

        if (!"captured".equalsIgnoreCase(
                String.valueOf(gatewayPayment.get("status")))) {
            throw new BadRequestException(
                    "Razorpay has not captured this payment");
        }

        if (!"INR".equalsIgnoreCase(
                String.valueOf(gatewayPayment.get("currency")))) {
            throw new BadRequestException(
                    "Payment currency must be INR");
        }

        Object gatewayAmountObject = gatewayPayment.get("amount");

        if (!(gatewayAmountObject instanceof Number)) {
            throw new BadRequestException(
                    "Razorpay returned an invalid payment amount");
        }

        long actualAmount =
                ((Number) gatewayAmountObject).longValue();

        long expectedAmount = order.getAmount()
                .multiply(new BigDecimal("100"))
                .longValueExact();

        if (actualAmount != expectedAmount) {
            throw new BadRequestException(
                    "Razorpay amount does not match the payment amount");
        }

        PaymentResponseDTO confirmed =
                paymentService.confirmVerifiedOnlinePayment(
                        payment.getId(), gatewayPaymentId);

        order.setRazorpayPaymentId(gatewayPaymentId);
        order.setStatus(PaymentOrderStatus.PAID);
        orderRepository.save(order);

        return confirmed;
    }

    private void validatePayableType(Payment payment) {

        PaymentType type = payment.getPaymentType();

        if (type != PaymentType.RENT
                && type != PaymentType.SECURITY_DEPOSIT
                && type != PaymentType.MAINTENANCE) {
            throw new BadRequestException(
                    "Online payment is not supported for this payment type");
        }
    }

    private Tenant getCurrentTenant() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || "anonymousUser".equals(authentication.getName())) {
            throw new AccessDeniedException(
                    "You must be logged in to make a payment");
        }

        return tenantRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Only tenants can make these payments"));
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
