
package com.RentFlow.service.Impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
import com.RentFlow.service.SubscriptionLimitService;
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
    private final SubscriptionLimitService subscriptionLimitService;

    public LeaseServiceImpl(
            LeaseRepository leaseRepository,
            TenantRepository tenantRepository,
            UnitRepository unitRepository,
            UnitOwnershipRepository unitOwnershipRepository,
            UserRepository userRepository,
            PaymentRepository paymentRepository,
            NotificationOutboxService notificationOutboxService,
            ModelMapper modelMapper,
            SubscriptionLimitService subscriptionLimitService) {

        this.leaseRepository = leaseRepository;
        this.tenantRepository = tenantRepository;
        this.unitRepository = unitRepository;
        this.unitOwnershipRepository = unitOwnershipRepository;
        this.userRepository = userRepository;
        this.paymentRepository = paymentRepository;
        this.notificationOutboxService = notificationOutboxService;
        this.modelMapper = modelMapper;
        this.subscriptionLimitService = subscriptionLimitService;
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

        Organization organization =
                getActiveOrganization(owner);
       
        if (request == null) {
            throw new BadRequestException(
                    "Lease request is required");
        }

        if (request.getUnitId() == null) {
            throw new BadRequestException(
                    "Unit is required");
        }

        if (request.getTenantId() == null) {
            throw new BadRequestException(
                    "Tenant is required");
        }

        validateLeaseDates(
                request.getStartDate(),
                request.getEndDate());

        /*
         * -----------------------------------------------------
         * LOCK TENANT
         * -----------------------------------------------------
         *
         * Lock the tenant before checking whether the tenant
         * already has an active lease.
         *
         * This prevents concurrent requests from assigning
         * the same tenant to multiple active leases.
         */
        Tenant tenant =
                tenantRepository
                        .findByIdForUpdate(
                                request.getTenantId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Tenant not found"));

        if (tenant.getStatus() !=
                TenantStatus.ACTIVE) {

            throw new BadRequestException(
                    "Tenant is not active");
        }

        /*
         * -----------------------------------------------------
         * LOCK UNIT
         * -----------------------------------------------------
         *
         * The unit is locked before checking its status and
         * active lease.
         */
        Unit unit =
                unitRepository
                        .findByIdForUpdate(
                                request.getUnitId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Unit not found"));

        /*
         * UnitOwnership is the authoritative authorization
         * mechanism for the new unit-level architecture.
         */
        validateUnitOwnership(
                unit,
                owner,
                organization);

        /*
         * Tenant must belong to the same property and,
         * when already assigned, to the exact same unit.
         */
        validateTenantBelongsToUnit(
                tenant,
                unit);

        /*
         * Only AVAILABLE units can receive a new active lease.
         */
        if (unit.getStatus() !=
                UnitStatus.AVAILABLE) {

            throw new BadRequestException(
                    "Unit is not available for lease");
        }

        /*
         * Recheck active lease after obtaining the lock.
         */
        if (leaseRepository
                .existsByUnitAndStatus(
                        unit,
                        LeaseStatus.ACTIVE)) {

            throw new BadRequestException(
                    "Unit already has an active lease");
        }

        /*
         * Tenant may have only one active lease.
         */
        if (leaseRepository
                .findByTenantAndStatus(
                        tenant,
                        LeaseStatus.ACTIVE)
                .isPresent()) {

            throw new BadRequestException(
                    "Tenant already has an active lease");
        }

        Lease lease = new Lease();

        if (unit.getProperty() == null) {
            throw new ResourceNotFoundException(
                    "Property not found for selected unit");
        }

        lease.setProperty(unit.getProperty());
        lease.setUnit(unit);
        lease.setTenant(tenant);
        lease.setMonthlyRent(
                request.getMonthlyRent());

        lease.setSecurityDeposit(
                request.getSecurityDeposit());

        lease.setStartDate(
                request.getStartDate());

        lease.setEndDate(
                request.getEndDate());

        lease.setStatus(
                LeaseStatus.ACTIVE);

        Lease savedLease =
                leaseRepository.saveAndFlush(
                        lease);
        /*
         * Create a pending security-deposit payment for the lease.
         * It is saved in the same transaction as the lease.
         */
        if (savedLease.getSecurityDeposit() != null
                && savedLease.getSecurityDeposit().signum() > 0) {

            List<Payment> previousDeposits =
                    paymentRepository.findByLease_TenantAndLease_UnitAndPaymentType(
                            tenant,
                            unit,
                            PaymentType.SECURITY_DEPOSIT
                    );

            BigDecimal retainedDeposit = previousDeposits.stream()
                    .filter(payment -> payment.getStatus() == PaymentStatus.PAID)
                    .map(Payment::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal depositShortfall =
                    savedLease.getSecurityDeposit().subtract(retainedDeposit);

            if (depositShortfall.signum() > 0) {

                Payment depositPayment = new Payment();
                depositPayment.setLease(savedLease);
                depositPayment.setAmount(depositShortfall);
                depositPayment.setPaymentType(PaymentType.SECURITY_DEPOSIT);
                depositPayment.setDueDate(savedLease.getStartDate());
                depositPayment.setPaymentDate(null);
                depositPayment.setStatus(PaymentStatus.PENDING);
                depositPayment.setPaymentMethod(null);
                depositPayment.setTransactionReference(null);

                paymentRepository.saveAndFlush(depositPayment);
            }
        }
        /*
         * IMPORTANT:
         *
         * Lease controls occupancy.
         *
         * Tenant creation does NOT make the unit occupied.
         *
         * Active lease -> OCCUPIED.
         */
        unit.setStatus(
                UnitStatus.OCCUPIED);

        unitRepository.saveAndFlush(
                unit);

        return convertToResponse(
                savedLease);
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

        Organization organization =
                getActiveOrganization(owner);

        Lease lease =
                leaseRepository
                        .findById(leaseId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Lease not found"));

        validateLeaseOwnership(
                lease,
                owner,
                organization);

        return convertToResponse(
                lease);
    }

    // =========================================================
    // GET ALL OWNER LEASES
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public Page<LeaseResponseDTO> getMyLeases(
            String email,
            Pageable pageable) {

        User owner = getCurrentUser(email);

        verifyOwner(owner);

        getActiveOrganization(owner);

        Page<Lease> leases =
                leaseRepository.findAll(
                        LeaseSpecification.filterLeases(
                                owner,
                                null,
                                null,
                                null,
                                null),
                        pageable);

        return leases.map(
                this::convertToResponse);
    }

    // =========================================================
    // GET LEASES BY STATUS
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public Page<LeaseResponseDTO> getMyLeasesByStatus(
            String email,
            LeaseStatus status,
            Pageable pageable) {

        User owner = getCurrentUser(email);

        verifyOwner(owner);

        getActiveOrganization(owner);

        if (status == null) {

            throw new BadRequestException(
                    "Lease status is required");
        }

        Page<Lease> leases =
                leaseRepository.findAll(
                        LeaseSpecification.filterLeases(
                                owner,
                                null,
                                status,
                                null,
                                null),
                        pageable);

        return leases.map(
                this::convertToResponse);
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

        Organization organization =
                getActiveOrganization(owner);

        if (request == null) {
            throw new BadRequestException(
                    "Lease update request is required");
        }

        Lease lease =
                leaseRepository
                        .findById(leaseId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Lease not found"));

        validateLeaseOwnership(
                lease,
                owner,
                organization);

        /*
         * Historical leases must not be modified.
         */
        if (lease.getStatus() ==
                LeaseStatus.TERMINATED) {

            throw new BadRequestException(
                    "Terminated lease cannot be updated");
        }

        Unit currentUnit =
                lease.getUnit();

        Tenant currentTenant =
                lease.getTenant();

        if (currentUnit == null) {
            throw new ResourceNotFoundException(
                    "Unit not found for lease");
        }

        if (currentTenant == null) {
            throw new ResourceNotFoundException(
                    "Tenant not found for lease");
        }

        /*
         * -----------------------------------------------------
         * TENANT LOCK
         * -----------------------------------------------------
         *
         * Lock the tenant involved in this lease update.
         *
         * If tenant is changed, the new tenant will also be
         * locked below.
         */
        Tenant lockedCurrentTenant =
                tenantRepository
                        .findByIdForUpdate(
                                currentTenant.getId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Tenant not found"));

        currentTenant =
                lockedCurrentTenant;

        /*
         * -----------------------------------------------------
         * UNIT CHANGE
         * -----------------------------------------------------
         *
         * If changing the unit, lock BOTH units.
         *
         * Locks are acquired in deterministic ID order to
         * reduce deadlock risk when two transactions move
         * leases between the same units.
         */
        if (request.getUnitId() != null &&
                !request.getUnitId()
                        .equals(currentUnit.getId())) {

            Long currentUnitId =
                    currentUnit.getId();

            Long newUnitId =
                    request.getUnitId();

            Unit firstLockedUnit;

            Unit secondLockedUnit;

            if (currentUnitId < newUnitId) {

                firstLockedUnit =
                        lockUnit(currentUnitId);

                secondLockedUnit =
                        lockUnit(newUnitId);

            } else {

                firstLockedUnit =
                        lockUnit(newUnitId);

                secondLockedUnit =
                        lockUnit(currentUnitId);
            }

            Unit newUnit;

            if (firstLockedUnit.getId()
                    .equals(newUnitId)) {

                newUnit =
                        firstLockedUnit;

            } else {

                newUnit =
                        secondLockedUnit;
            }

            /*
             * The current unit is also locked because one of
             * the two locked units is the existing unit.
             */
            if (firstLockedUnit.getId()
                    .equals(currentUnitId)) {

                currentUnit =
                        firstLockedUnit;

            } else {

                currentUnit =
                        secondLockedUnit;
            }

            validateUnitOwnership(
                    newUnit,
                    owner,
                    organization);

            if (newUnit.getStatus() !=
                    UnitStatus.AVAILABLE) {

                throw new BadRequestException(
                        "New unit is not available");
            }

            if (leaseRepository
                    .existsByUnitAndStatus(
                            newUnit,
                            LeaseStatus.ACTIVE)) {

                throw new BadRequestException(
                        "New unit already has an active lease");
            }

            /*
             * Existing tenant must be valid for the new unit.
             */
            validateTenantBelongsToUnit(
                    currentTenant,
                    newUnit);

            /*
             * Old unit becomes AVAILABLE.
             */
            currentUnit.setStatus(
                    UnitStatus.AVAILABLE);

            /*
             * New unit becomes OCCUPIED.
             */
            newUnit.setStatus(
                    UnitStatus.OCCUPIED);

            if (newUnit.getProperty() == null) {
                throw new ResourceNotFoundException(
                        "Property not found for selected unit");
            }

            lease.setProperty(newUnit.getProperty());
            lease.setUnit(newUnit);

            unitRepository.saveAndFlush(
                    currentUnit);

            unitRepository.saveAndFlush(
                    newUnit);

            currentUnit = newUnit;
        }

        /*
         * -----------------------------------------------------
         * TENANT CHANGE
         * -----------------------------------------------------
         */
        if (request.getTenantId() != null &&
                !request.getTenantId()
                        .equals(currentTenant.getId())) {

            /*
             * Lock the new tenant before checking active lease.
             */
            Tenant newTenant =
                    tenantRepository
                            .findByIdForUpdate(
                                    request.getTenantId())
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "Tenant not found"));

            if (newTenant.getStatus() !=
                    TenantStatus.ACTIVE) {

                throw new BadRequestException(
                        "Tenant is not active");
            }

            validateTenantBelongsToUnit(
                    newTenant,
                    currentUnit);

            if (leaseRepository
                    .findByTenantAndStatus(
                            newTenant,
                            LeaseStatus.ACTIVE)
                    .isPresent()) {

                throw new BadRequestException(
                        "Tenant already has an active lease");
            }

            lease.setTenant(
                    newTenant);
        }

        /*
         * -----------------------------------------------------
         * MONTHLY RENT
         * -----------------------------------------------------
         */
        if (request.getMonthlyRent() != null) {

            if (request.getMonthlyRent()
                    .signum() < 0) {

                throw new BadRequestException(
                        "Monthly rent cannot be negative");
            }

            lease.setMonthlyRent(
                    request.getMonthlyRent());
        }

        /*
         * -----------------------------------------------------
         * SECURITY DEPOSIT
         * -----------------------------------------------------
         */
        if (request.getSecurityDeposit() != null) {

            if (request.getSecurityDeposit()
                    .signum() < 0) {

                throw new BadRequestException(
                        "Security deposit cannot be negative");
            }

            lease.setSecurityDeposit(
                    request.getSecurityDeposit());
        }

        /*
         * -----------------------------------------------------
         * START DATE
         * -----------------------------------------------------
         */
        if (request.getStartDate() != null) {

            lease.setStartDate(
                    request.getStartDate());
        }

        /*
         * -----------------------------------------------------
         * END DATE
         * -----------------------------------------------------
         */
        if (request.getEndDate() != null) {

            lease.setEndDate(
                    request.getEndDate());
        }

        validateLeaseDates(
                lease.getStartDate(),
                lease.getEndDate());

        Lease updatedLease =
                leaseRepository.saveAndFlush(
                        lease);

        return convertToResponse(
                updatedLease);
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

    Organization organization =
            getActiveOrganization(owner);

    // Check that the organization's subscription is active.
    subscriptionLimitService.checkSubscriptionActive(
            organization.getId());

    Lease lease =
            leaseRepository
                    .findById(leaseId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Lease not found"));

    validateLeaseOwnership(
            lease,
            owner,
            organization);

    if (lease.getStatus() ==
            LeaseStatus.ACTIVE) {

        throw new BadRequestException(
                "Lease is already active");
    }

    if (lease.getStatus() ==
            LeaseStatus.TERMINATED) {

        throw new BadRequestException(
                "Terminated lease cannot be activated");
    }

    Unit unit =
            lease.getUnit();

    Tenant tenant =
            lease.getTenant();

    if (unit == null) {
        throw new ResourceNotFoundException(
                "Unit not found for lease");
    }

    if (tenant == null) {
        throw new ResourceNotFoundException(
                "Tenant not found for lease");
    }

    /*
     * Lock tenant first.
     */
    Tenant lockedTenant =
            tenantRepository
                    .findByIdForUpdate(
                            tenant.getId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Tenant not found"));

    /*
     * Lock unit after tenant.
     */
    Unit lockedUnit =
            unitRepository
                    .findByIdForUpdate(
                            unit.getId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Unit not found"));

    validateUnitOwnership(
            lockedUnit,
            owner,
            organization);

    if (lockedTenant.getStatus() !=
            TenantStatus.ACTIVE) {

        throw new BadRequestException(
                "Tenant is not active");
    }

    if (lockedUnit.getStatus() !=
            UnitStatus.AVAILABLE) {

        throw new BadRequestException(
                "Unit is not available");
    }

    /*
     * Recheck active lease after locking.
     */
    if (leaseRepository
            .existsByUnitAndStatus(
                    lockedUnit,
                    LeaseStatus.ACTIVE)) {

        throw new BadRequestException(
                "Unit already has an active lease");
    }

    if (leaseRepository
            .findByTenantAndStatus(
                    lockedTenant,
                    LeaseStatus.ACTIVE)
            .isPresent()) {

        throw new BadRequestException(
                "Tenant already has an active lease");
    }

    validateTenantBelongsToUnit(
            lockedTenant,
            lockedUnit);

    validateLeaseDates(
            lease.getStartDate(),
            lease.getEndDate());

    if (lockedUnit.getProperty() == null) {
        throw new ResourceNotFoundException(
                "Property not found for selected unit");
    }

    lease.setProperty(lockedUnit.getProperty());
    lease.setTenant(lockedTenant);
    lease.setUnit(lockedUnit);
    lease.setStatus(LeaseStatus.ACTIVE);

    /*
     * Active lease means occupied.
     */
    lockedUnit.setStatus(
            UnitStatus.OCCUPIED);

    unitRepository.saveAndFlush(
            lockedUnit);

    Lease activatedLease =
            leaseRepository.saveAndFlush(
                    lease);

    return convertToResponse(
            activatedLease);
}

    
    
    
    @Override
    @Transactional
    public void updateExpiredLeases() {

        LocalDate today = LocalDate.now();

        List<Lease> expiredCandidates =
                leaseRepository.findByStatusAndEndDateBefore(
                        LeaseStatus.ACTIVE,
                        today);

        for (Lease candidate : expiredCandidates) {

            if (candidate.getUnit() == null
                    || candidate.getUnit().getId() == null) {
                continue;
            }

            // Serialize lifecycle changes for this unit.
            Unit lockedUnit =
                    unitRepository.findByIdForUpdate(
                            candidate.getUnit().getId())
                            .orElse(null);

            if (lockedUnit == null) {
                continue;
            }

            // Re-read and validate after acquiring the unit lock.
            Lease lease =
                    leaseRepository.findById(candidate.getId())
                            .orElse(null);

            if (lease == null
                    || lease.getStatus() != LeaseStatus.ACTIVE
                    || lease.getEndDate() == null
                    || !lease.getEndDate().isBefore(today)) {
                continue;
            }

            lease.setStatus(LeaseStatus.EXPIRED);
            leaseRepository.saveAndFlush(lease);

            // Do not mark a unit available if another active lease
            // still exists, or overwrite a maintenance/inactive state.
            boolean anotherActiveLeaseExists =
                    leaseRepository.existsByUnitAndStatus(
                            lockedUnit,
                            LeaseStatus.ACTIVE);

            if (!anotherActiveLeaseExists
                    && lockedUnit.getStatus() == UnitStatus.OCCUPIED) {

                lockedUnit.setStatus(UnitStatus.AVAILABLE);
                unitRepository.saveAndFlush(lockedUnit);
            }
        }
    }

    @Override
    @Transactional
    public void sendLeaseExpiryNotifications() {

        LocalDate today = LocalDate.now();

        int[] reminderDays = {30, 7, 1};

        for (int days : reminderDays) {

            LocalDate targetDate = today.plusDays(days);

            List<Lease> leases =
                    leaseRepository.findByStatusAndEndDate(
                            LeaseStatus.ACTIVE,
                            targetDate);

            for (Lease lease : leases) {

                if (lease.getUnit() == null
                        || lease.getUnit().getProperty() == null) {
                    continue;
                }

                String unitNumber =
                        lease.getUnit().getUnitNumber();

                String propertyName =
                        lease.getUnit().getProperty().getPropertyName();

                String title = "Lease expiry reminder";

                String message =
                        "The lease for unit " + unitNumber
                        + " at " + propertyName
                        + " expires in " + days
                        + (days == 1 ? " day." : " days.");

                // Notify the tenant's linked user account, if present.
                if (lease.getTenant() != null
                        && lease.getTenant().getUser() != null
                        && lease.getTenant().getUser().getId() != null) {

                    Long tenantUserId =
                            lease.getTenant().getUser().getId();

                    notificationOutboxService.enqueue(
                            "lease-expiry-" + lease.getId()
                                    + "-" + days + "-tenant",
                            tenantUserId,
                            NotificationType.LEASE_EXPIRING,
                            title,
                            message);
                }

                // Notify the legacy property owner, if present.
                if (lease.getUnit().getProperty().getOwner() != null
                        && lease.getUnit().getProperty()
                                .getOwner().getId() != null) {

                    Long ownerUserId =
                            lease.getUnit().getProperty()
                                    .getOwner().getId();

                    notificationOutboxService.enqueue(
                            "lease-expiry-" + lease.getId()
                                    + "-" + days + "-owner",
                            ownerUserId,
                            NotificationType.LEASE_EXPIRING,
                            title,
                            message);
                }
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

    Organization organization =
            getActiveOrganization(owner);

    Lease lease =
            leaseRepository
                    .findById(leaseId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Lease not found"));

    validateLeaseOwnership(
            lease,
            owner,
            organization);

    if (lease.getStatus() != LeaseStatus.ACTIVE) {
        throw new BadRequestException(
                "Only active leases can be terminated");
    }

    Unit unit = lease.getUnit();

    Tenant tenant = lease.getTenant();

    if (unit == null) {
        throw new ResourceNotFoundException(
                "Unit not found for lease");
    }

    if (tenant == null) {
        throw new ResourceNotFoundException(
                "Tenant not found for lease");
    }

    /*
     * Lock tenant first.
     */
    tenantRepository
            .findByIdForUpdate(tenant.getId())
            .orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Tenant not found"));

    /*
     * Lock unit second.
     */
    Unit lockedUnit =
            unitRepository
                    .findByIdForUpdate(unit.getId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Unit not found"));

    validateUnitOwnership(
            lockedUnit,
            owner,
            organization);

    /*
     * Terminate the lease first.
     */
    lease.setStatus(LeaseStatus.TERMINATED);

    leaseRepository.saveAndFlush(lease);

    /*
     * Check whether another active lease exists
     * for the same unit.
     */
    boolean anotherActiveLeaseExists =
            leaseRepository.existsByUnitAndStatus(
                    lockedUnit,
                    LeaseStatus.ACTIVE);

    /*
     * Make the unit available only when:
     * 1. No other active lease exists.
     * 2. The unit is currently occupied.
     *
     * Preserve other statuses such as MAINTENANCE.
     */
    if (!anotherActiveLeaseExists
            && lockedUnit.getStatus() == UnitStatus.OCCUPIED) {

        lockedUnit.setStatus(UnitStatus.AVAILABLE);

        unitRepository.saveAndFlush(lockedUnit);
    }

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

        User user =
                getCurrentUser(email);

        Tenant tenant =
                tenantRepository
                        .findByUser(user)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Tenant profile not found"));

        Page<Lease> leases =
                leaseRepository
                        .findByTenant(
                                tenant,
                                pageable);

        return leases.map(
                this::convertToResponse);
    }

    // =========================================================
    // GET ACTIVE TENANT LEASE
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public LeaseResponseDTO getMyActiveLease(
            String email) {

        User user =
                getCurrentUser(email);

        Tenant tenant =
                tenantRepository
                        .findByUser(user)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Tenant profile not found"));

        Lease lease =
                leaseRepository
                        .findByTenantAndStatus(
                                tenant,
                                LeaseStatus.ACTIVE)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Active lease not found"));

        return convertToResponse(
                lease);
    }

    // =========================================================
    // FILTER LEASES
    // =========================================================

    @Override
    @Transactional(readOnly = true)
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

        Page<Lease> leases =
                leaseRepository.findAll(
                        LeaseSpecification.filterLeases(
                                owner,
                                search,
                                status,
                                startDate,
                                endDate),
                        pageable);

        return leases.map(
                this::convertToResponse);
    }

    // =========================================================
    // LOCK UNIT
    // =========================================================
    //
    // Used by unit-change logic.
    //
    // All unit locks are obtained through the repository's
    // PESSIMISTIC_WRITE query.
    // =========================================================

    private Unit lockUnit(
            Long unitId) {

        if (unitId == null) {

            throw new BadRequestException(
                    "Unit is required");
        }

        return unitRepository
                .findByIdForUpdate(unitId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Unit not found"));
    }

    // =========================================================
    // CURRENT USER
    // =========================================================

    private User getCurrentUser(
            String email) {

        if (email == null ||
                email.trim().isEmpty()) {

            throw new AccessDeniedException(
                    "User is not authenticated");
        }

        return userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"));
    }

    // =========================================================
    // OWNER VALIDATION
    // =========================================================

    private void verifyOwner(
            User user) {

        if (user == null ||
                user.getRole() == null ||
                user.getRole().getName()
                        != RoleType.OWNER) {

            throw new AccessDeniedException(
                    "Only an owner can manage leases");
        }
    }

    // =========================================================
    // ACTIVE ORGANIZATION
    // =========================================================

    private Organization getActiveOrganization(
            User user) {

        Organization organization =
                user.getOrganization();

        if (organization == null) {

            throw new BadRequestException(
                    "User is not associated with an organization");
        }

        if (organization.getStatus()
                != OrganizationStatus.ACTIVE) {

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

            throw new ResourceNotFoundException(
                    "Unit not found");
        }

        if (user == null) {

            throw new AccessDeniedException(
                    "User is not authenticated");
        }

        if (organization == null) {

            throw new BadRequestException(
                    "Organization is required");
        }

        /*
         * UnitOwnership is authoritative for unit-level
         * ownership.
         */
        UnitOwnership ownership =
                unitOwnershipRepository
                        .findByUnitAndUserAndStatus(
                                unit,
                                user,
                                UnitOwnershipStatus.ACTIVE)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Unit not found"));

        /*
         * Defense-in-depth organization isolation.
         */
        if (ownership.getOrganization() == null ||
                ownership.getOrganization().getId() == null ||
                !ownership.getOrganization()
                        .getId()
                        .equals(
                                organization.getId())) {

            throw new ResourceNotFoundException(
                    "Unit not found");
        }
    }

    // =========================================================
    // LEASE OWNERSHIP VALIDATION
    // =========================================================

    private void validateLeaseOwnership(
            Lease lease,
            User user,
            Organization organization) {

        if (lease == null ||
                lease.getUnit() == null) {

            throw new ResourceNotFoundException(
                    "Lease not found");
        }

        validateUnitOwnership(
                lease.getUnit(),
                user,
                organization);
    }

    // =========================================================
    // TENANT / UNIT VALIDATION
    // =========================================================

    private void validateTenantBelongsToUnit(
            Tenant tenant,
            Unit unit) {

        if (tenant == null) {

            throw new ResourceNotFoundException(
                    "Tenant not found");
        }

        if (unit == null ||
                unit.getProperty() == null) {

            throw new ResourceNotFoundException(
                    "Unit property not found");
        }

        Long tenantPropertyId = null;

        /*
         * NEW ARCHITECTURE:
         *
         * Tenant -> Unit -> Property
         */
        if (tenant.getUnit() != null &&
                tenant.getUnit().getProperty() != null) {

            tenantPropertyId =
                    tenant.getUnit()
                            .getProperty()
                            .getId();
        }

        /*
         * LEGACY MIGRATION FALLBACK:
         *
         * Existing tenant records may still have property_id.
         */
        if (tenantPropertyId == null &&
                tenant.getProperty() != null) {

            tenantPropertyId =
                    tenant.getProperty().getId();
        }

        Long unitPropertyId =
                unit.getProperty().getId();

        if (tenantPropertyId == null ||
                unitPropertyId == null ||
                !tenantPropertyId.equals(
                        unitPropertyId)) {

            throw new BadRequestException(
                    "Tenant does not belong to this property");
        }

        /*
         * If the tenant is already assigned to another unit,
         * it cannot be leased into this unit.
         */
        if (tenant.getUnit() != null &&
                tenant.getUnit().getId() != null &&
                !tenant.getUnit()
                        .getId()
                        .equals(unit.getId())) {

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

        if (startDate == null ||
                endDate == null) {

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

    private LeaseResponseDTO convertToResponse(
            Lease lease) {

        if (lease == null) {

            throw new ResourceNotFoundException(
                    "Lease not found");
        }

        LeaseResponseDTO response =
                modelMapper.map(
                        lease,
                        LeaseResponseDTO.class);

        response.setId(
                lease.getId());

        Unit unit =
                lease.getUnit();

        if (unit != null) {

            response.setUnitId(
                    unit.getId());

            response.setUnitNumber(
                    unit.getUnitNumber());

            response.setFloorNumber(
                    unit.getFloorNumber());

            if (unit.getProperty() != null) {

                response.setPropertyId(
                        unit.getProperty().getId());

                response.setPropertyName(
                        unit.getProperty()
                                .getPropertyName());
            }
        }

        Tenant tenant =
                lease.getTenant();

        if (tenant != null) {

            response.setTenantId(
                    tenant.getId());

            String firstName =
                    tenant.getFirstName() == null
                            ? ""
                            : tenant.getFirstName().trim();

            String lastName =
                    tenant.getLastName() == null
                            ? ""
                            : tenant.getLastName().trim();

            response.setTenantName(
                    (firstName + " " + lastName)
                            .trim());

            response.setTenantEmail(
                    tenant.getEmail());

            response.setTenantPhone(
                    tenant.getPhone());
        }

        response.setMonthlyRent(
                lease.getMonthlyRent());

        response.setSecurityDeposit(
                lease.getSecurityDeposit());

        response.setStartDate(
                lease.getStartDate());

        response.setEndDate(
                lease.getEndDate());

        response.setStatus(
                lease.getStatus());

        return response;
    }
}
