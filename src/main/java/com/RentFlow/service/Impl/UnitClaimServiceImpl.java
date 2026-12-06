package com.RentFlow.service.Impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import com.RentFlow.service.SubscriptionLimitService;
import javax.persistence.EntityManager;
import javax.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.request.CreateUnitClaimRequestDTO;
import com.RentFlow.dto.response.PageResponseDTO;
import com.RentFlow.dto.response.UnitClaimResponseDTO;
import com.RentFlow.entity.Organization;
import com.RentFlow.entity.Property;
import com.RentFlow.entity.Tenant;
import com.RentFlow.entity.Unit;
import com.RentFlow.entity.UnitClaim;
import com.RentFlow.entity.UnitOwnership;
import com.RentFlow.entity.User;
import com.RentFlow.enums.LeaseStatus;
import com.RentFlow.enums.OrganizationStatus;
import com.RentFlow.enums.RoleType;
import com.RentFlow.enums.TenantStatus;
import com.RentFlow.enums.UnitClaimStatus;
import com.RentFlow.enums.UnitOwnershipStatus;
import com.RentFlow.exception.BadRequestException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.LeaseRepository;
import com.RentFlow.repository.TenantRepository;
import com.RentFlow.repository.UnitClaimRepository;
import com.RentFlow.repository.UnitOwnershipRepository;
import com.RentFlow.repository.UnitRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.UnitClaimService;
import com.RentFlow.specification.UnitClaimSpecification;

@Service
public class UnitClaimServiceImpl implements UnitClaimService {

    private final UnitClaimRepository unitClaimRepository;
    private final UnitRepository unitRepository;
    private final UnitOwnershipRepository unitOwnershipRepository;
    private final TenantRepository tenantRepository;
    private final LeaseRepository leaseRepository;
    private final UserRepository userRepository;
    private final EntityManager entityManager;
    private final SubscriptionLimitService subscriptionLimitService;

    public UnitClaimServiceImpl(
            UnitClaimRepository unitClaimRepository,
            UnitRepository unitRepository,
            UnitOwnershipRepository unitOwnershipRepository,
            TenantRepository tenantRepository,
            LeaseRepository leaseRepository,
            UserRepository userRepository,
            SubscriptionLimitService subscriptionLimitService,
            EntityManager entityManager) {

        this.unitClaimRepository = unitClaimRepository;
        this.unitRepository = unitRepository;
        this.unitOwnershipRepository = unitOwnershipRepository;
        this.tenantRepository = tenantRepository;
        this.leaseRepository = leaseRepository;
        this.userRepository = userRepository;
        this.entityManager = entityManager;
        this.subscriptionLimitService = subscriptionLimitService;
    }

    // =========================================================
    // CURRENT USER
    // =========================================================

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new org.springframework.security.access
                    .AccessDeniedException(
                            "User is not authenticated");
        }

        return userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"));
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

        if (organization.getStatus()
                != OrganizationStatus.ACTIVE) {

            throw new BadRequestException(
                    "Organization is not active");
        }

        return organization;
    }

    // =========================================================
    // CREATE CLAIM
    // =========================================================

    @Override
    @Transactional
    public UnitClaimResponseDTO createClaim(
            Long unitId,
            CreateUnitClaimRequestDTO request) {

        User currentUser = getCurrentUser();

        if (currentUser.getRole() == null
                || currentUser.getRole().getName()
                        != RoleType.OWNER) {

            throw new org.springframework.security.access
                    .AccessDeniedException(
                            "Only an owner can create a unit claim");
        }

        Organization organization =
                getActiveOrganization(currentUser);

        Unit unit = unitRepository
                .findByIdForUpdate(unitId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Unit not found"));

        Property property = unit.getProperty();

        if (property == null) {
            throw new ResourceNotFoundException(
                    "Property not found for unit");
        }

        if (unitOwnershipRepository
                .existsByUnitAndUserAndStatus(
                        unit,
                        currentUser,
                        UnitOwnershipStatus.ACTIVE)) {

            throw new BadRequestException(
                    "You already own this unit");
        }

        if (unitOwnershipRepository
                .existsByUnitAndOrganizationAndStatus(
                        unit,
                        organization,
                        UnitOwnershipStatus.ACTIVE)) {

            throw new BadRequestException(
                    "Your organization already owns this unit");
        }

        if (unitClaimRepository
                .existsByUnitAndRequestingOrganizationAndStatus(
                        unit,
                        organization,
                        UnitClaimStatus.PENDING)) {

            throw new BadRequestException(
                    "Your organization already has a pending claim for this unit");
        }

        if (leaseRepository.existsByUnitAndStatus(
                unit,
                LeaseStatus.ACTIVE)) {

            throw new BadRequestException(
                    "Unit has an active lease and cannot be claimed");
        }

        Tenant activeTenant = tenantRepository
                .findByUnitAndStatus(
                        unit,
                        TenantStatus.ACTIVE)
                .orElse(null);

        if (activeTenant != null) {
            throw new BadRequestException(
                    "Unit has an active tenant and cannot be claimed");
        }

        UnitClaim claim = new UnitClaim();

        claim.setUnit(unit);
        claim.setRequestingOrganization(organization);
        claim.setRequestingUser(currentUser);
        claim.setStatus(UnitClaimStatus.PENDING);

        if (request != null) {
            claim.setRequestMessage(
                    request.getRequestMessage());
        }

        UnitClaim savedClaim =
                unitClaimRepository.saveAndFlush(claim);

        return convertToResponse(savedClaim);
    }

    // =========================================================
    // MY CLAIMS
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<UnitClaimResponseDTO> getMyClaims() {

        User currentUser = getCurrentUser();

        Organization organization =
                getActiveOrganization(currentUser);

        return unitClaimRepository
                .findByRequestingOrganizationOrderByIdDesc(
                        organization)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // =========================================================
    // PENDING CLAIMS - SUPER ADMIN
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<UnitClaimResponseDTO> getPendingClaims() {

        User currentUser = getCurrentUser();

        verifySuperAdmin(currentUser);

        return unitClaimRepository
                .findByStatusOrderByIdDesc(
                        UnitClaimStatus.PENDING)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // =========================================================
    // APPROVE CLAIM - SUPER ADMIN
    //
    // POLICY A:
    // Only units with NO active ownership can be approved.
    // Existing ownership is never deactivated or transferred.
    // =========================================================


@Override
@Transactional
public UnitClaimResponseDTO approveClaim(
        Long claimId,
        String reviewMessage) {

    User currentUser = getCurrentUser();
    verifySuperAdmin(currentUser);

    // 1. Get the unit ID without loading the claim entity.
    Long unitId = unitClaimRepository
            .findUnitIdByClaimId(claimId)
            .orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Unit claim not found"));

    // 2. Always lock the unit first.
    Unit lockedUnit = unitRepository
            .findByIdForUpdate(unitId)
            .orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Unit not found"));

    // 3. Lock and load the latest claim state.
    UnitClaim claim = unitClaimRepository
            .findByIdForUpdate(claimId)
            .orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Unit claim not found"));

    // 4. Only pending claims can be approved.
    if (claim.getStatus() != UnitClaimStatus.PENDING) {
        throw new BadRequestException(
                "Only pending claims can be approved");
    }

    if (claim.getUnit() == null
            || !lockedUnit.getId().equals(
                    claim.getUnit().getId())) {
        throw new BadRequestException(
                "Claim unit has changed; reload the claim");
    }

    Organization organization =
            claim.getRequestingOrganization();

    if (organization == null
            || organization.getStatus()
                    != OrganizationStatus.ACTIVE) {
        throw new BadRequestException(
                "Requesting organization is missing or inactive");
    }

    User requestingUser = claim.getRequestingUser();

    if (requestingUser == null
            || requestingUser.getRole() == null
            || requestingUser.getRole().getName()
                    != RoleType.OWNER) {
        throw new BadRequestException(
                "Claim requester must be an owner");
    }

    // 5. An active lease or tenant blocks approval.
    if (leaseRepository.existsByUnitAndStatus(
            lockedUnit, LeaseStatus.ACTIVE)) {
        throw new BadRequestException(
                "Unit has an active lease and cannot be claimed");
    }

    Tenant activeTenant = tenantRepository
            .findByUnitAndStatus(
                    lockedUnit, TenantStatus.ACTIVE)
            .orElse(null);

    if (activeTenant != null) {
        throw new BadRequestException(
                "Unit has an active tenant and cannot be claimed");
    }


    // 6. Confirm the requesting user still belongs to
    //    the organization requesting the unit.
    if (requestingUser.getOrganization() == null
            || !organization.getId().equals(
                    requestingUser.getOrganization().getId())) {
        throw new BadRequestException(
                "Claim requester no longer belongs to the requesting organization");
    }

    // 7. Check the receiving organization's unit quota.
    //    The quota service must count active UnitOwnership
    //    records by organization, not property ownership.
    subscriptionLimitService.checkUnitLimit(
            organization.getId());

    // 8. Find any current active ownership.
    UnitOwnership activeOwnership =
            unitOwnershipRepository
                    .findByUnitAndStatus(
                            lockedUnit,
                            UnitOwnershipStatus.ACTIVE)
                    .orElse(null);

    // Do not allow a redundant transfer to the same organization.
    if (activeOwnership != null
            && activeOwnership.getOrganization() != null
            && organization.getId().equals(
                    activeOwnership.getOrganization().getId())) {
        throw new BadRequestException(
                "The requesting organization already owns this unit");
    }

    // 9. Preserve the previous ownership record as history.
    if (activeOwnership != null) {
        activeOwnership.setStatus(
                UnitOwnershipStatus.INACTIVE);
        activeOwnership.setEndDate(LocalDate.now());

        unitOwnershipRepository.saveAndFlush(
                activeOwnership);
    }

    // 10. Create the new active ownership.
    UnitOwnership newOwnership = new UnitOwnership();

    newOwnership.setUnit(lockedUnit);
    newOwnership.setOrganization(organization);
    newOwnership.setUser(requestingUser);
    newOwnership.setStatus(UnitOwnershipStatus.ACTIVE);
    newOwnership.setStartDate(LocalDate.now());
    newOwnership.setEndDate(null);
    newOwnership.setGrantedAt(LocalDateTime.now());

    unitOwnershipRepository.saveAndFlush(newOwnership);

    // Unit.owner is a legacy field used elsewhere in the
    // existing application. Keep it synchronized with the
    // new responsible user.
    lockedUnit.setOwner(requestingUser);
    unitRepository.saveAndFlush(lockedUnit);


    // 8. Approve the claim in the same transaction.
    claim.setStatus(UnitClaimStatus.APPROVED);
    claim.setReviewedBy(currentUser);
    claim.setReviewedAt(LocalDateTime.now());
    claim.setReviewMessage(reviewMessage);

    UnitClaim approvedClaim =
            unitClaimRepository.saveAndFlush(claim);

    return convertToResponse(approvedClaim);
}


    // =========================================================
    // ADMIN CLAIM SEARCH - SUPER ADMIN
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public PageResponseDTO<UnitClaimResponseDTO> getAdminClaims(
            UnitClaimStatus status,
            String search,
            Pageable pageable) {

        User currentUser = getCurrentUser();
        verifySuperAdmin(currentUser);

        Page<UnitClaim> claimPage =
                unitClaimRepository.findAll(
                        UnitClaimSpecification.filterClaims(
                                status,
                                search),
                        pageable);

        PageResponseDTO<UnitClaimResponseDTO> response =
                new PageResponseDTO<>();

        response.setContent(
                claimPage.getContent()
                        .stream()
                        .map(this::convertToResponse)
                        .collect(Collectors.toList()));

        response.setPageNumber(claimPage.getNumber());
        response.setPageSize(claimPage.getSize());
        response.setTotalElements(
                claimPage.getTotalElements());
        response.setTotalPages(claimPage.getTotalPages());
        response.setFirst(claimPage.isFirst());
        response.setLast(claimPage.isLast());

        return response;
    }

    // =========================================================
    // REJECT CLAIM - SUPER ADMIN
    //
    // Use the same unit-then-claim lock order as approval.
    // =========================================================


@Override
@Transactional
public UnitClaimResponseDTO rejectClaim(
        Long claimId,
        String reviewMessage) {

    User currentUser = getCurrentUser();
    verifySuperAdmin(currentUser);

    // 1. Get the unit ID without loading the claim entity.
    Long unitId = unitClaimRepository
            .findUnitIdByClaimId(claimId)
            .orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Unit claim not found"));

    // 2. Lock the unit first.
    Unit lockedUnit = unitRepository
            .findByIdForUpdate(unitId)
            .orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Unit not found"));

    // 3. Lock and load the latest claim state.
    UnitClaim claim = unitClaimRepository
            .findByIdForUpdate(claimId)
            .orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Unit claim not found"));

    // 4. Reject only pending claims.
    if (claim.getStatus() != UnitClaimStatus.PENDING) {
        throw new BadRequestException(
                "Only pending claims can be rejected");
    }

    if (claim.getUnit() == null
            || !lockedUnit.getId().equals(
                    claim.getUnit().getId())) {
        throw new BadRequestException(
                "Claim unit has changed; reload the claim");
    }

    claim.setStatus(UnitClaimStatus.REJECTED);
    claim.setReviewedBy(currentUser);
    claim.setReviewedAt(LocalDateTime.now());
    claim.setReviewMessage(reviewMessage);

    UnitClaim rejectedClaim =
            unitClaimRepository.saveAndFlush(claim);

    return convertToResponse(rejectedClaim);
}


    // =========================================================
    // SUPER ADMIN VALIDATION
    // =========================================================

    private void verifySuperAdmin(User user) {

        if (user == null
                || user.getRole() == null
                || user.getRole().getName()
                        != RoleType.SUPER_ADMIN) {

            throw new org.springframework.security.access
                    .AccessDeniedException(
                            "SUPER_ADMIN access required");
        }
    }

    // =========================================================
    // RESPONSE MAPPING
    // =========================================================

    private UnitClaimResponseDTO convertToResponse(
            UnitClaim claim) {

        UnitClaimResponseDTO response =
                new UnitClaimResponseDTO();

        response.setId(claim.getId());
        response.setStatus(claim.getStatus());
        response.setRequestMessage(claim.getRequestMessage());
        response.setReviewMessage(claim.getReviewMessage());
        response.setReviewedAt(claim.getReviewedAt());

        Unit unit = claim.getUnit();

        if (unit != null) {
            response.setUnitId(unit.getId());
            response.setUnitNumber(unit.getUnitNumber());

            Property property = unit.getProperty();

            if (property != null) {
                response.setPropertyId(property.getId());
                response.setPropertyName(
                        property.getPropertyName());
            }
        }

        Organization organization =
                claim.getRequestingOrganization();

        if (organization != null) {
            response.setRequestingOrganizationId(
                    organization.getId());
            response.setRequestingOrganizationName(
                    organization.getName());
        }

        User requester = claim.getRequestingUser();

        if (requester != null) {
            response.setRequestingUserId(requester.getId());
            response.setRequestingUserName(
                    buildUserName(requester));
        }

        User reviewer = claim.getReviewedBy();

        if (reviewer != null) {
            response.setReviewedBy(reviewer.getId());
        }

        return response;
    }

    // =========================================================
    // USER NAME
    // =========================================================

    private String buildUserName(User user) {

        String firstName =
                user.getFirstName() == null
                        ? ""
                        : user.getFirstName().trim();

        String lastName =
                user.getLastName() == null
                        ? ""
                        : user.getLastName().trim();

        return (firstName + " " + lastName).trim();
    }
}