package com.RentFlow.service.Impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.request.CreateUnitRequestDTO;
import com.RentFlow.dto.request.UnitFilterRequestDTO;
import com.RentFlow.dto.request.UpdateUnitRequestDTO;
import com.RentFlow.dto.response.UnitResponseDTO;
import com.RentFlow.entity.Organization;
import com.RentFlow.entity.Property;
import com.RentFlow.entity.PropertyAccess;
import com.RentFlow.entity.Unit;
import com.RentFlow.entity.UnitOwnership;
import com.RentFlow.entity.User;
import com.RentFlow.enums.OrganizationStatus;
import com.RentFlow.enums.PropertyAccessStatus;
import com.RentFlow.enums.PropertyAccessType;
import com.RentFlow.enums.RoleType;
import com.RentFlow.enums.UnitOwnershipStatus;
import com.RentFlow.enums.UnitStatus;
import com.RentFlow.exception.AccessDeniedException;
import com.RentFlow.exception.BadRequestException;
import com.RentFlow.exception.DuplicateResourceException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.PropertyAccessRepository;
import com.RentFlow.repository.PropertyRepository;
import com.RentFlow.repository.UnitOwnershipRepository;
import com.RentFlow.repository.UnitRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.SubscriptionLimitService;
import com.RentFlow.service.UnitService;
import com.RentFlow.specification.UnitSpecification;

@Service
@Transactional
public class UnitServiceImpl implements UnitService {

    private final UnitRepository unitRepository;

    private final PropertyRepository propertyRepository;

    private final UserRepository userRepository;

    private final PropertyAccessRepository propertyAccessRepository;

    private final UnitOwnershipRepository unitOwnershipRepository;

    private final SubscriptionLimitService subscriptionLimitService;

    public UnitServiceImpl(
            UnitRepository unitRepository,
            PropertyRepository propertyRepository,
            UserRepository userRepository,
            PropertyAccessRepository propertyAccessRepository,
            UnitOwnershipRepository unitOwnershipRepository,
            SubscriptionLimitService subscriptionLimitService) {

        this.unitRepository = unitRepository;
        this.propertyRepository = propertyRepository;
        this.userRepository = userRepository;
        this.propertyAccessRepository = propertyAccessRepository;
        this.unitOwnershipRepository = unitOwnershipRepository;
        this.subscriptionLimitService = subscriptionLimitService;
    }

    // =========================================================
    // CREATE UNIT
    // =========================================================

    @Override
    public UnitResponseDTO createUnit(
            Long propertyId,
            CreateUnitRequestDTO request) {

        User currentUser = getCurrentUser();

        requireOwner(currentUser);

        Organization organization =
                getActiveOrganization(currentUser);

        subscriptionLimitService
                .checkSubscriptionActive(
                        organization.getId());

        subscriptionLimitService
                .checkUnitLimit(
                        organization.getId());

        Property property =
                getOwnedProperty(
                        propertyId,
                        currentUser);

        ensurePropertyAccess(
                property,
                organization,
                currentUser);

        String normalizedUnitNumber =
                normalizeUnitNumber(
                        request.getUnitNumber());

        if (unitRepository
                .existsByPropertyAndUnitNumber(
                        property,
                        normalizedUnitNumber)) {

            throw new DuplicateResourceException(
                    "Unit number already exists for this property");
        }

        Unit unit = new Unit();

        unit.setProperty(property);

        /*
         * Unit creator is the initial property owner.
         *
         * This is server controlled.
         */
        unit.setOwner(currentUser);

        unit.setUnitNumber(
                normalizedUnitNumber);

        unit.setFloorNumber(
                request.getFloorNumber());

        unit.setBedrooms(
                request.getBedrooms());

        unit.setBathrooms(
                request.getBathrooms());

        unit.setArea(
                request.getArea());

        unit.setMonthlyRent(
                request.getMonthlyRent());

        unit.setSecurityDeposit(
                request.getSecurityDeposit());

        unit.setMaintenanceCharge(
                request.getMaintenanceCharge());

        unit.setParkingAvailable(
                request.getParkingAvailable() != null
                        ? request.getParkingAvailable()
                        : false);

        unit.setBalconyAvailable(
                request.getBalconyAvailable() != null
                        ? request.getBalconyAvailable()
                        : false);

        /*
         * Client cannot decide initial status.
         */
        unit.setStatus(
                UnitStatus.AVAILABLE);

        try {

            Unit savedUnit =
                    unitRepository.saveAndFlush(unit);

            createInitialUnitOwnership(
                    savedUnit,
                    organization,
                    currentUser);

            return mapToResponse(
                    savedUnit);

        } catch (DataIntegrityViolationException ex) {

            throw new DuplicateResourceException(
                    "Unit number already exists for this property");
        }
    }

    // =========================================================
    // GET UNITS BY PROPERTY
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<UnitResponseDTO> getUnitsByProperty(
            Long propertyId) {

        User currentUser =
                getCurrentUser();

        Organization organization =
                getActiveOrganization(
                        currentUser);

        Property property =
                propertyRepository.findById(
                        propertyId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Property not found"));

        /*
         * -----------------------------------------------------
         * PROPERTY OWNER
         * -----------------------------------------------------
         *
         * Property owner can see all units in the property.
         */
        if (isPropertyOwner(
                property,
                currentUser)) {

            return unitRepository
                    .findByProperty(property)
                    .stream()
                    .map(this::mapToResponse)
                    .collect(Collectors.toList());
        }

        /*
         * -----------------------------------------------------
         * MANAGER
         * -----------------------------------------------------
         *
         * Manager can see all units only when they have active
         * PropertyAccess for this property.
         */
        if (hasPropertyAccess(
                property,
                currentUser,
                organization)) {

            return unitRepository
                    .findByProperty(property)
                    .stream()
                    .map(this::mapToResponse)
                    .collect(Collectors.toList());
        }

        /*
         * -----------------------------------------------------
         * UNIT OWNER
         * -----------------------------------------------------
         *
         * A user who owns individual units can see only their
         * own units.
         *
         * This is the important new rule.
         */
        List<Unit> ownedUnits =
                unitRepository
                        .findOwnedUnitsByPropertyAndUser(
                                propertyId,
                                currentUser.getId(),
                                UnitOwnershipStatus.ACTIVE);

        if (!ownedUnits.isEmpty()) {

            return ownedUnits
                    .stream()
                    .map(this::mapToResponse)
                    .collect(Collectors.toList());
        }

        throw new ResourceNotFoundException(
                "Property not found");
    }

    // =========================================================
    // GET UNIT BY ID
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public UnitResponseDTO getUnitById(
            Long unitId) {

        User currentUser =
                getCurrentUser();

        Organization organization =
                getActiveOrganization(
                        currentUser);

        Unit unit =
                unitRepository.findById(unitId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Unit not found"));

        verifyUnitReadAccess(
                unit,
                currentUser,
                organization);

        return mapToResponse(unit);
    }

    // =========================================================
    // FILTER UNITS
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public Page<UnitResponseDTO> filterUnits(
            UnitFilterRequestDTO request,
            Pageable pageable) {

        User currentUser =
                getCurrentUser();

        Organization organization =
                getActiveOrganization(
                        currentUser);

        boolean owner =
                isOwner(currentUser);

        Page<Unit> units =
                unitRepository.findAll(
                        UnitSpecification.filterUnits(
                                organization.getId(),
                                currentUser.getId(),
                                owner,
                                request.getSearch(),
                                request.getPropertyId(),
                                request.getStatus(),
                                request.getMinMonthlyRent(),
                                request.getMaxMonthlyRent(),
                                request.getMinArea(),
                                request.getMaxArea(),
                                request.getBedrooms(),
                                request.getFloorNumber(),
                                request.getParkingAvailable(),
                                request.getBalconyAvailable()),
                        pageable);

        return units.map(
                this::mapToResponse);
    }

    // =========================================================
    // UPDATE UNIT
    // =========================================================

    @Override
    public UnitResponseDTO updateUnit(
            Long unitId,
            UpdateUnitRequestDTO request) {

        User currentUser =
                getCurrentUser();

        /*
         * IMPORTANT:
         *
         * Unit ownership does NOT grant permission to modify
         * unit master data.
         *
         * Only the property owner can modify the unit's master
         * information.
         */
        requireOwner(currentUser);

        getActiveOrganization(
                currentUser);

        Unit unit =
                unitRepository
                        .findByIdForUpdate(unitId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Unit not found"));

        Property property =
                unit.getProperty();

        /*
         * Only property owner can modify.
         */
        verifyPropertyOwnership(
                property,
                currentUser);

        String normalizedUnitNumber =
                normalizeUnitNumber(
                        request.getUnitNumber());

        if (!unit.getUnitNumber()
                .equals(normalizedUnitNumber)
                && unitRepository
                        .existsByPropertyAndUnitNumber(
                                property,
                                normalizedUnitNumber)) {

            throw new DuplicateResourceException(
                    "Unit number already exists for this property");
        }

        /*
         * Property cannot be changed.
         */
        unit.setUnitNumber(
                normalizedUnitNumber);

        unit.setFloorNumber(
                request.getFloorNumber());

        unit.setBedrooms(
                request.getBedrooms());

        unit.setBathrooms(
                request.getBathrooms());

        unit.setArea(
                request.getArea());

        unit.setMonthlyRent(
                request.getMonthlyRent());

        unit.setSecurityDeposit(
                request.getSecurityDeposit());

        unit.setMaintenanceCharge(
                request.getMaintenanceCharge());

        if (request.getParkingAvailable() != null) {

            unit.setParkingAvailable(
                    request.getParkingAvailable());
        }

        if (request.getBalconyAvailable() != null) {

            unit.setBalconyAvailable(
                    request.getBalconyAvailable());
        }

        /*
         * Status is not modified here.
         *
         * Ownership is not modified here.
         */
        try {

            Unit updatedUnit =
                    unitRepository.saveAndFlush(unit);

            return mapToResponse(
                    updatedUnit);

        } catch (DataIntegrityViolationException ex) {

            throw new DuplicateResourceException(
                    "Unit number already exists for this property");
        }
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
    // ACTIVE ORGANIZATION
    // =========================================================

    private Organization getActiveOrganization(
            User user) {

        Organization organization =
                user.getOrganization();

        if (organization == null) {

            throw new AccessDeniedException(
                    "User is not associated with an organization");
        }

        if (organization.getStatus()
                != OrganizationStatus.ACTIVE) {

            throw new AccessDeniedException(
                    "Organization is not active");
        }

        return organization;
    }

    // =========================================================
    // ROLE
    // =========================================================

    private RoleType getRole(
            User user) {

        if (user.getRole() == null ||
                user.getRole().getName() == null) {

            throw new AccessDeniedException(
                    "User role is not configured");
        }

        return user.getRole().getName();
    }

    // =========================================================
    // OWNER CHECK
    // =========================================================

    private void requireOwner(
            User user) {

        if (getRole(user)
                != RoleType.OWNER) {

            throw new AccessDeniedException(
                    "Only organization owners can perform this action");
        }
    }

    // =========================================================
    // IS OWNER
    // =========================================================

    private boolean isOwner(
            User user) {

        return getRole(user)
                == RoleType.OWNER;
    }

    // =========================================================
    // GET OWNED PROPERTY
    // =========================================================

    private Property getOwnedProperty(
            Long propertyId,
            User currentUser) {

        Property property =
                propertyRepository
                        .findById(propertyId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Property not found"));

        verifyPropertyOwnership(
                property,
                currentUser);

        return property;
    }

    // =========================================================
    // VERIFY PROPERTY OWNERSHIP
    // =========================================================

    private void verifyPropertyOwnership(
            Property property,
            User currentUser) {

        if (property == null ||
                property.getOrganization() == null ||
                property.getOwner() == null ||
                currentUser == null ||
                currentUser.getOrganization() == null ||
                !property.getOrganization()
                        .getId()
                        .equals(
                                currentUser
                                        .getOrganization()
                                        .getId())
                ||
                !property.getOwner()
                        .getId()
                        .equals(
                                currentUser.getId())) {

            /*
             * Do not reveal another organization's property.
             */
            throw new ResourceNotFoundException(
                    "Property not found");
        }
    }

    // =========================================================
    // IS PROPERTY OWNER
    // =========================================================

    private boolean isPropertyOwner(
            Property property,
            User currentUser) {

        return property != null
                && property.getOwner() != null
                && currentUser != null
                && property.getOwner()
                        .getId()
                        .equals(
                                currentUser.getId());
    }

    // =========================================================
    // PROPERTY ACCESS
    // =========================================================

    private boolean hasPropertyAccess(
            Property property,
            User currentUser,
            Organization organization) {

        if (property == null ||
                currentUser == null ||
                organization == null) {

            return false;
        }

        /*
         * PropertyAccess is organization-scoped.
         */
        if (property.getOrganization() == null ||
                !organization.getId()
                        .equals(
                                property
                                        .getOrganization()
                                        .getId())) {

            return false;
        }

        return propertyAccessRepository
                .existsByPropertyAndUserAndStatus(
                        property,
                        currentUser,
                        PropertyAccessStatus.ACTIVE);
    }

    // =========================================================
    // VERIFY UNIT READ ACCESS
    // =========================================================

    private void verifyUnitReadAccess(
            Unit unit,
            User currentUser,
            Organization organization) {

        if (unit == null ||
                unit.getProperty() == null) {

            throw new ResourceNotFoundException(
                    "Unit not found");
        }

        Property property =
                unit.getProperty();

        /*
         * -----------------------------------------------------
         * 1. PROPERTY OWNER
         * -----------------------------------------------------
         *
         * Property owner can see every unit.
         */
        if (isPropertyOwner(
                property,
                currentUser)) {

            return;
        }

        /*
         * -----------------------------------------------------
         * 2. DIRECT UNIT OWNER
         * -----------------------------------------------------
         *
         * IMPORTANT:
         *
         * Do NOT require property.organization == current
         * organization here.
         *
         * A physical property can contain units owned by
         * different RentFlow organizations.
         */
        boolean ownsUnit =
                unitOwnershipRepository
                        .existsByUnitAndUserAndStatus(
                                unit,
                                currentUser,
                                UnitOwnershipStatus.ACTIVE);

        if (ownsUnit) {

            return;
        }

        /*
         * -----------------------------------------------------
         * 3. MANAGER / PROPERTY ACCESS
         * -----------------------------------------------------
         *
         * PropertyAccess remains organization scoped.
         */
        if (hasPropertyAccess(
                property,
                currentUser,
                organization)) {

            return;
        }

        /*
         * -----------------------------------------------------
         * 4. DENY
         * -----------------------------------------------------
         */
        throw new ResourceNotFoundException(
                "Unit not found");
    }

    // =========================================================
    // ENSURE PROPERTY ACCESS
    // =========================================================

    private void ensurePropertyAccess(
            Property property,
            Organization organization,
            User user) {

        boolean exists =
                propertyAccessRepository
                        .existsByPropertyAndUserAndStatus(
                                property,
                                user,
                                PropertyAccessStatus.ACTIVE);

        if (exists) {

            return;
        }

        PropertyAccess access =
                new PropertyAccess();

        access.setProperty(
                property);

        access.setOrganization(
                organization);

        access.setUser(
                user);

        access.setAccessType(
                PropertyAccessType.OWNER);

        access.setStatus(
                PropertyAccessStatus.ACTIVE);

        access.setGrantedAt(
                LocalDateTime.now());

        access.setRevokedAt(
                null);

        propertyAccessRepository.save(
                access);
    }

    // =========================================================
    // CREATE INITIAL UNIT OWNERSHIP
    // =========================================================

    private void createInitialUnitOwnership(
            Unit unit,
            Organization organization,
            User user) {

        if (unitOwnershipRepository
                .existsByUnitAndStatus(
                        unit,
                        UnitOwnershipStatus.ACTIVE)) {

            throw new BadRequestException(
                    "Unit already has an active owner");
        }

        UnitOwnership ownership =
                new UnitOwnership();

        ownership.setUnit(
                unit);

        ownership.setOrganization(
                organization);

        ownership.setUser(
                user);

        ownership.setStatus(
                UnitOwnershipStatus.ACTIVE);

        ownership.setStartDate(
                LocalDate.now());

        ownership.setEndDate(
                null);

        ownership.setGrantedAt(
                LocalDateTime.now());

        unitOwnershipRepository.save(
                ownership);
    }

    // =========================================================
    // NORMALIZE UNIT NUMBER
    // =========================================================

    private String normalizeUnitNumber(
            String unitNumber) {

        if (unitNumber == null) {

            throw new BadRequestException(
                    "Unit number is required");
        }

        String normalized =
                unitNumber
                        .trim()
                        .replaceAll(
                                "\\s+",
                                " ")
                        .toUpperCase();

        if (normalized.isEmpty()) {

            throw new BadRequestException(
                    "Unit number is required");
        }

        return normalized;
    }

    // =========================================================
    // MAP UNIT TO RESPONSE
    // =========================================================

    private UnitResponseDTO mapToResponse(
            Unit unit) {

        UnitResponseDTO response =
                new UnitResponseDTO();

        response.setId(
                unit.getId());

        if (unit.getProperty() != null) {

            response.setPropertyId(
                    unit.getProperty()
                            .getId());

            response.setPropertyName(
                    unit.getProperty()
                            .getPropertyName());
        }

        response.setUnitNumber(
                unit.getUnitNumber());

        response.setFloorNumber(
                unit.getFloorNumber());

        response.setBedrooms(
                unit.getBedrooms());

        response.setBathrooms(
                unit.getBathrooms());

        response.setArea(
                unit.getArea());

        response.setMonthlyRent(
                unit.getMonthlyRent());

        response.setSecurityDeposit(
                unit.getSecurityDeposit());

        response.setMaintenanceCharge(
                unit.getMaintenanceCharge());

        response.setParkingAvailable(
                unit.isParkingAvailable());

        response.setBalconyAvailable(
                unit.isBalconyAvailable());

        response.setStatus(
                unit.getStatus());

        return response;
    }
}