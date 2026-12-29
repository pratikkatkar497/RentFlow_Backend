package com.RentFlow.service.Impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.request.CreateLeaseRequestDTO;
import com.RentFlow.dto.request.UpdateLeaseRequestDTO;
import com.RentFlow.dto.response.LeaseResponseDTO;
import com.RentFlow.entity.Lease;
import com.RentFlow.entity.Organization;
import com.RentFlow.entity.Payment;
import com.RentFlow.entity.Tenant;
import com.RentFlow.entity.Unit;
import com.RentFlow.entity.UnitOwnership;
import com.RentFlow.entity.User;
import com.RentFlow.enums.LeaseStatus;
import com.RentFlow.enums.NotificationType;
import com.RentFlow.enums.OrganizationStatus;
import com.RentFlow.enums.PaymentStatus;
import com.RentFlow.enums.PaymentType;
import com.RentFlow.enums.RoleType;
import com.RentFlow.enums.TenantStatus;
import com.RentFlow.enums.UnitOwnershipStatus;
import com.RentFlow.enums.UnitStatus;
import com.RentFlow.exception.BadRequestException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.LeaseRepository;
import com.RentFlow.repository.PaymentRepository;
import com.RentFlow.repository.TenantRepository;
import com.RentFlow.repository.UnitOwnershipRepository;
import com.RentFlow.repository.UnitRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.LeaseService;
import com.RentFlow.service.SubscriptionAccessScope;
import com.RentFlow.specification.LeaseSpecification;

@Service
@Transactional
public class LeaseServiceImpl implements LeaseService {

    private final LeaseRepository leaseRepository;
    private final TenantRepository tenantRepository;
    private final UnitRepository unitRepository;
    private final UnitOwnershipRepository unitOwnershipRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final ModelMapper modelMapper;
    private final NotificationOutboxService notificationOutboxService;
    private final SubscriptionAccessScopeService subscriptionAccessScopeService;

    public LeaseServiceImpl(
            LeaseRepository leaseRepository,
            TenantRepository tenantRepository,
            UnitRepository unitRepository,
            UnitOwnershipRepository unitOwnershipRepository,
            UserRepository userRepository,
            PaymentRepository paymentRepository,
            NotificationOutboxService notificationOutboxService,
            ModelMapper modelMapper,
            SubscriptionAccessScopeService subscriptionAccessScopeService) {

        this.leaseRepository = leaseRepository;
        this.tenantRepository = tenantRepository;
        this.unitRepository = unitRepository;
        this.unitOwnershipRepository = unitOwnershipRepository;
        this.userRepository = userRepository;
        this.paymentRepository = paymentRepository;
        this.notificationOutboxService = notificationOutboxService;
        this.modelMapper = modelMapper;
        this.subscriptionAccessScopeService = subscriptionAccessScopeService;
    }

    // =========================================================
    // CREATE LEASE
    // =========================================================

    @Override
    public LeaseResponseDTO createLease(
            CreateLeaseRequestDTO request,
            String email) {

        User owner = getCurrentUser(email);
        verifyOwner(owner);

        Organization organization = getActiveOrganization(owner);

        if (request == null) {
            throw new BadRequestException("Lease request is required");
        }

        if (request.getUnitId() == null) {
            throw new BadRequestException("Unit is required");
        }

        if (request.getTenantId() == null) {
            throw new BadRequestException("Tenant is required");
        }

        validateLeaseDates(request.getStartDate(), request.getEndDate());

        Tenant tenant = tenantRepository
                .findByIdForUpdate(request.getTenantId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found"));

        if (tenant.getStatus() != TenantStatus.ACTIVE) {
            throw new BadRequestException("Tenant is not active");
        }

        Unit unit = unitRepository
                .findByIdForUpdate(request.getUnitId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Unit not found"));

        validateUnitOwnership(unit, owner, organization);
        validateTenantBelongsToUnit(tenant, unit);
        validateTenantOrganizationOwnership(tenant, organization);

        validateUnitAndTenantSubscriptionAccess(
                unit, tenant, organization);

        if (unit.getStatus() != UnitStatus.AVAILABLE) {
            throw new BadRequestException(
                    "Unit is not available for lease");
        }

        if (leaseRepository.existsByUnitAndStatus(
                unit, LeaseStatus.ACTIVE)) {
            throw new BadRequestException(
                    "Unit already has an active lease");
        }

        if (leaseRepository.findByTenantAndStatus(
                tenant, LeaseStatus.ACTIVE).isPresent()) {
            throw new BadRequestException(
                    "Tenant already has an active lease");
        }

        if (unit.getProperty() == null) {
            throw new ResourceNotFoundException(
                    "Property not found for selected unit");
        }

        Lease lease = new Lease();
        lease.setProperty(unit.getProperty());
        lease.setUnit(unit);
        lease.setTenant(tenant);
        lease.setMonthlyRent(request.getMonthlyRent());
        lease.setSecurityDeposit(request.getSecurityDeposit());
        lease.setStartDate(request.getStartDate());
        lease.setEndDate(request.getEndDate());
        lease.setStatus(LeaseStatus.ACTIVE);

        Lease savedLease = leaseRepository.saveAndFlush(lease);

        // Create pending security-deposit payment for any shortfall.
        if (savedLease.getSecurityDeposit() != null
                && savedLease.getSecurityDeposit().signum() > 0) {

            List<Payment> previousDeposits =
                    paymentRepository
                            .findByLease_TenantAndLease_UnitAndPaymentType(
                                    tenant,
                                    unit,
                                    PaymentType.SECURITY_DEPOSIT);

            BigDecimal retainedDeposit = previousDeposits.stream()
                    .filter(payment ->
                            payment.getStatus() == PaymentStatus.PAID)
                    .map(Payment::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal depositShortfall =
                    savedLease.getSecurityDeposit()
                            .subtract(retainedDeposit);

            if (depositShortfall.signum() > 0) {

                Payment depositPayment = new Payment();
                depositPayment.setLease(savedLease);
                depositPayment.setAmount(depositShortfall);
                depositPayment.setPaymentType(
                        PaymentType.SECURITY_DEPOSIT);
                depositPayment.setStatus(PaymentStatus.PENDING);
                depositPayment.setDueDate(savedLease.getStartDate());

                paymentRepository.save(depositPayment);
            }
        }

        unit.setStatus(UnitStatus.OCCUPIED);
        unitRepository.save(unit);

        return convertToResponse(savedLease);
    }

    // =========================================================
    // GET LEASE BY ID
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public LeaseResponseDTO getLeaseById(
            Long leaseId,
            String email) {

        User owner = getCurrentUser(email);
        verifyOwner(owner);

        Organization organization = getActiveOrganization(owner);

        Lease lease = leaseRepository.findById(leaseId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Lease not found"));

        validateLeaseOwnership(lease, owner, organization);
        validateLeaseSubscriptionAccess(lease, organization);

        return convertToResponse(lease);
    }

    // =========================================================
    // GET ALL OWNER LEASES
    // =========================================================

    @Override
    public Page<LeaseResponseDTO> getMyLeases(
            String email,
            Pageable pageable) {

        User owner = getCurrentUser(email);
        verifyOwner(owner);
        getActiveOrganization(owner);

        Specification<Lease> specification =
                LeaseSpecification.filterLeases(
                        owner, null, null, null, null);

        SubscriptionAccessScope scope =
                getSubscriptionAccessScope(owner.getOrganization());

        Page<Lease> leases =
                getOwnerLeasePage(specification, scope, pageable);

        return leases.map(this::convertToResponse);
    }

    // =========================================================
    // GET LEASES BY STATUS
    // =========================================================

    @Override
    public Page<LeaseResponseDTO> getMyLeasesByStatus(
            String email,
            LeaseStatus status,
            Pageable pageable) {

        User owner = getCurrentUser(email);
        verifyOwner(owner);
        getActiveOrganization(owner);

        if (status == null) {
            throw new BadRequestException("Lease status is required");
        }

        Specification<Lease> specification =
                LeaseSpecification.filterLeases(
                        owner, null, status, null, null);

        SubscriptionAccessScope scope =
                getSubscriptionAccessScope(owner.getOrganization());

        Page<Lease> leases =
                getOwnerLeasePage(specification, scope, pageable);

        return leases.map(this::convertToResponse);
    }

    // =========================================================
    // UPDATE LEASE
    // =========================================================

    @Override
    public LeaseResponseDTO updateLease(
            Long leaseId,
            UpdateLeaseRequestDTO request,
            String email) {

        User owner = getCurrentUser(email);
        verifyOwner(owner);

        Organization organization = getActiveOrganization(owner);

        if (request == null) {
            throw new BadRequestException(
                    "Lease update request is required");
        }

        Lease lease = leaseRepository.findById(leaseId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Lease not found"));

        validateLeaseOwnership(lease, owner, organization);
        validateLeaseSubscriptionAccess(lease, organization);

        if (lease.getStatus() == LeaseStatus.TERMINATED) {
            throw new BadRequestException(
                    "Terminated lease cannot be updated");
        }

        Unit currentUnit = lease.getUnit();
        Tenant currentTenant = lease.getTenant();

        Unit newUnit = currentUnit;
        Tenant newTenant = currentTenant;

        if (request.getUnitId() != null
                && !request.getUnitId().equals(currentUnit.getId())) {

            newUnit = lockUnit(request.getUnitId());

            validateUnitOwnership(newUnit, owner, organization);
            validateUnitAndTenantSubscriptionAccess(
                    newUnit, currentTenant, organization);

            if (newUnit.getStatus() != UnitStatus.AVAILABLE) {
                throw new BadRequestException(
                        "New unit is not available");
            }

            if (leaseRepository.existsByUnitAndStatus(
                    newUnit, LeaseStatus.ACTIVE)) {
                throw new BadRequestException(
                        "New unit already has an active lease");
            }

            validateTenantBelongsToUnit(currentTenant, newUnit);
        }

        if (request.getTenantId() != null
                && !request.getTenantId().equals(currentTenant.getId())) {

            newTenant = tenantRepository
                    .findByIdForUpdate(request.getTenantId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Tenant not found"));

            if (newTenant.getStatus() != TenantStatus.ACTIVE) {
                throw new BadRequestException("Tenant is not active");
            }

            validateTenantBelongsToUnit(newTenant, newUnit);
            validateTenantOrganizationOwnership(newTenant, organization);
            validateUnitAndTenantSubscriptionAccess(
                    newUnit, newTenant, organization);

            if (leaseRepository.findByTenantAndStatus(
                    newTenant, LeaseStatus.ACTIVE).isPresent()) {
                throw new BadRequestException(
                        "Tenant already has an active lease");
            }
        }

        if (request.getMonthlyRent() != null) {
            if (request.getMonthlyRent().signum() < 0) {
                throw new BadRequestException(
                        "Monthly rent cannot be negative");
            }
            lease.setMonthlyRent(request.getMonthlyRent());
        }

        if (request.getSecurityDeposit() != null) {
            if (request.getSecurityDeposit().signum() < 0) {
                throw new BadRequestException(
                        "Security deposit cannot be negative");
            }
            lease.setSecurityDeposit(request.getSecurityDeposit());
        }

        if (request.getStartDate() != null) {
            lease.setStartDate(request.getStartDate());
        }

        if (request.getEndDate() != null) {
            lease.setEndDate(request.getEndDate());
        }

        validateLeaseDates(lease.getStartDate(), lease.getEndDate());

        if (!newUnit.getId().equals(currentUnit.getId())) {
            currentUnit.setStatus(UnitStatus.AVAILABLE);
            newUnit.setStatus(UnitStatus.OCCUPIED);

            unitRepository.save(currentUnit);
            unitRepository.save(newUnit);

            lease.setUnit(newUnit);
            lease.setProperty(newUnit.getProperty());
        }

        if (!newTenant.getId().equals(currentTenant.getId())) {
            lease.setTenant(newTenant);
        }

        Lease updatedLease = leaseRepository.save(lease);

        return convertToResponse(updatedLease);
    }

    // =========================================================
    // ACTIVATE LEASE
    // =========================================================

    @Override
    public LeaseResponseDTO activateLease(
            Long leaseId,
            String email) {

        User owner = getCurrentUser(email);
        verifyOwner(owner);

        Organization organization = getActiveOrganization(owner);

        Lease lease = leaseRepository.findById(leaseId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Lease not found"));

        validateLeaseOwnership(lease, owner, organization);
        validateLeaseSubscriptionAccess(lease, organization);

        if (lease.getStatus() == LeaseStatus.ACTIVE) {
            throw new BadRequestException("Lease is already active");
        }

        if (lease.getStatus() == LeaseStatus.TERMINATED) {
            throw new BadRequestException(
                    "Terminated lease cannot be activated");
        }

        Tenant tenant = tenantRepository
                .findByIdForUpdate(lease.getTenant().getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found"));

        Unit unit = lockUnit(lease.getUnit().getId());

        validateUnitOwnership(unit, owner, organization);

        if (tenant.getStatus() != TenantStatus.ACTIVE) {
            throw new BadRequestException("Tenant is not active");
        }

        if (unit.getStatus() != UnitStatus.AVAILABLE) {
            throw new BadRequestException(
                    "Unit is not available for lease");
        }

        if (leaseRepository.existsByUnitAndStatus(
                unit, LeaseStatus.ACTIVE)) {
            throw new BadRequestException(
                    "Unit already has an active lease");
        }

        if (leaseRepository.findByTenantAndStatus(
                tenant, LeaseStatus.ACTIVE).isPresent()) {
            throw new BadRequestException(
                    "Tenant already has an active lease");
        }

        validateTenantBelongsToUnit(tenant, unit);
        validateTenantOrganizationOwnership(tenant, organization);
        validateUnitAndTenantSubscriptionAccess(
                unit, tenant, organization);

        validateLeaseDates(lease.getStartDate(), lease.getEndDate());

        lease.setStatus(LeaseStatus.ACTIVE);
        unit.setStatus(UnitStatus.OCCUPIED);

        unitRepository.save(unit);

        return convertToResponse(leaseRepository.save(lease));
    }

    // =========================================================
    // UPDATE EXPIRED LEASES
    // =========================================================

    @Override
    public void updateExpiredLeases() {

        List<Lease> expiredLeases =
                leaseRepository.findByStatusAndEndDateBefore(
                        LeaseStatus.ACTIVE,
                        LocalDate.now());

        for (Lease lease : expiredLeases) {

            lease.setStatus(LeaseStatus.EXPIRED);

            Unit unit = lease.getUnit();

            if (unit != null
                    && !leaseRepository.existsByUnitAndStatus(
                            unit, LeaseStatus.ACTIVE)) {

                unit.setStatus(UnitStatus.AVAILABLE);
                unitRepository.save(unit);
            }
        }

        leaseRepository.saveAll(expiredLeases);
    }

    // =========================================================
    // SEND LEASE EXPIRY NOTIFICATIONS
    // =========================================================

    @Override
    public void sendLeaseExpiryNotifications() {

        LocalDate notificationDate = LocalDate.now().plusDays(7);

        List<Lease> expiringLeases =
                leaseRepository.findByStatusAndEndDate(
                        LeaseStatus.ACTIVE,
                        notificationDate);

        for (Lease lease : expiringLeases) {

            Tenant tenant = lease.getTenant();

            if (tenant != null && tenant.getUser() != null) {

                User tenantUser = tenant.getUser();

                notificationOutboxService.enqueue(
                        "lease-expiry-" + lease.getId()
                                + "-" + tenantUser.getId()
                                + "-" + notificationDate,
                        tenantUser.getId(),
                        NotificationType.LEASE_EXPIRING,
                        "Lease Expiry Reminder",
                        "Your lease is expiring on "
                                + lease.getEndDate()
                );
            }

            if (lease.getProperty() != null
                    && lease.getProperty().getOwner() != null) {

                User owner = lease.getProperty().getOwner();

                notificationOutboxService.enqueue(
                        "lease-expiry-" + lease.getId()
                                + "-" + owner.getId()
                                + "-" + notificationDate,
                        owner.getId(),
                        NotificationType.LEASE_EXPIRING,
                        "Lease Expiry Reminder",
                        "A lease is expiring on "
                                + lease.getEndDate()
                );
            }
        }
    }
    // =========================================================
    // TERMINATE LEASE
    // =========================================================

    @Override
    public LeaseResponseDTO terminateLease(
            Long leaseId,
            String email) {

        User owner = getCurrentUser(email);
        verifyOwner(owner);

        Organization organization = getActiveOrganization(owner);

        Lease lease = leaseRepository.findById(leaseId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Lease not found"));

        validateLeaseOwnership(lease, owner, organization);
        validateLeaseSubscriptionAccess(lease, organization);

        if (lease.getStatus() == LeaseStatus.TERMINATED) {
            throw new BadRequestException(
                    "Lease is already terminated");
        }

        Tenant tenant = tenantRepository
                .findByIdForUpdate(lease.getTenant().getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found"));

        Unit unit = lockUnit(lease.getUnit().getId());

        lease.setStatus(LeaseStatus.TERMINATED);

        if (!leaseRepository.existsByUnitAndStatus(
                unit, LeaseStatus.ACTIVE)) {

            unit.setStatus(UnitStatus.AVAILABLE);
            unitRepository.save(unit);
        }

        leaseRepository.save(lease);

        return convertToResponse(lease);
    }

    // =========================================================
    // GET TENANT LEASES
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public Page<LeaseResponseDTO> getTenantLeases(
            String email,
            Pageable pageable) {

        User user = getCurrentUser(email);

        Tenant tenant = tenantRepository.findByUser(user)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Tenant profile not found"));

        Organization organization = validateTenantReadAccess(user, tenant);

        SubscriptionAccessScope scope =
                getSubscriptionAccessScope(organization);

        if (scope == null || !scope.isRestricted()) {
            return leaseRepository.findByTenant(tenant, pageable)
                    .map(lease -> convertToResponse(lease));
        }

        List<Lease> filteredLeases = leaseRepository.findByTenant(tenant)
                .stream()
                .filter(lease -> isLeaseAllowedByScope(lease, scope))
                .collect(Collectors.toList());

        long offset = pageable.getOffset();

        if (offset >= filteredLeases.size()) {
            return new PageImpl<Lease>(
                    Collections.emptyList(),
                    pageable,
                    filteredLeases.size())
                    .map(lease -> convertToResponse(lease));
        }

        int fromIndex = (int) offset;

        int toIndex = Math.min(
                fromIndex + pageable.getPageSize(),
                filteredLeases.size());

        return new PageImpl<Lease>(
                filteredLeases.subList(fromIndex, toIndex),
                pageable,
                filteredLeases.size())
                .map(lease -> convertToResponse(lease));
    }

    // =========================================================
    // GET ACTIVE TENANT LEASE
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public LeaseResponseDTO getMyActiveLease(String email) {

        User user = getCurrentUser(email);

        Tenant tenant = tenantRepository.findByUser(user)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Tenant profile not found"));

        Organization organization = validateTenantReadAccess(user, tenant);

        Lease lease = leaseRepository
                .findByTenantAndStatus(tenant, LeaseStatus.ACTIVE)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Active lease not found"));

        validateTenantLeaseUnit(tenant, lease);
        validateLeaseSubscriptionAccess(lease, organization);

        return convertToResponse(lease);
    }

    // =========================================================
    // FILTER LEASES
    // =========================================================

    @Override
    public Page<LeaseResponseDTO> filterLeases(
            String email,
            String search,
            LeaseStatus status,
            LocalDate startDate,
            LocalDate endDate,
            Pageable pageable) {

        User owner = getCurrentUser(email);
        verifyOwner(owner);
        getActiveOrganization(owner);

        Specification<Lease> specification =
                LeaseSpecification.filterLeases(
                        owner, search, status, startDate, endDate);

        SubscriptionAccessScope scope =
                getSubscriptionAccessScope(owner.getOrganization());

        Page<Lease> leases =
                getOwnerLeasePage(specification, scope, pageable);

        return leases.map(this::convertToResponse);
    }

    // =========================================================
    // TENANT READ ACCESS VALIDATION
    // =========================================================

    private Organization validateTenantReadAccess(
            User user,
            Tenant tenant) {

        if (user == null || tenant == null) {
            throw new ResourceNotFoundException("Tenant not found");
        }

        Organization organization = getActiveOrganization(user);

        validateTenantOrganizationOwnership(tenant, organization);

        return organization;
    }

    private void validateTenantLeaseUnit(
            Tenant tenant,
            Lease lease) {

        if (tenant == null || tenant.getUnit() == null
                || lease == null || lease.getUnit() == null
                || !tenant.getUnit().getId().equals(lease.getUnit().getId())
                || lease.getTenant() == null
                || !tenant.getId().equals(lease.getTenant().getId())) {

            throw new ResourceNotFoundException("Lease not found");
        }
    }

    // =========================================================
    // SUBSCRIPTION ACCESS SCOPE
    // =========================================================

    private SubscriptionAccessScope getSubscriptionAccessScope(
            Organization organization) {

        if (organization == null || organization.getId() == null) {
            throw new BadRequestException("Organization is required");
        }

        return subscriptionAccessScopeService.getAccessScope(
                organization.getId());
    }

    private void validateUnitAndTenantSubscriptionAccess(
            Unit unit,
            Tenant tenant,
            Organization organization) {

        SubscriptionAccessScope scope =
                getSubscriptionAccessScope(organization);

        if (scope == null || !scope.isRestricted()) {
            return;
        }

        if (unit == null
                || unit.getProperty() == null
                || tenant == null
                || !scope.allowsUnit(unit.getId())
                || !scope.allowsProperty(unit.getProperty().getId())
                || !scope.allowsTenant(tenant.getId())) {

            throw new BadRequestException(
                    "Your subscription does not allow access to this unit or tenant");
        }
    }

    private void validateLeaseSubscriptionAccess(
            Lease lease,
            Organization organization) {

        SubscriptionAccessScope scope =
                getSubscriptionAccessScope(organization);

        if (!scope.isRestricted()) {
            return;
        }

        if (lease == null
                || lease.getId() == null
                || lease.getUnit() == null
                || lease.getUnit().getProperty() == null
                || lease.getTenant() == null
                || !scope.allowsLease(lease.getId())
                || !scope.allowsUnit(lease.getUnit().getId())
                || !scope.allowsProperty(
                        lease.getUnit().getProperty().getId())
                || !scope.allowsTenant(lease.getTenant().getId())) {

            throw new ResourceNotFoundException("Lease not found");
        }
    }

    private Page<Lease> getOwnerLeasePage(
            Specification<Lease> specification,
            SubscriptionAccessScope scope,
            Pageable pageable) {
    	if (scope == null) {
    	    throw new AccessDeniedException(
    	            "Subscription access could not be verified");
    	}

        List<Lease> filteredLeases =
                leaseRepository.findAll(specification)
                        .stream()
                        .filter(lease ->
                                isLeaseAllowedByScope(lease, scope))
                        .collect(Collectors.toList());

        long offset = pageable.getOffset();

        if (offset >= filteredLeases.size()) {
            return new PageImpl<>(
                    List.of(),
                    pageable,
                    filteredLeases.size());
        }

        int start = (int) offset;
        int end = Math.min(
                start + pageable.getPageSize(),
                filteredLeases.size());

        return new PageImpl<>(
                filteredLeases.subList(start, end),
                pageable,
                filteredLeases.size());
    }

    private boolean isLeaseAllowedByScope(
            Lease lease,
            SubscriptionAccessScope scope) {

        return lease != null
                && lease.getId() != null
                && lease.getUnit() != null
                && lease.getUnit().getProperty() != null
                && lease.getTenant() != null
                && scope.allowsLease(lease.getId())
                && scope.allowsUnit(lease.getUnit().getId())
                && scope.allowsProperty(
                        lease.getUnit().getProperty().getId())
                && scope.allowsTenant(lease.getTenant().getId());
    }

    // =========================================================
    // LOCK UNIT
    // =========================================================

    private Unit lockUnit(Long unitId) {

        if (unitId == null) {
            throw new BadRequestException("Unit is required");
        }

        return unitRepository.findByIdForUpdate(unitId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Unit not found"));
    }

    // =========================================================
    // CURRENT USER
    // =========================================================

    private User getCurrentUser(String email) {

        if (email == null || email.trim().isEmpty()) {
            throw new AccessDeniedException(
                    "User is not authenticated");
        }

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));
    }

    // =========================================================
    // OWNER / MANAGER VALIDATION
    // =========================================================

    private void verifyOwner(User user) {

        if (user == null || user.getRole() == null) {
            throw new AccessDeniedException(
                    "Only an owner or manager can manage leases");
        }

        RoleType role = user.getRole().getName();

        if (role != RoleType.OWNER && role != RoleType.MANAGER) {
            throw new AccessDeniedException(
                    "Only an owner or manager can manage leases");
        }
    }

    // =========================================================
    // ACTIVE ORGANIZATION
    // =========================================================

    private Organization getActiveOrganization(User user) {

        Organization organization = user.getOrganization();

        if (organization == null) {
            throw new BadRequestException(
                    "User is not associated with an organization");
        }

        if (organization.getStatus() != OrganizationStatus.ACTIVE) {
            throw new BadRequestException(
                    "Organization is not active");
        }

        return organization;
    }

    // =========================================================
    // UNIT OWNERSHIP VALIDATION
    // =========================================================

    private void validateUnitOwnership(
            Unit unit,
            User user,
            Organization organization) {

        if (unit == null) {
            throw new ResourceNotFoundException("Unit not found");
        }

        if (user == null) {
            throw new AccessDeniedException(
                    "User is not authenticated");
        }

        if (organization == null) {
            throw new BadRequestException(
                    "Organization is required");
        }

        UnitOwnership ownership =
                unitOwnershipRepository
                        .findByUnitAndUserAndStatus(
                                unit,
                                user,
                                UnitOwnershipStatus.ACTIVE)
                        .orElseThrow(() ->
                                new ResourceNotFoundException("Unit not found"));

        if (ownership.getOrganization() == null
                || !ownership.getOrganization().getId()
                        .equals(organization.getId())) {

            throw new ResourceNotFoundException("Unit not found");
        }
    }

    // =========================================================
    // LEASE OWNERSHIP VALIDATION
    // =========================================================

    private void validateLeaseOwnership(
            Lease lease,
            User user,
            Organization organization) {

        if (lease == null || lease.getUnit() == null) {
            throw new ResourceNotFoundException("Lease not found");
        }

        validateUnitOwnership(
                lease.getUnit(),
                user,
                organization);
    }

    // =========================================================
    // TENANT ORGANIZATION VALIDATION
    // =========================================================

    private void validateTenantOrganizationOwnership(
            Tenant tenant,
            Organization organization) {

        if (tenant == null || tenant.getId() == null
                || organization == null || organization.getId() == null) {

            throw new ResourceNotFoundException("Tenant not found");
        }

        boolean belongsToOrganization = tenantRepository
                .findByIdAndOrganizationAndOwnershipStatus(
                        tenant.getId(),
                        organization.getId(),
                        UnitOwnershipStatus.ACTIVE)
                .isPresent();

        if (!belongsToOrganization) {
            throw new ResourceNotFoundException("Tenant not found");
        }
    }

    // =========================================================
    // TENANT / UNIT VALIDATION
    // =========================================================

    private void validateTenantBelongsToUnit(
            Tenant tenant,
            Unit unit) {

        if (tenant == null) {
            throw new ResourceNotFoundException("Tenant not found");
        }

        if (unit == null || unit.getProperty() == null) {
            throw new ResourceNotFoundException(
                    "Unit property not found");
        }

        Long tenantPropertyId = null;

        // New architecture: Tenant -> Unit -> Property.
        if (tenant.getUnit() != null
                && tenant.getUnit().getProperty() != null) {

            tenantPropertyId =
                    tenant.getUnit().getProperty().getId();
        }

        // Legacy migration fallback.
        if (tenantPropertyId == null && tenant.getProperty() != null) {
            tenantPropertyId = tenant.getProperty().getId();
        }

        Long unitPropertyId = unit.getProperty().getId();

        if (tenantPropertyId == null
                || unitPropertyId == null
                || !tenantPropertyId.equals(unitPropertyId)) {

            throw new BadRequestException(
                    "Tenant does not belong to this property");
        }

        if (tenant.getUnit() != null
                && tenant.getUnit().getId() != null
                && !tenant.getUnit().getId().equals(unit.getId())) {

            throw new BadRequestException(
                    "Tenant is assigned to another unit");
        }
    }

    // =========================================================
    // LEASE DATE VALIDATION
    // =========================================================

    private void validateLeaseDates(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate == null || endDate == null) {
            throw new BadRequestException(
                    "Lease start date and end date are required");
        }

        if (endDate.isBefore(startDate)) {
            throw new BadRequestException(
                    "Lease end date cannot be before start date");
        }
    }

    // =========================================================
    // RESPONSE MAPPING
    // =========================================================

    private LeaseResponseDTO convertToResponse(Lease lease) {

        if (lease == null) {
            throw new ResourceNotFoundException("Lease not found");
        }

        LeaseResponseDTO response =
                modelMapper.map(lease, LeaseResponseDTO.class);

        response.setId(lease.getId());

        Unit unit = lease.getUnit();

        if (unit != null) {
            response.setUnitId(unit.getId());
            response.setUnitNumber(unit.getUnitNumber());
            response.setFloorNumber(unit.getFloorNumber());

            if (unit.getProperty() != null) {
                response.setPropertyId(unit.getProperty().getId());
                response.setPropertyName(
                        unit.getProperty().getPropertyName());
            }
        }

        Tenant tenant = lease.getTenant();

        if (tenant != null) {
            response.setTenantId(tenant.getId());

            String firstName = tenant.getFirstName() == null
                    ? "" : tenant.getFirstName().trim();

            String lastName = tenant.getLastName() == null
                    ? "" : tenant.getLastName().trim();

            response.setTenantName(
                    (firstName + " " + lastName).trim());

            response.setTenantEmail(tenant.getEmail());
            response.setTenantPhone(tenant.getPhone());
        }

        response.setMonthlyRent(lease.getMonthlyRent());
        response.setSecurityDeposit(lease.getSecurityDeposit());
        response.setStartDate(lease.getStartDate());
        response.setEndDate(lease.getEndDate());
        response.setStatus(lease.getStatus());

        return response;
    }
}