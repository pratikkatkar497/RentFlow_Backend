package com.RentFlow.service.Impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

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
import com.RentFlow.entity.Lease;
import com.RentFlow.entity.OrganizationPaymentSetting;
import com.RentFlow.entity.Payment;
import com.RentFlow.entity.Property;
import com.RentFlow.entity.Tenant;
import com.RentFlow.entity.Unit;
import com.RentFlow.entity.UnitOwnership;
import com.RentFlow.entity.UpiPaymentRequest;
import com.RentFlow.entity.UpiUtrSubmission;
import com.RentFlow.entity.User;
import com.RentFlow.enums.LeaseStatus;
import com.RentFlow.enums.NotificationType;
import com.RentFlow.enums.PaymentMethod;
import com.RentFlow.enums.PaymentStatus;
import com.RentFlow.enums.PaymentType;
import com.RentFlow.enums.UnitOwnershipStatus;
import com.RentFlow.exception.AccessDeniedException;
import com.RentFlow.exception.BadRequestException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.LeaseRepository;
import com.RentFlow.repository.OrganizationPaymentSettingRepository;
import com.RentFlow.repository.PaymentRepository;
import com.RentFlow.repository.TenantRepository;
import com.RentFlow.repository.UnitOwnershipRepository;
import com.RentFlow.repository.UpiPaymentRequestRepository;
import com.RentFlow.repository.UpiUtrSubmissionRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.PaymentService;
import com.RentFlow.service.SubscriptionAccessScope;
import com.RentFlow.specification.PaymentSpecification;

@Service
@Transactional
public class PaymentServiceImpl
        implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final LeaseRepository leaseRepository;
    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final UnitOwnershipRepository unitOwnershipRepository;
    private final ModelMapper modelMapper;
    private final NotificationOutboxService notificationOutboxService;
    private final PaymentCreationPersistenceService
    paymentCreationPersistenceService;
    private final OrganizationPaymentSettingRepository
            organizationPaymentSettingRepository;
    private final UpiPaymentRequestRepository
            upiPaymentRequestRepository;
    private final UpiQrCodeService upiQrCodeService;
    private final SubscriptionAccessScopeService subscriptionAccessScopeService;
    private static final Logger log =
            LoggerFactory.getLogger(PaymentServiceImpl.class);
    private static final Logger logger =
            LoggerFactory.getLogger(PaymentServiceImpl.class);
    private final UpiUtrSubmissionRepository upiUtrSubmissionRepository;

    public PaymentServiceImpl(
            PaymentRepository paymentRepository,
            LeaseRepository leaseRepository,
            TenantRepository tenantRepository,
            UserRepository userRepository,
            UnitOwnershipRepository unitOwnershipRepository,
            ModelMapper modelMapper,
            NotificationOutboxService notificationOutboxService,
            PaymentCreationPersistenceService paymentCreationPersistenceService,
            OrganizationPaymentSettingRepository organizationPaymentSettingRepository,
            UpiPaymentRequestRepository upiPaymentRequestRepository,
            UpiQrCodeService upiQrCodeService,
            SubscriptionAccessScopeService subscriptionAccessScopeService,
            UpiUtrSubmissionRepository upiUtrSubmissionRepository) {

        this.paymentRepository = paymentRepository;
        this.leaseRepository = leaseRepository;
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.unitOwnershipRepository = unitOwnershipRepository;
        this.modelMapper = modelMapper;
        this.notificationOutboxService = notificationOutboxService;
        this.paymentCreationPersistenceService =
                paymentCreationPersistenceService;
        this.organizationPaymentSettingRepository =
                organizationPaymentSettingRepository;
        this.upiPaymentRequestRepository =
                upiPaymentRequestRepository;
        this.upiQrCodeService = upiQrCodeService;
        this.subscriptionAccessScopeService = subscriptionAccessScopeService;
        this.upiUtrSubmissionRepository = upiUtrSubmissionRepository;
    }

    // =========================================================
    // CURRENT USER
    // =========================================================

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "User is not authenticated");
        }

        String email =
                authentication.getName();

        return userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"));
    }

    // =========================================================
    // TENANT USER
    // =========================================================

    private User getTenantUser(
            Tenant tenant) {

        return userRepository
                .findByEmail(tenant.getEmail())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Tenant user not found"));
    }

    
    private void runAfterCommit(
            Long paymentId,
            String notificationName,
            Runnable notificationAction) {

        if (!TransactionSynchronizationManager
                .isSynchronizationActive()) {

            // There is no active transaction to wait for.
            try {
                notificationAction.run();
            } catch (RuntimeException ex) {
                log.error(
                        "Payment notification failed. paymentId={}, type={}",
                        paymentId,
                        notificationName,
                        ex
                );
            }

            return;
        }

        TransactionSynchronizationManager
                .registerSynchronization(
                        new TransactionSynchronization() {

            @Override
            public void afterCommit() {

                try {
                    notificationAction.run();
                } catch (RuntimeException ex) {
                    log.error(
                            "Payment notification failed after commit. "
                                    + "paymentId={}, type={}",
                            paymentId,
                            notificationName,
                            ex
                    );
                }
            }
        });
    }
    
    @Override
    public PaymentResponseDTO confirmVerifiedOnlinePayment(
            Long paymentId,
            String gatewayPaymentId) {

        User currentUser = getCurrentUser();
        validateTenantPaymentFeatureAccess(currentUser);

        Tenant tenant = tenantRepository
                .findByEmail(currentUser.getEmail())
                .orElseThrow(() -> new AccessDeniedException(
                        "Only a tenant can complete an online payment"));

        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Payment not found"));

        if (payment.getLease() == null
                || payment.getLease().getTenant() == null
                || !payment.getLease().getTenant().getId()
                        .equals(tenant.getId())) {
            throw new AccessDeniedException(
                    "You cannot pay another tenant's payment");
        }

        PaymentType type = payment.getPaymentType();

        if (type != PaymentType.RENT
                && type != PaymentType.SECURITY_DEPOSIT
                && type != PaymentType.MAINTENANCE)  {
            throw new BadRequestException(
                    "Online payment is not supported for this payment type");
        }

        if (payment.getStatus() == PaymentStatus.PAID) {
            if (gatewayPaymentId != null
                    && gatewayPaymentId.equals(
                            payment.getTransactionReference())) {
                return convertToResponse(payment);
            }

            throw new BadRequestException(
                    "Payment is already marked as PAID");
        }

        if (payment.getStatus() != PaymentStatus.PENDING
                && payment.getStatus() != PaymentStatus.OVERDUE) {
            throw new BadRequestException(
                    "Only pending or overdue payments can be paid online");
        }

        if (gatewayPaymentId == null
                || gatewayPaymentId.trim().isEmpty()) {
            throw new BadRequestException(
                    "Verified Razorpay payment ID is required");
        }

        String transactionId = gatewayPaymentId.trim();

        OptionalPaymentReferenceCheck(paymentId, transactionId);

        LocalDate paymentDate = LocalDate.now();

        validatePaymentDates(
                payment.getLease(),
                payment.getDueDate(),
                paymentDate,
                true);

        payment.setPaymentDate(paymentDate);
        payment.setPaymentMethod(PaymentMethod.ONLINE);
        payment.setTransactionReference(transactionId);
        payment.setStatus(PaymentStatus.PAID);

        Payment updatedPayment;

        try {
            updatedPayment = paymentRepository.saveAndFlush(payment);
        } catch (DataIntegrityViolationException ex) {
            throw new BadRequestException(
                    "This gateway transaction has already been recorded");
        }

        runAfterCommit(
                updatedPayment.getId(),
                "PAYMENT_RECEIVED",
                () -> notifyPaymentReceived(updatedPayment));

        return convertToResponse(updatedPayment);
    }
    
    // =========================================================
    // TENANT - GENERATE OR RETRIEVE UPI PAYMENT REQUEST
    // =========================================================

    @Override
    public UpiPaymentRequestResponseDTO generateUpiPaymentRequest(
            Long paymentId) {

        User currentUser = getCurrentUser();
        validateTenantPaymentFeatureAccess(currentUser);

        Tenant tenant = tenantRepository
                .findByEmail(currentUser.getEmail())
                .orElseThrow(() -> new AccessDeniedException(
                        "Only a tenant can generate a UPI payment request"));

        // Lock the payment so concurrent requests cannot create duplicate
        // UPI request records for the same payment.
        Payment payment = paymentRepository
                .findByIdForUpdate(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found"));

        if (payment.getLease() == null
                || payment.getLease().getTenant() == null
                || !payment.getLease().getTenant().getId()
                        .equals(tenant.getId())) {
            throw new AccessDeniedException(
                    "You cannot generate a UPI request for another tenant's payment");
        }

        if (payment.getStatus() != PaymentStatus.PENDING
                && payment.getStatus() != PaymentStatus.OVERDUE) {
            throw new BadRequestException(
                    "UPI payment is available only for pending or overdue payments");
        }

        if (payment.getAmount() == null
                || payment.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Invalid payment amount");
        }

        // Reuse the same request/reference if the tenant asks again.
        Optional<UpiPaymentRequest> existingRequest =
                upiPaymentRequestRepository.findByPayment(payment);

        if (existingRequest.isPresent()) {
            return buildUpiPaymentResponse(existingRequest.get());
        }

        Unit unit = payment.getLease().getUnit();
        if (unit == null) {
            throw new ResourceNotFoundException(
                    "Unit associated with payment not found");
        }

        // UnitOwnership is authoritative. Never resolve the payee through
        // Property.owner because units can be managed by different orgs.
        UnitOwnership ownership = unitOwnershipRepository
                .findByUnitAndStatus(unit, UnitOwnershipStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Active unit ownership not found"));

        if (ownership.getOrganization() == null
                || ownership.getOrganization().getId() == null) {
            throw new BadRequestException(
                    "Active unit ownership has no organization configured");
        }

        OrganizationPaymentSetting settings =
                organizationPaymentSettingRepository
                        .findByOrganizationId(
                                ownership.getOrganization().getId())
                        .orElseThrow(() -> new BadRequestException(
                                "Owner has not configured UPI payment settings"));

        if (!settings.isEnabled()) {
            throw new BadRequestException(
                    "UPI payments are currently disabled by the owner");
        }

        if (settings.getUpiId() == null
                || settings.getUpiId().trim().isEmpty()
                || settings.getPayeeName() == null
                || settings.getPayeeName().trim().isEmpty()) {
            throw new BadRequestException(
                    "Owner UPI payment settings are incomplete");
        }

        // This is a generated payment-request reference, not a UTR.
        String reference = "RFUPI" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 20)
                .toUpperCase();

        UpiPaymentRequest request = new UpiPaymentRequest();
        request.setPayment(payment);
        request.setTransactionReference(reference);
        request.setAmount(payment.getAmount());
        request.setPayeeName(settings.getPayeeName().trim());
        request.setUpiId(settings.getUpiId().trim());

        // The payment row lock serializes requests for this payment;
        // the unique payment_id constraint is an additional database guard.
        UpiPaymentRequest savedRequest =
                upiPaymentRequestRepository.saveAndFlush(request);

        return buildUpiPaymentResponse(savedRequest);
    }

    private UpiPaymentRequestResponseDTO buildUpiPaymentResponse(
            UpiPaymentRequest request) {

        String amount = request.getAmount()
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString();

        String upiPaymentLink = "upi://pay"
                + "?pa=" + URLEncoder.encode(
                        request.getUpiId(), StandardCharsets.UTF_8)
                + "&pn=" + URLEncoder.encode(
                        request.getPayeeName(), StandardCharsets.UTF_8)
                + "&tr=" + URLEncoder.encode(
                        request.getTransactionReference(), StandardCharsets.UTF_8)
                + "&am=" + amount
                + "&cu=INR"
                + "&tn=" + URLEncoder.encode(
                        "RentFlow payment " + request.getPayment().getId(),
                        StandardCharsets.UTF_8);

        UpiPaymentRequestResponseDTO response =
                new UpiPaymentRequestResponseDTO();
        response.setPaymentId(request.getPayment().getId());
        response.setAmount(request.getAmount());
        response.setPayeeName(request.getPayeeName());
        response.setUpiId(request.getUpiId());
        response.setTransactionReference(request.getTransactionReference());
        response.setUpiPaymentLink(upiPaymentLink);
        response.setQrCodeBase64(
                upiQrCodeService.generateQrCodeBase64(upiPaymentLink));

        return response;
    }

    // =========================================================
    // LEASE PROPERTY
    // =========================================================

    private Property getLeaseProperty(
            Lease lease) {

        if (lease == null ||
                lease.getUnit() == null ||
                lease.getUnit().getProperty() == null) {

            throw new ResourceNotFoundException(
                    "Property associated with lease not found");
        }

        return lease.getUnit().getProperty();
    }

    // =========================================================
    // VALIDATE PAYMENT ACCESS
    // =========================================================
    //
    // IMPORTANT:
    //
    // Property.owner is NOT used here.
    //
    // Security boundary:
    //
    // Current User
    //      ↓
    // ACTIVE UnitOwnership
    //      ↓
    // Unit
    //      ↓
    // Lease
    //      ↓
    // Payment
    //
    // =========================================================

    /**
     * Owner payment activity is a paid-plan feature. An owner whose paid
     * subscription has expired must not access payment records or payment
     * management APIs, even when a payment ID is known directly. Tenant
     * payment flows are intentionally not routed through this check.
     */
    private void validateOwnerPaymentFeatureAccess(User currentUser) {

        if (currentUser == null
                || currentUser.getOrganization() == null
                || currentUser.getOrganization().getId() == null) {
            throw new AccessDeniedException(
                    "User is not associated with an organization");
        }

        SubscriptionAccessScope scope =
                subscriptionAccessScopeService.getAccessScope(
                        currentUser.getOrganization().getId());

        if (scope != null && scope.isRestricted()) {
            throw new AccessDeniedException(
                    "Payment features are unavailable on the current FREE plan. "
                            + "Renew or upgrade your subscription to access payment activity.");
        }
    }

    /**
     * Tenant payment features follow the subscription of the tenant's own
     * organization. This blocks tenants belonging to an organization whose
     * paid subscription has expired, without affecting tenants in other
     * organizations or organizations that are on the normal FREE plan.
     */
    /**
     * Tenant payment access is controlled by the organization
     * actively managing the tenant's assigned unit.
     *
     * UnitOwnership is authoritative. Do not rely on the
     * tenant user's organization or Property.owner.
     */
    private void validateTenantPaymentFeatureAccess(User currentUser) {

        if (currentUser == null) {
            throw new AccessDeniedException(
                    "User is not authenticated");
        }

        Tenant tenant = tenantRepository
                .findByUser(currentUser)
                .orElseThrow(() -> new AccessDeniedException(
                        "Tenant profile could not be found"));

        Unit tenantUnit = tenant.getUnit();

        if (tenantUnit == null || tenantUnit.getId() == null) {
            throw new AccessDeniedException(
                    "Tenant is not assigned to a valid unit");
        }

        Property unitProperty = tenantUnit.getProperty();

        if (unitProperty == null || unitProperty.getId() == null) {
            throw new AccessDeniedException(
                    "Tenant unit is not associated with a valid property");
        }

        if (tenant.getProperty() == null
                || tenant.getProperty().getId() == null
                || !tenant.getProperty().getId().equals(
                        unitProperty.getId())) {
            throw new AccessDeniedException(
                    "Tenant property and assigned unit do not match");
        }

        UnitOwnership ownership = unitOwnershipRepository
                .findByUnitAndStatus(
                        tenantUnit,
                        UnitOwnershipStatus.ACTIVE)
                .orElseThrow(() -> new AccessDeniedException(
                        "No active organization manages the tenant's unit"));

        if (ownership.getOrganization() == null
                || ownership.getOrganization().getId() == null
                || ownership.getUnit() == null
                || !ownership.getUnit().getId().equals(
                        tenantUnit.getId())) {
            throw new AccessDeniedException(
                    "Invalid active unit ownership configuration");
        }

        Long managingOrganizationId =
                ownership.getOrganization().getId();

        SubscriptionAccessScope scope =
                subscriptionAccessScopeService.getAccessScope(
                        managingOrganizationId);

        if (scope != null && scope.isRestricted()) {
            throw new AccessDeniedException(
                    "Payment features are unavailable because the "
                    + "property owner's paid subscription has expired. "
                    + "Please contact the property owner.");
        }
    }

    private void validatePaymentAccess(
            Payment payment,
            User currentUser) {

        if (payment == null ||
                payment.getLease() == null ||
                payment.getLease().getUnit() == null) {

            throw new ResourceNotFoundException(
                    "Payment ownership information not found");
        }

        validateUnitOwnership(
                payment.getLease().getUnit(),
                currentUser
        );
    }

    // =========================================================
    // VALIDATE UNIT OWNERSHIP
    // =========================================================

    private UnitOwnership validateUnitOwnership(
            Unit unit,
            User currentUser) {

        if (unit == null) {

            throw new ResourceNotFoundException(
                    "Unit not found");
        }

        if (currentUser == null) {

            throw new AccessDeniedException(
                    "User is not authenticated");
        }

        if (currentUser.getOrganization() == null) {

            throw new AccessDeniedException(
                    "User is not associated with an organization");
        }

        validateOwnerPaymentFeatureAccess(currentUser);

        UnitOwnership ownership =
                unitOwnershipRepository
                        .findByUnitAndUserAndStatus(
                                unit,
                                currentUser,
                                UnitOwnershipStatus.ACTIVE
                        )
                        .orElseThrow(() ->
                                new AccessDeniedException(
                                        "You are not authorized to access this unit"
                                ));

        if (ownership.getOrganization() == null ||
                ownership.getOrganization().getId() == null ||
                !ownership.getOrganization()
                        .getId()
                        .equals(
                                currentUser
                                        .getOrganization()
                                        .getId()
                        )) {

            throw new AccessDeniedException(
                    "Unit does not belong to your organization");
        }

        return ownership;
    }

    // =========================================================
    // LEASE
    // =========================================================

    private Lease getLease(
            Long leaseId) {

        if (leaseId == null ||
                leaseId <= 0) {

            throw new BadRequestException(
                    "Lease id must be positive");
        }

        return leaseRepository
                .findById(leaseId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Lease not found"));
    }

    // =========================================================
    // VALIDATE DATES
    // =========================================================

    private void validatePaymentDates(
            Lease lease,
            LocalDate dueDate,
            LocalDate paymentDate) {

        validatePaymentDates(
                lease,
                dueDate,
                paymentDate,
                false);
    }

    private void validatePaymentDates(
            Lease lease,
            LocalDate dueDate,
            LocalDate paymentDate,
            boolean allowPaymentAfterLeaseEnd) {

        if (lease == null) {
            throw new ResourceNotFoundException(
                    "Lease not found");
        }

        if (dueDate == null) {
            throw new BadRequestException(
                    "Due date is required");
        }

        if (paymentDate != null
                && paymentDate.isAfter(LocalDate.now())) {
            throw new BadRequestException(
                    "Payment date cannot be in the future");
        }

        if (dueDate.isBefore(lease.getStartDate())) {
            throw new BadRequestException(
                    "Due date cannot be before lease start date");
        }

        if (lease.getEndDate() != null
                && dueDate.isAfter(lease.getEndDate())) {
            throw new BadRequestException(
                    "Due date cannot be after lease end date");
        }

        if (paymentDate != null
                && paymentDate.isBefore(lease.getStartDate())) {
            throw new BadRequestException(
                    "Payment date cannot be before lease start date");
        }

        if (!allowPaymentAfterLeaseEnd
                && paymentDate != null
                && lease.getEndDate() != null
                && paymentDate.isAfter(lease.getEndDate())) {

            throw new BadRequestException(
                    "Payment date cannot be after lease end date");
        }
    }
    // =========================================================
    // TRANSACTION REFERENCE
    // =========================================================

    private String normalizeTransactionReference(
            String transactionReference) {

        if (transactionReference == null) {
            return null;
        }

        String normalized =
                transactionReference.trim();

        if (normalized.isEmpty()) {
            return null;
        }

        return normalized;
    }

    // =========================================================
    // PAGEABLE
    // =========================================================

    private Pageable createPageable(
            int page,
            int size,
            String sortBy,
            String direction) {

        if (page < 0) {

            throw new BadRequestException(
                    "Page number cannot be negative");
        }

        if (size <= 0) {

            throw new BadRequestException(
                    "Page size must be greater than zero");
        }

        if (size > 100) {

            throw new BadRequestException(
                    "Page size cannot be greater than 100");
        }

        if (sortBy == null ||
                sortBy.trim().isEmpty()) {

            sortBy = "id";
        }

        Sort sort;

        if ("asc".equalsIgnoreCase(direction)) {

            sort = Sort.by(sortBy)
                    .ascending();

        } else {

            sort = Sort.by(sortBy)
                    .descending();
        }

        return PageRequest.of(
                page,
                size,
                sort);
    }

    // =========================================================
    // PAGE RESPONSE
    // =========================================================

    private PageResponseDTO<PaymentResponseDTO>
    convertToPageResponse(
            Page<Payment> paymentPage) {

        PageResponseDTO<PaymentResponseDTO>
                response =
                new PageResponseDTO<>();

        response.setContent(
                paymentPage
                        .getContent()
                        .stream()
                        .map(this::convertToResponse)
                        .collect(Collectors.toList())
        );

        response.setPageNumber(
                paymentPage.getNumber());

        response.setPageSize(
                paymentPage.getSize());

        response.setTotalElements(
                paymentPage.getTotalElements());

        response.setTotalPages(
                paymentPage.getTotalPages());

        response.setFirst(
                paymentPage.isFirst());

        response.setLast(
                paymentPage.isLast());

        return response;
    }

    // =========================================================
    // CREATE PAYMENT
    // =========================================================
    @Override
    public PaymentResponseDTO createPayment(CreatePaymentRequestDTO request) {

        if (request == null) {
            throw new BadRequestException(
                    "Payment details are required");
        }

        User currentUser = getCurrentUser();

        Lease lease = getLease(request.getLeaseId());

        validateUnitOwnership(lease.getUnit(), currentUser);

        if (lease.getStatus() != LeaseStatus.ACTIVE) {
            throw new BadRequestException(
                    "Payment cannot be created for an inactive lease");
        }

        // A payment created through this method is recorded as PAID.
        if (request.getPaymentDate() == null) {
            throw new BadRequestException(
                    "Payment date is required");
        }

        if (request.getPaymentMethod() == null) {
            throw new BadRequestException(
                    "Payment method is required");
        }

        // Preserve the lease rent as the payment amount.
        validatePaymentAmount(lease, request.getAmount());

        validatePaymentDates(
                lease,
                request.getDueDate(),
                request.getPaymentDate());

        if (paymentRepository
                .existsByLeaseAndDueDateAndPaymentType(
                        lease,
                        request.getDueDate(),
                        PaymentType.RENT)) {
            throw new BadRequestException(
                    "Rent payment already exists for this due date");
        }

        String transactionReference =
                normalizeTransactionReference(
                        request.getTransactionReference());

        if (transactionReference != null
                && paymentRepository.existsByTransactionReference(
                        transactionReference)) {
            throw new BadRequestException(
                    "Transaction reference already exists");
        }

        Payment payment = new Payment();

        payment.setLease(lease);
        payment.setAmount(request.getAmount());
        payment.setDueDate(request.getDueDate());
        payment.setPaymentDate(request.getPaymentDate());
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setTransactionReference(transactionReference);
        payment.setPaymentType(PaymentType.RENT);
        payment.setStatus(PaymentStatus.PAID);

        Payment savedPayment;

        try {
            savedPayment = paymentRepository.saveAndFlush(payment);
        } catch (DataIntegrityViolationException ex) {
            // The database remains the final protection against
            // concurrent duplicate due dates or transaction references.
            throw new BadRequestException(
                    "Payment violates a uniqueness rule. "
                            + "Check the due date and transaction reference.");
        }

        runAfterCommit(
                savedPayment.getId(),
                "PAYMENT_RECEIVED",
                () -> notifyPaymentReceived(savedPayment)
        );

        return convertToResponse(savedPayment);
    }

    // =========================================================
    // GET ALL PAYMENTS
    // =========================================================

    @Override
    public PageResponseDTO<PaymentResponseDTO>
    getAllPayments(
            int page,
            int size,
            String sortBy,
            String direction,
            PaymentStatus status) {

        User currentUser =
                getCurrentUser();

        validateOwnerPaymentFeatureAccess(currentUser);

        Pageable pageable =
                createPageable(
                        page,
                        size,
                        sortBy,
                        direction);

        Page<Payment> paymentPage =
                paymentRepository.findAll(
                        PaymentSpecification
                                .filterPayments(
                                        currentUser,
                                        null,
                                        status
                                ),
                        pageable
                );

        return convertToPageResponse(
                paymentPage);
    }

    // =========================================================
    // GET PAYMENT BY ID
    // =========================================================

    @Override
    public PaymentResponseDTO getPaymentById(
            Long paymentId) {

        User currentUser =
                getCurrentUser();

        Payment payment =
                paymentRepository
                        .findById(paymentId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Payment not found"));

        validatePaymentAccess(
                payment,
                currentUser);

        return convertToResponse(
                payment);
    }

    // =========================================================
    // UPDATE PAYMENT
    // =========================================================

    @Override
    public PaymentResponseDTO updatePayment(
            Long paymentId,
            UpdatePaymentRequestDTO request) {

        User currentUser = getCurrentUser();

        // Lock the payment row before checking its status or changing it.
        Payment payment = paymentRepository
                .findByIdForUpdate(paymentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Payment not found"));

        validatePaymentAccess(payment, currentUser);

        // Check the status only after acquiring the row lock.
        if (payment.getStatus() == PaymentStatus.PAID) {
            throw new BadRequestException(
                    "PAID payment cannot be modified");
        }

        if (request == null) {
            throw new BadRequestException(
                    "Payment update details are required");
        }

        // The amount is a historical billing snapshot.
        if (request.getAmount() != null) {
            throw new BadRequestException(
                    "Payment amount cannot be changed after payment creation");
        }

        // Finalization fields may only be set by markPaymentAsPaid().
        if (request.getPaymentDate() != null) {
            throw new BadRequestException(
                    "Payment date can only be set when marking the payment as paid");
        }

        if (request.getPaymentMethod() != null) {
            throw new BadRequestException(
                    "Payment method can only be set when marking the payment as paid");
        }

        if (request.getTransactionReference() != null) {
            throw new BadRequestException(
                    "Transaction reference can only be set when marking the payment as paid");
        }

        Lease lease = payment.getLease();

        LocalDate newDueDate = request.getDueDate() != null
                ? request.getDueDate()
                : payment.getDueDate();

        validatePaymentDates(
                lease,
                newDueDate,
                payment.getPaymentDate());

        // Due date is the only field this method can modify.
        if (request.getDueDate() != null
                && !request.getDueDate().equals(payment.getDueDate())) {

        	if (paymentRepository
        	        .existsByLeaseAndDueDateAndPaymentTypeAndIdNot(
        	                lease,
        	                request.getDueDate(),
        	                payment.getPaymentType(),
        	                payment.getId())) {
        	    throw new BadRequestException(
        	            "Another payment of this type already exists "
        	                    + "for this due date");
        	}
            payment.setDueDate(request.getDueDate());
        }

        try {
            Payment updatedPayment =
                    paymentRepository.saveAndFlush(payment);

            return convertToResponse(updatedPayment);

        } catch (DataIntegrityViolationException ex) {
            throw new BadRequestException(
                    "Payment update violates a payment uniqueness rule");
        }
    }
    // =========================================================
    // TRANSACTION REFERENCE CHECK
    // =========================================================

    private void OptionalPaymentReferenceCheck(
            Long paymentId,
            String transactionReference) {

        Payment existing =
                paymentRepository
                        .findByTransactionReference(
                                transactionReference)
                        .orElse(null);

        if (existing != null &&
                !existing.getId()
                        .equals(paymentId)) {

            throw new BadRequestException(
                    "Transaction reference already exists");
        }
    }

    // =========================================================
    // TENANT - MY PAYMENTS
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public PageResponseDTO<PaymentResponseDTO>
    getMyPayments(
            int page,
            int size,
            String sortBy,
            String direction,
            PaymentStatus status) {

        User currentUser =
                getCurrentUser();
        validateTenantPaymentFeatureAccess(currentUser);

        Tenant tenant =
                tenantRepository
                        .findByEmail(
                                currentUser.getEmail())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Tenant profile not found"));

        Pageable pageable =
                createPageable(
                        page,
                        size,
                        sortBy,
                        direction);

        Page<Payment> paymentPage;

        if (status != null) {

            paymentPage =
                    paymentRepository
                            .findByLeaseTenantAndStatus(
                                    tenant,
                                    status,
                                    pageable);

        } else {

            paymentPage =
                    paymentRepository
                            .findByLeaseTenant(
                                    tenant,
                                    pageable);
        }

        return convertToPageResponse(
                paymentPage);
    }

    // =========================================================
    // TENANT - PAYMENT BY ID
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public PaymentResponseDTO
    getMyPaymentById(
            Long paymentId) {

        User currentUser =
                getCurrentUser();
        validateTenantPaymentFeatureAccess(currentUser);

        Tenant tenant =
                tenantRepository
                        .findByEmail(
                                currentUser.getEmail())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Tenant profile not found"));

        Payment payment =
                paymentRepository
                        .findByIdAndLeaseTenant(
                                paymentId,
                                tenant)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Payment not found"));

        return convertToResponse(
                payment);
    }

 // =========================================================
 // VALIDATE PAYMENT AMOUNT
 // =========================================================

 private void validatePaymentAmount(
         Lease lease,
         BigDecimal amount) {

     if (lease == null) {
         throw new ResourceNotFoundException(
                 "Lease not found");
     }

     if (amount == null) {
         throw new BadRequestException(
                 "Payment amount is required");
     }

     if (amount.compareTo(BigDecimal.ZERO) <= 0) {
         throw new BadRequestException(
                 "Payment amount must be greater than zero");
     }

     if (lease.getMonthlyRent() == null) {
         throw new BadRequestException(
                 "Lease monthly rent is not configured");
     }

     if (amount.compareTo(
             lease.getMonthlyRent()) != 0) {

         throw new BadRequestException(
                 "Payment amount must match the lease monthly rent of ₹"
                         + lease.getMonthlyRent());
     }
 }
 // =========================================================
 // MARK PAYMENT AS PAID
 // OWNER / MANAGER
 // =========================================================

 @Override
 public PaymentResponseDTO markPaymentAsPaid(
         Long paymentId,
         MarkPaymentPaidRequestDTO request) {

     User currentUser =
             getCurrentUser();

     /*
      * IMPORTANT:
      *
      * PESSIMISTIC_WRITE locks this payment row until the
      * surrounding @Transactional method completes.
      *
      * Therefore two simultaneous requests cannot both
      * process the same payment at the same time.
      */
     Payment payment =
             paymentRepository
                     .findByIdForUpdate(paymentId)
                     .orElseThrow(() ->
                             new ResourceNotFoundException(
                                     "Payment not found"));

     // -----------------------------------------------------
     // SECURITY
     // -----------------------------------------------------

     validatePaymentAccess(
             payment,
             currentUser);

     // -----------------------------------------------------
     // STATUS VALIDATION
     // -----------------------------------------------------

     if (payment.getStatus() ==
             PaymentStatus.PAID) {

         throw new BadRequestException(
                 "Payment is already marked as PAID");
     }

     if (payment.getStatus() !=
                 PaymentStatus.PENDING
             && payment.getStatus() !=
                 PaymentStatus.OVERDUE) {

         throw new BadRequestException(
                 "Only PENDING or OVERDUE payments can be marked as PAID");
     }

     // -----------------------------------------------------
     // REQUEST VALIDATION
     // -----------------------------------------------------

     if (request == null) {

         throw new BadRequestException(
                 "Payment details are required");
     }

     if (request.getPaymentDate() == null) {

         throw new BadRequestException(
                 "Payment date is required");
     }

     if (request.getPaymentMethod() == null) {

         throw new BadRequestException(
                 "Payment method is required");
     }

     Lease lease =
             payment.getLease();

     // -----------------------------------------------------
     // DATE VALIDATION
     // -----------------------------------------------------

     validatePaymentDates(
             lease,
             payment.getDueDate(),
             request.getPaymentDate());

     // -----------------------------------------------------
     // TRANSACTION REFERENCE
     // -----------------------------------------------------

     String transactionReference =
             normalizeTransactionReference(
                     request.getTransactionReference());

     if (transactionReference != null) {

         OptionalPaymentReferenceCheck(
                 paymentId,
                 transactionReference);
     }

     // -----------------------------------------------------
     // UPDATE PAYMENT
     // -----------------------------------------------------

     payment.setPaymentDate(
             request.getPaymentDate());

     payment.setPaymentMethod(
             request.getPaymentMethod());

     if (request.getTransactionReference() != null) {

         payment.setTransactionReference(
                 transactionReference);
     }

     payment.setStatus(
             PaymentStatus.PAID);

  // -----------------------------------------------------
  // PERSIST
  // -----------------------------------------------------

  Payment updatedPayment;

  try {

      updatedPayment =
              paymentRepository
                      .saveAndFlush(payment);

  } catch (DataIntegrityViolationException ex) {

      /*
       * OptionalPaymentReferenceCheck() protects the normal
       * path, while the database UNIQUE constraint protects
       * concurrent requests.
       *
       * If another request inserted the same transaction
       * reference between our pre-check and INSERT/UPDATE,
       * the database rejects it here.
       */
      if (transactionReference != null
              && paymentRepository
                      .existsByTransactionReference(
                              transactionReference)) {

          throw new BadRequestException(
                  "Transaction reference already exists");
      }

      throw new BadRequestException(
              "Payment update violates a payment uniqueness rule");
  }

     // -----------------------------------------------------
     // NOTIFICATION
     // -----------------------------------------------------

  runAfterCommit(
	        updatedPayment.getId(),
	        "PAYMENT_RECEIVED",
	        () -> notifyPaymentReceived(updatedPayment)
	);

     return convertToResponse(
             updatedPayment);
 }
 
 private void runAfterCommit(
	        String eventKey,
	        Runnable notificationAction) {

	    if (TransactionSynchronizationManager
	                    .isActualTransactionActive()
	            && TransactionSynchronizationManager
	                    .isSynchronizationActive()) {

	        TransactionSynchronizationManager
	                .registerSynchronization(
	                        new TransactionSynchronization() {

	            @Override
	            public void afterCommit() {
	                runNotificationSafely(
	                        eventKey,
	                        notificationAction);
	            }
	        });

	    } else {
	        runNotificationSafely(
	                eventKey,
	                notificationAction);
	    }
	}

	private void runNotificationSafely(
	        String eventKey,
	        Runnable notificationAction) {

	    try {
	        notificationAction.run();

	    } catch (RuntimeException ex) {
	        logger.error(
	                "Notification processing failed for event key: {}",
	                eventKey,
	                ex);
	    }
	}
    // =========================================================
    // PAYMENT RECEIVED NOTIFICATION
    // =========================================================


private void notifyPaymentReceived(Payment payment) {

    if (payment == null || payment.getId() == null) {
        return;
    }

    Tenant tenant = payment.getLease().getTenant();

    User tenantUser = getTenantUser(tenant);

    Property property = getLeaseProperty(payment.getLease());

    String paymentLabel;

    if (payment.getPaymentType() == PaymentType.MAINTENANCE) {
        paymentLabel = "maintenance";
    } else if (payment.getPaymentType() == PaymentType.SECURITY_DEPOSIT) {
        paymentLabel = "security deposit";
    } else {
        paymentLabel = "rent";
    }

    String message =
            "Your " + paymentLabel
                    + " payment of ₹"
                    + payment.getAmount()
                    + " for "
                    + property.getPropertyName()
                    + " has been marked as paid.";

    notificationOutboxService.enqueue(
            "PAYMENT_RECEIVED:" + payment.getId(),
            tenantUser.getId(),
            NotificationType.PAYMENT_RECEIVED,
            "Payment Received",
            message
    );
}

	
	@Override
	@Transactional
	public PaymentResponseDTO generateSecurityDepositPayment(
	        GeneratePaymentRequestDTO request) {

	    if (request == null || request.getLeaseId() == null) {
	        throw new BadRequestException("Lease ID is required");
	    }

	    if (request.getDueDate() == null) {
	        throw new BadRequestException("Due date is required");
	    }

	    User currentUser = getCurrentUser();

	    Lease lease = getLease(request.getLeaseId());

	    validateUnitOwnership(lease.getUnit(), currentUser);

	    if (lease.getStatus() != LeaseStatus.ACTIVE) {
	        throw new BadRequestException(
	                "A security-deposit payment can only be generated for an active lease");
	    }

	    if (lease.getSecurityDeposit() == null
	            || lease.getSecurityDeposit().signum() <= 0) {
	        throw new BadRequestException(
	                "A valid security-deposit amount must be configured on the lease");
	    }

	    if (paymentRepository.existsByLeaseAndPaymentType(
	            lease, PaymentType.SECURITY_DEPOSIT)) {
	        throw new BadRequestException(
	                "A security-deposit payment record already exists for this lease");
	    }

	    Payment payment = new Payment();

	    payment.setLease(lease);
	    payment.setAmount(lease.getSecurityDeposit());
	    payment.setDueDate(request.getDueDate());
	    payment.setPaymentDate(null);
	    payment.setPaymentMethod(null);
	    payment.setTransactionReference(null);
	    payment.setPaymentType(PaymentType.SECURITY_DEPOSIT);
	    payment.setStatus(PaymentStatus.PENDING);

	    Payment savedPayment = paymentRepository.save(payment);

	    return convertToResponse(savedPayment);
	}
 // =========================================================
 // UPDATE OVERDUE PAYMENTS
 // =========================================================

    @Override
    public void updateOverduePayments() {

        LocalDate today = LocalDate.now();

        // Find candidates only. Their status must be rechecked under lock.
        List<Payment> candidates =
                paymentRepository.findByStatusAndDueDateBefore(
                        PaymentStatus.PENDING,
                        today);

        if (candidates.isEmpty()) {
            return;
        }

        List<Payment> overduePayments = new ArrayList<>();

        for (Payment candidate : candidates) {

            // Lock this payment row before changing its lifecycle state.
            Payment payment = paymentRepository
                    .findByIdForUpdate(candidate.getId())
                    .orElse(null);

            if (payment == null) {
                continue;
            }

            // Recheck status after acquiring the lock.
            // Another request may already have marked it PAID.
            if (payment.getStatus() != PaymentStatus.PENDING) {
                continue;
            }

            // Due today is not overdue; only dates before today qualify.
            if (payment.getDueDate() == null
                    || !payment.getDueDate().isBefore(today)) {
                continue;
            }

            Lease lease = payment.getLease();

            // Only payments for active leases may transition to OVERDUE.
            if (lease == null
                    || lease.getStatus() != LeaseStatus.ACTIVE) {
                continue;
            }

            payment.setStatus(PaymentStatus.OVERDUE);

            // Persist this transition before preparing its notification.
            Payment savedPayment = paymentRepository.saveAndFlush(payment);

            overduePayments.add(savedPayment);
        }

        // Notifications are sent only for successful state transitions.
        for (Payment payment : overduePayments) {

            Tenant tenant = payment.getLease().getTenant();

            User tenantUser = userRepository
                    .findByEmail(tenant.getEmail())
                    .orElse(null);

            if (tenantUser == null) {
                logger.warn(
                        "Tenant user not found for overdue payment ID: {}",
                        payment.getId());
                continue;
            }

            String title = "Payment Overdue";

            String paymentLabel =
                    payment.getPaymentType() == PaymentType.MAINTENANCE
                            ? "maintenance"
                            : payment.getPaymentType() == PaymentType.SECURITY_DEPOSIT
                                    ? "security deposit"
                                    : "rent";

            String message =
                    "Your " + paymentLabel
                            + " payment of ₹"
                            + payment.getAmount()
                            + " was due on "
                            + payment.getDueDate()
                            + " and is now overdue.";

            String eventKey =
                    "PAYMENT_OVERDUE:" + payment.getId();

            notificationOutboxService.enqueue(
                    eventKey,
                    tenantUser.getId(),
                    NotificationType.PAYMENT_OVERDUE,
                    title,
                    message);
        }
    }

    // =========================================================
    // GENERATE PAYMENT
    // =========================================================

    @Override
    public PaymentResponseDTO
    generatePayment(
            GeneratePaymentRequestDTO request) {

        User currentUser =
                getCurrentUser();

        Lease lease =
                getLease(
                        request.getLeaseId());

        validateUnitOwnership(
                lease.getUnit(),
                currentUser
        );

        if (lease.getStatus() !=
                LeaseStatus.ACTIVE) {

            throw new BadRequestException(
                    "Payment cannot be generated for an inactive lease");
        }

        validatePaymentDates(
                lease,
                request.getDueDate(),
                null
        );

        if (paymentRepository
                .existsByLeaseAndDueDateAndPaymentType(
                        lease,
                        request.getDueDate(),
                        PaymentType.RENT)) {
            throw new BadRequestException(
                    "Rent payment already exists for this due date");
        }

        Payment payment =
                new Payment();

        payment.setLease(lease);

        payment.setAmount(
                lease.getMonthlyRent());

        payment.setDueDate(
                request.getDueDate());

        payment.setPaymentDate(
                null);

        payment.setStatus(
                PaymentStatus.PENDING);

        payment.setPaymentMethod(
                null);
        payment.setPaymentType(PaymentType.RENT);

        payment.setTransactionReference(
                null);

        Payment savedPayment;

        try {

            savedPayment =
                    paymentRepository
                            .saveAndFlush(
                                    payment);

        } catch (DataIntegrityViolationException ex) {

            throw new BadRequestException(
                    "Payment already exists for this lease and due date");
        }

        runAfterCommit(
                savedPayment.getId(),
                "PAYMENT_DUE",
                () -> notifyPaymentDue(savedPayment)
        );

        return convertToResponse(
                savedPayment);
    }

    // =========================================================
    // PAYMENT DUE NOTIFICATION
    // =========================================================

    private void notifyPaymentDue(Payment payment) {
        if (payment == null || payment.getId() == null) {
            return;
        }

        Tenant tenant = payment.getLease().getTenant();
        User tenantUser = getTenantUser(tenant);
        Property property = getLeaseProperty(payment.getLease());

        String title = "Payment Due";

        String paymentLabel =
                payment.getPaymentType() == PaymentType.MAINTENANCE
                        ? "maintenance"
                        : payment.getPaymentType() == PaymentType.SECURITY_DEPOSIT
                                ? "security deposit"
                                : "rent";

        String message =
                "Your " + paymentLabel
                        + " payment of ₹"
                        + payment.getAmount()
                        + " is due on "
                        + payment.getDueDate()
                        + " for property "
                        + property.getPropertyName();

        notificationOutboxService.enqueue(
                "PAYMENT_DUE:" + payment.getId(),
                tenantUser.getId(),
                NotificationType.PAYMENT_DUE,
                title,
                message
        );
    }
    // =========================================================
    // GENERATE MONTHLY PAYMENTS
    // =========================================================


    @Override
    @Scheduled(cron = "0 0 1 * * *")
    public void generateMonthlyPayments() {

        LocalDate today = LocalDate.now();

        YearMonth currentMonth = YearMonth.from(today);

        List<Lease> activeLeases =
                leaseRepository.findByStatus(LeaseStatus.ACTIVE);

        for (Lease lease : activeLeases) {

            LocalDate leaseStartDate = lease.getStartDate();

            if (leaseStartDate == null
                    || today.isBefore(leaseStartDate)) {
                continue;
            }

            if (lease.getTenant() == null
                    || lease.getUnit() == null) {

                log.warn(
                        "Skipping automatic payment generation. "
                                + "Tenant or unit missing for lease ID: {}",
                        lease.getId()
                );

                continue;
            }

            Unit unit = lease.getUnit();

            /*
             * First billing month is the month AFTER
             * the lease start month.
             *
             * Example:
             * Lease starts: 15 December
             * First payment: 15 January
             */
            YearMonth firstBillingMonth =
                    YearMonth.from(leaseStartDate).plusMonths(1);

            for (YearMonth billingMonth = firstBillingMonth;
                    !billingMonth.isAfter(currentMonth);
                    billingMonth = billingMonth.plusMonths(1)) {

                /*
                 * Preserve the lease start day.
                 *
                 * 31 January -> 28 February
                 * 31 January -> 29 February in a leap year
                 */
                int billingDay = Math.min(
                        leaseStartDate.getDayOfMonth(),
                        billingMonth.lengthOfMonth()
                );

                LocalDate billingDate =
                        billingMonth.atDay(billingDay);

                if (lease.getEndDate() != null
                        && billingDate.isAfter(lease.getEndDate())) {
                    break;
                }

                // Generate monthly rent independently.
                BigDecimal monthlyRent = lease.getMonthlyRent();

                if (monthlyRent != null
                        && monthlyRent.signum() > 0) {

                    generateRecurringPayment(
                            lease,
                            billingDate,
                            PaymentType.RENT,
                            monthlyRent
                    );

                } else {

                    log.warn(
                            "Invalid monthly rent for lease ID: {}",
                            lease.getId()
                    );
                }

                // Generate monthly maintenance independently.
                BigDecimal maintenanceCharge =
                        unit.getMaintenanceCharge();

                if (maintenanceCharge != null
                        && maintenanceCharge.signum() > 0) {

                    generateRecurringPayment(
                            lease,
                            billingDate,
                            PaymentType.MAINTENANCE,
                            maintenanceCharge
                    );
                }
            }
        }
    }
    
    private void generateRecurringPayment(
            Lease lease,
            LocalDate billingDate,
            PaymentType paymentType,
            BigDecimal amount) {

        if (paymentRepository
                .existsByLeaseAndDueDateAndPaymentType(
                        lease,
                        billingDate,
                        paymentType)) {

            return;
        }

        Payment payment = new Payment();

        payment.setLease(lease);
        payment.setAmount(amount);
        payment.setDueDate(billingDate);
        payment.setPaymentDate(null);
        payment.setPaymentMethod(null);
        payment.setTransactionReference(null);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setPaymentType(paymentType);

        try {

            paymentCreationPersistenceService
                    .saveGeneratedPayment(payment);

            log.info(
                    "Automatic {} payment generated. "
                            + "Lease ID: {}, Amount: {}, Due date: {}",
                    paymentType,
                    lease.getId(),
                    amount,
                    billingDate
            );

        } catch (DataIntegrityViolationException ex) {

            /*
             * The database unique constraint protects against
             * duplicate payments created by concurrent schedulers.
             */
            log.debug(
                    "Payment already exists. Lease ID: {}, "
                            + "Type: {}, Due date: {}",
                    lease.getId(),
                    paymentType,
                    billingDate
            );
        }
    }

    // =========================================================
    // GET PAYMENTS BY STATUS
    // =========================================================

    @Override
    public PageResponseDTO<PaymentResponseDTO>
    getPaymentsByStatus(
            PaymentStatus status,
            int page,
            int size,
            String sortBy,
            String direction) {

        User currentUser =
                getCurrentUser();

        validateOwnerPaymentFeatureAccess(currentUser);

        Pageable pageable =
                createPageable(
                        page,
                        size,
                        sortBy,
                        direction);

        Page<Payment> paymentPage =
                paymentRepository.findAll(
                        PaymentSpecification
                                .filterPayments(
                                        currentUser,
                                        null,
                                        status
                                ),
                        pageable
                );

        return convertToPageResponse(
                paymentPage);
    }
    
    
 // =========================================================
 // TENANT - SUBMIT UPI UTR
 // =========================================================

 @Override
 public UpiUtrSubmissionResponseDTO submitUpiUtr(
         Long paymentId,
         SubmitUpiUtrRequestDTO request) {

     User currentUser = getCurrentUser();
     validateTenantPaymentFeatureAccess(currentUser);

     Tenant tenant = tenantRepository
             .findByEmail(currentUser.getEmail())
             .orElseThrow(() -> new AccessDeniedException(
                     "Only a tenant can submit a UPI transaction reference"));

     Payment payment = paymentRepository
             .findByIdForUpdate(paymentId)
             .orElseThrow(() -> new ResourceNotFoundException(
                     "Payment not found"));

     if (payment.getLease() == null
             || payment.getLease().getTenant() == null
             || !tenant.getId().equals(
                     payment.getLease().getTenant().getId())) {
         throw new AccessDeniedException(
                 "You cannot submit a UTR for another tenant's payment");
     }

     if (payment.getStatus() != PaymentStatus.PENDING
             && payment.getStatus() != PaymentStatus.OVERDUE) {
         throw new BadRequestException(
                 "UTR can be submitted only for pending or overdue payments");
     }

     String utr = normalizeTransactionReference(
             request == null ? null : request.getUtr());

     if (utr == null) {
         throw new BadRequestException("UTR number is required");
     }

     if (utr.length() > 60) {
         throw new BadRequestException(
                 "UTR cannot exceed 60 characters");
     }

     UpiPaymentRequest upiRequest = upiPaymentRequestRepository
             .findByPayment(payment)
             .orElseThrow(() -> new BadRequestException(
                     "Generate the UPI payment request before submitting a UTR"));

     List<UpiUtrSubmission> previousSubmissions =
             upiUtrSubmissionRepository
                     .findAllByUpiPaymentRequestOrderByCreatedAtDesc(
                             upiRequest);

     if (!previousSubmissions.isEmpty()
             && "PENDING_VERIFICATION".equalsIgnoreCase(
                     previousSubmissions.get(0).getStatus())) {
         throw new BadRequestException(
                 "Your previous UTR is still awaiting owner verification");
     }

     if (upiUtrSubmissionRepository.existsByUtrIgnoreCase(utr)
             || upiPaymentRequestRepository.existsBySubmittedUtrIgnoreCase(utr)) {
         throw new BadRequestException(
                 "This UTR has already been submitted");
     }

     LocalDateTime submittedAt = LocalDateTime.now();

     UpiUtrSubmission submission = new UpiUtrSubmission();
     submission.setUpiPaymentRequest(upiRequest);
     submission.setUtr(utr);
     submission.setStatus("PENDING_VERIFICATION");
     submission.setRejectionReason(null);
     submission.setReviewedBy(null);
     submission.setReviewedAt(null);

     UpiUtrSubmission savedSubmission =
             upiUtrSubmissionRepository.saveAndFlush(submission);

     upiRequest.setSubmittedUtr(utr);
     upiRequest.setUtrSubmittedAt(submittedAt);
     upiPaymentRequestRepository.save(upiRequest);

     UpiUtrSubmissionResponseDTO response =
             new UpiUtrSubmissionResponseDTO();

     response.setPaymentId(payment.getId());
     response.setGeneratedReference(
             upiRequest.getTransactionReference());
     response.setUtr(savedSubmission.getUtr());
     response.setSubmittedAt(submittedAt);
     response.setVerificationStatus(savedSubmission.getStatus());

     return response;
 }


 // =========================================================
 // TENANT - GET UPI UTR SUBMISSION HISTORY
 // =========================================================

 @Override
 @Transactional(readOnly = true)
 public List<UpiUtrHistoryResponseDTO> getMyUpiUtrHistory(
         Long paymentId) {

     User currentUser = getCurrentUser();
     validateTenantPaymentFeatureAccess(currentUser);

     Tenant tenant = tenantRepository
             .findByEmail(currentUser.getEmail())
             .orElseThrow(() -> new AccessDeniedException(
                     "Only a tenant can view UPI submission history"));

     Payment payment = paymentRepository.findById(paymentId)
             .orElseThrow(() -> new ResourceNotFoundException(
                     "Payment not found"));

     if (payment.getLease() == null
             || payment.getLease().getTenant() == null
             || !tenant.getId().equals(
                     payment.getLease().getTenant().getId())) {
         throw new AccessDeniedException(
                 "You cannot view another tenant's UPI submission history");
     }

     Optional<UpiPaymentRequest> optionalRequest =
             upiPaymentRequestRepository.findByPayment(payment);

     if (!optionalRequest.isPresent()) {
         return new ArrayList<>();
     }

     List<UpiUtrHistoryResponseDTO> history = new ArrayList<>();

     List<UpiUtrSubmission> submissions =
             upiUtrSubmissionRepository
                     .findAllByUpiPaymentRequestOrderByCreatedAtDesc(
                             optionalRequest.get());

     for (UpiUtrSubmission submission : submissions) {

         UpiUtrHistoryResponseDTO item =
                 new UpiUtrHistoryResponseDTO();

         item.setPaymentId(payment.getId());
         item.setUtr(submission.getUtr());
         item.setStatus(submission.getStatus());
         item.setRejectionReason(submission.getRejectionReason());
         item.setSubmittedAt(submission.getCreatedAt());
         item.setReviewedAt(submission.getReviewedAt());

         history.add(item);
     }

     return history;
 }


 // =========================================================
 // OWNER - GET PENDING UPI VERIFICATIONS
 // =========================================================


@Override
@Transactional(readOnly = true)
public List<OwnerUpiVerificationResponseDTO> getPendingUpiVerifications() {

    User currentUser = getCurrentUser();
    validateOwnerPaymentFeatureAccess(currentUser);

    List<OwnerUpiVerificationResponseDTO> result = new ArrayList<>();

    List<UpiUtrSubmission> submissions =
            upiUtrSubmissionRepository
                    .findAllByStatusOrderByCreatedAtDesc(
                            "PENDING_VERIFICATION");

    for (UpiUtrSubmission submission : submissions) {

        UpiPaymentRequest upiRequest =
                submission.getUpiPaymentRequest();

        Payment payment = upiRequest == null
                ? null
                : upiRequest.getPayment();

        if (payment == null
                || payment.getLease() == null
                || payment.getLease().getUnit() == null) {
            continue;
        }

        Unit unit = payment.getLease().getUnit();

        Optional<UnitOwnership> ownership =
                unitOwnershipRepository.findByUnitAndUserAndStatus(
                        unit,
                        currentUser,
                        UnitOwnershipStatus.ACTIVE);

        if (!ownership.isPresent()
                || ownership.get().getOrganization() == null
                || currentUser.getOrganization() == null
                || !ownership.get().getOrganization().getId().equals(
                        currentUser.getOrganization().getId())) {
            continue;
        }

        Lease lease = payment.getLease();
        Tenant tenant = lease.getTenant();
        Property property = getLeaseProperty(lease);

        OwnerUpiVerificationResponseDTO item =
                new OwnerUpiVerificationResponseDTO();

        item.setPaymentId(payment.getId());
        item.setAmount(payment.getAmount());
        item.setDueDate(payment.getDueDate());
        item.setPaymentStatus(payment.getStatus());

        item.setGeneratedReference(
                upiRequest.getTransactionReference());

        item.setSubmittedUtr(submission.getUtr());
        item.setUtrSubmittedAt(submission.getCreatedAt());

        if (tenant != null) {
            item.setTenantName(
                    (tenant.getFirstName() == null ? "" : tenant.getFirstName())
                    + " "
                    + (tenant.getLastName() == null ? "" : tenant.getLastName())
            );
        }

        if (property != null) {
            item.setPropertyName(property.getPropertyName());
        }

        result.add(item);
    }

    return result;
}


 // =========================================================
 // OWNER - VERIFY UPI PAYMENT
 // =========================================================

 @Override
 public PaymentResponseDTO verifyUpiPayment(
         Long paymentId,
         VerifyUpiPaymentRequestDTO request) {

     User currentUser = getCurrentUser();

     Payment payment = paymentRepository
             .findByIdForUpdate(paymentId)
             .orElseThrow(() -> new ResourceNotFoundException(
                     "Payment not found"));

     if (payment.getLease() == null
             || payment.getLease().getUnit() == null) {
         throw new ResourceNotFoundException(
                 "Payment ownership information not found");
     }

     validateUnitOwnership(
             payment.getLease().getUnit(),
             currentUser);

     if (request == null
             || !Boolean.TRUE.equals(request.getConfirmReceived())) {
         throw new BadRequestException(
                 "Confirm that the UPI payment was actually received");
     }

     if (payment.getStatus() != PaymentStatus.PENDING
             && payment.getStatus() != PaymentStatus.OVERDUE) {
         throw new BadRequestException(
                 "Only pending or overdue payments can be verified");
     }

     UpiPaymentRequest upiRequest =
             upiPaymentRequestRepository
                     .findByPayment(payment)
                     .orElseThrow(() -> new ResourceNotFoundException(
                             "UPI payment request not found"));

     UpiUtrSubmission submission =
             upiUtrSubmissionRepository
                     .findFirstByUpiPaymentRequestAndStatusOrderByCreatedAtDesc(
                             upiRequest,
                             "PENDING_VERIFICATION")
                     .orElseThrow(() -> new BadRequestException(
                             "No pending UTR submission exists for this payment"));

     payment.setStatus(PaymentStatus.PAID);
     payment.setPaymentDate(LocalDate.now());
     payment.setPaymentMethod(PaymentMethod.UPI);
     payment.setTransactionReference(submission.getUtr());

     Payment savedPayment = paymentRepository.save(payment);

     submission.setStatus("VERIFIED");
     submission.setReviewedBy(currentUser);
     submission.setReviewedAt(LocalDateTime.now());

     upiUtrSubmissionRepository.save(submission);

     runAfterCommit(
             savedPayment.getId(),
             "PAYMENT_RECEIVED",
             () -> notifyPaymentReceived(savedPayment));

     return convertToResponse(savedPayment);
 }


 // =========================================================
 // OWNER - REJECT UPI PAYMENT
 // =========================================================

 @Override
 public void rejectUpiPayment(
         Long paymentId,
         RejectUpiPaymentRequestDTO request) {

     User currentUser = getCurrentUser();

     Payment payment = paymentRepository
             .findByIdForUpdate(paymentId)
             .orElseThrow(() -> new ResourceNotFoundException(
                     "Payment not found"));

     if (payment.getLease() == null
             || payment.getLease().getUnit() == null) {
         throw new ResourceNotFoundException(
                 "Payment ownership information not found");
     }

     validateUnitOwnership(
             payment.getLease().getUnit(),
             currentUser);

     String reason = request == null || request.getReason() == null
             ? null : request.getReason().trim();

     if (reason == null || reason.isEmpty()) {
         throw new BadRequestException(
                 "Please provide a rejection reason");
     }

     if (reason.length() > 500) {
         throw new BadRequestException(
                 "Rejection reason cannot exceed 500 characters");
     }

     if (payment.getStatus() != PaymentStatus.PENDING
             && payment.getStatus() != PaymentStatus.OVERDUE) {
         throw new BadRequestException(
                 "Only pending or overdue payments can have a UTR rejected");
     }

     UpiPaymentRequest upiRequest =
             upiPaymentRequestRepository
                     .findByPayment(payment)
                     .orElseThrow(() -> new ResourceNotFoundException(
                             "UPI payment request not found"));

     UpiUtrSubmission submission =
             upiUtrSubmissionRepository
                     .findFirstByUpiPaymentRequestAndStatusOrderByCreatedAtDesc(
                             upiRequest,
                             "PENDING_VERIFICATION")
                     .orElseThrow(() -> new BadRequestException(
                             "No pending UTR submission exists for this payment"));

     submission.setStatus("REJECTED");
     submission.setRejectionReason(reason);
     submission.setReviewedBy(currentUser);
     submission.setReviewedAt(LocalDateTime.now());

     upiUtrSubmissionRepository.save(submission);
 }

    // =========================================================
    // ENTITY → RESPONSE DTO
    // =========================================================

    private PaymentResponseDTO
    convertToResponse(
            Payment payment) {

        PaymentResponseDTO response =
                modelMapper.map(
                        payment,
                        PaymentResponseDTO.class);

        Lease lease =
                payment.getLease();

        response.setLeaseId(
                lease.getId());

        Tenant tenant =
                lease.getTenant();

        response.setTenantId(
                tenant.getId());

        response.setTenantName(
                tenant.getFirstName()
                        + " "
                        + tenant.getLastName());

        Property property =
                getLeaseProperty(
                        lease);

        response.setPropertyId(
                property.getId());

        response.setPropertyName(
                property.getPropertyName());

        return response;
    }
}