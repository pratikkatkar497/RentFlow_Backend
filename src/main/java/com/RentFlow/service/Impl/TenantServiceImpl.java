
package com.RentFlow.service.Impl;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.request.CreateTenantRequestDTO;
import com.RentFlow.dto.request.TenantFilterRequestDTO;
import com.RentFlow.dto.request.UpdateMyTenantRequestDTO;
import com.RentFlow.dto.request.UpdateTenantRequestDTO;
import com.RentFlow.dto.response.PageResponseDTO;
import com.RentFlow.dto.response.PropertyResponseDTO;
import com.RentFlow.dto.response.TenantResponseDTO;
import com.RentFlow.entity.Lease;
import com.RentFlow.entity.Property;
import com.RentFlow.entity.Role;
import com.RentFlow.entity.Tenant;
import com.RentFlow.entity.Unit;
import com.RentFlow.entity.UnitOwnership;
import com.RentFlow.entity.User;
import com.RentFlow.enums.LeaseStatus;
import com.RentFlow.enums.RoleType;
import com.RentFlow.enums.TenantStatus;
import com.RentFlow.enums.UnitOwnershipStatus;
import com.RentFlow.enums.UnitStatus;
import com.RentFlow.exception.BadRequestException;
import com.RentFlow.exception.DuplicateResourceException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.LeaseRepository;
import com.RentFlow.repository.RoleRepository;
import com.RentFlow.repository.TenantRepository;
import com.RentFlow.repository.UnitOwnershipRepository;
import com.RentFlow.repository.UnitRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.SubscriptionAccessScope;
import com.RentFlow.service.SubscriptionLimitService;
import com.RentFlow.service.TenantService;
import com.RentFlow.specification.TenantSpecification;

@Service
public class TenantServiceImpl implements TenantService {

    private final TenantRepository tenantRepository;
    private final UnitRepository unitRepository;
    private final UnitOwnershipRepository unitOwnershipRepository;
    private final LeaseRepository leaseRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final SubscriptionLimitService subscriptionLimitService;
    private final SubscriptionAccessScopeService subscriptionAccessScopeService;
    private final ModelMapper modelMapper;

    public TenantServiceImpl(
            TenantRepository tenantRepository,
            UnitRepository unitRepository,
            UnitOwnershipRepository unitOwnershipRepository,
            LeaseRepository leaseRepository,
            SubscriptionLimitService subscriptionLimitService,
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            ModelMapper modelMapper,
            SubscriptionAccessScopeService subscriptionAccessScopeService) {

        this.tenantRepository = tenantRepository;
        this.unitRepository = unitRepository;
        this.unitOwnershipRepository = unitOwnershipRepository;
        this.leaseRepository = leaseRepository;
        this.subscriptionLimitService = subscriptionLimitService;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.modelMapper = modelMapper;
        this.subscriptionAccessScopeService = subscriptionAccessScopeService;
    }

    // =========================================================
    // CURRENT USER
    // =========================================================

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BadRequestException("User is not authenticated");
        }

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));
    }

    // =========================================================
    // SUBSCRIPTION ACCESS SCOPE
    // =========================================================

    private SubscriptionAccessScope getOwnerAccessScope(User currentUser) {

        if (currentUser.getOrganization() == null) {
            throw new BadRequestException(
                    "User is not associated with an organization");
        }

        return subscriptionAccessScopeService.getAccessScope(
                currentUser.getOrganization().getId());
    }

    private void validateTenantSubscriptionAccess(
            Tenant tenant,
            SubscriptionAccessScope scope) {

        if (tenant == null || scope == null || !scope.isRestricted()) {
            return;
        }

        Unit unit = tenant.getUnit();

        if (unit == null || unit.getProperty() == null
                || !scope.allowsTenant(tenant.getId())
                || !scope.allowsUnit(unit.getId())
                || !scope.allowsProperty(unit.getProperty().getId())) {

            throw new ResourceNotFoundException("Tenant not found");
        }
    }

    private void validateUnitSubscriptionAccess(
            Unit unit,
            SubscriptionAccessScope scope) {

        if (scope == null || !scope.isRestricted()) {
            return;
        }

        if (unit == null || unit.getProperty() == null
                || !scope.allowsUnit(unit.getId())
                || !scope.allowsProperty(unit.getProperty().getId())) {

            throw new ResourceNotFoundException("Unit not found");
        }
    }

    private Tenant findOwnerTenant(
            Long tenantId,
            User currentUser,
            SubscriptionAccessScope scope) {

        if (currentUser.getOrganization() == null) {
            throw new ResourceNotFoundException("Tenant not found");
        }

        Tenant tenant = tenantRepository
                .findByIdAndOrganizationAndOwnershipStatus(
                        tenantId,
                        currentUser.getOrganization().getId(),
                        UnitOwnershipStatus.ACTIVE)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found"));

        // Organization ownership is authoritative for both normal and
        // restricted subscriptions. Restricted subscriptions additionally
        // limit access to the retained tenant/unit/property scope.
        validateTenantSubscriptionAccess(tenant, scope);

        return tenant;
    }

    private Page<Tenant> getRestrictedTenantPage(
            User currentUser,
            SubscriptionAccessScope scope,
            TenantStatus status,
            Pageable pageable) {

        if (currentUser.getOrganization() == null) {
            throw new ResourceNotFoundException("Tenant not found");
        }

        if (scope.getTenantId() == null) {
            return new PageImpl<>(
                    Collections.emptyList(),
                    pageable,
                    0);
        }

        Tenant tenant = tenantRepository
                .findByIdAndOrganizationAndOwnershipStatus(
                        scope.getTenantId(),
                        currentUser.getOrganization().getId(),
                        UnitOwnershipStatus.ACTIVE)
                .orElse(null);

        if (tenant == null) {
            return new PageImpl<>(
                    Collections.emptyList(),
                    pageable,
                    0);
        }

        validateTenantSubscriptionAccess(tenant, scope);

        if (status != null && tenant.getStatus() != status) {
            return new PageImpl<>(
                    Collections.emptyList(),
                    pageable,
                    0);
        }

        if (pageable.getOffset() > 0) {
            return new PageImpl<>(
                    Collections.emptyList(),
                    pageable,
                    1);
        }

        return new PageImpl<>(
                Collections.singletonList(tenant),
                pageable,
                1);
    }

    // =========================================================
    // CREATE TENANT
    // =========================================================

    @Transactional
    @Override
    public TenantResponseDTO createTenant(CreateTenantRequestDTO request) {

        User currentUser = getCurrentUser();

        if (currentUser.getOrganization() == null) {
            throw new BadRequestException(
                    "User is not associated with an organization");
        }

        Long organizationId = currentUser.getOrganization().getId();

        if (tenantRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already exists");
        }

        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new DuplicateResourceException("User email already exists");
        }

        if (tenantRepository.existsByPhone(request.getPhone())) {
            throw new DuplicateResourceException("Phone already exists");
        }

        if (userRepository.existsByPhone(request.getPhone())) {
            throw new DuplicateResourceException("Phone already exists");
        }

        subscriptionLimitService.checkSubscriptionActive(organizationId);
        subscriptionLimitService.checkTenantLimit(organizationId);

        if (request.getUnitId() == null) {
            throw new BadRequestException("Unit Id is required");
        }

        Unit unit = unitRepository.findByIdForUpdate(request.getUnitId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Unit not found"));

        Property property = unit.getProperty();

        if (property == null) {
            throw new ResourceNotFoundException(
                    "Property not found for unit");
        }

        SubscriptionAccessScope scope = getOwnerAccessScope(currentUser);

        validateUnitSubscriptionAccess(unit, scope);

        UnitOwnership ownership = unitOwnershipRepository
                .findByUnitAndUserAndStatus(
                        unit,
                        currentUser,
                        UnitOwnershipStatus.ACTIVE)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Unit not found"));

        if (ownership.getOrganization() == null
                || ownership.getOrganization().getId() == null
                || !ownership.getOrganization().getId().equals(organizationId)) {

            throw new ResourceNotFoundException("Unit not found");
        }

        if (request.getPropertyId() != null
                && !request.getPropertyId().equals(property.getId())) {

            throw new BadRequestException(
                    "Unit does not belong to the selected property");
        }

        if (unit.getStatus() != UnitStatus.AVAILABLE) {
            throw new BadRequestException("Unit is not available");
        }

        boolean activeTenantExists =
                tenantRepository.existsByUnitAndStatus(
                        unit,
                        TenantStatus.ACTIVE);

        if (activeTenantExists) {
            throw new BadRequestException(
                    "Unit already has an active tenant");
        }

        Role tenantRole = roleRepository.findByName(RoleType.TENANT)
                .orElseThrow(() ->
                        new ResourceNotFoundException("TENANT role not found"));

        User tenantUser = new User();

        tenantUser.setFirstName(request.getFirstName());
        tenantUser.setLastName(request.getLastName());
        tenantUser.setEmail(request.getEmail());
        tenantUser.setPhone(request.getPhone());
        tenantUser.setPassword(
                passwordEncoder.encode(request.getPassword()));
        tenantUser.setRole(tenantRole);
        tenantUser.setOrganization(ownership.getOrganization());
        tenantUser.setEnabled(true);

        User savedUser = userRepository.save(tenantUser);

        Tenant tenant = new Tenant();

        tenant.setFirstName(request.getFirstName());
        tenant.setLastName(request.getLastName());
        tenant.setEmail(request.getEmail());
        tenant.setPhone(request.getPhone());
        tenant.setGender(request.getGender());
        tenant.setOccupation(request.getOccupation());
        tenant.setCompanyName(request.getCompanyName());
        tenant.setAadhaarNumber(request.getAadhaarNumber());
        tenant.setPermanentAddress(request.getPermanentAddress());
        tenant.setEmergencyContact(request.getEmergencyContact());
        tenant.setMoveInDate(request.getMoveInDate());
        tenant.setStatus(TenantStatus.ACTIVE);

        tenant.setProperty(property);
        tenant.setUnit(unit);
        tenant.setUser(savedUser);

        Tenant savedTenant = tenantRepository.save(tenant);

        // Lease lifecycle controls occupancy.
        // Tenant creation must not change UnitStatus.

        return convertToResponse(savedTenant);
    }

    // =========================================================
    // TENANT RESPONSE MAPPING
    // =========================================================

    private TenantResponseDTO convertToResponse(Tenant tenant) {

        TenantResponseDTO response =
                modelMapper.map(tenant, TenantResponseDTO.class);

        if (tenant.getUser() != null) {
            response.setUserId(tenant.getUser().getId());
        }

        Unit unit = tenant.getUnit();

        Property property = null;

        if (unit != null && unit.getProperty() != null) {
            property = unit.getProperty();
        } else if (tenant.getProperty() != null) {
            property = tenant.getProperty();
        }

        if (property != null) {
            response.setPropertyId(property.getId());
            response.setPropertyName(property.getPropertyName());
        }

        if (unit != null) {
            response.setUnitId(unit.getId());
            response.setUnitNumber(unit.getUnitNumber());
            response.setFloorNumber(unit.getFloorNumber());
        }

        response.setCreatedAt(tenant.getCreatedAt());

        return response;
    }

    private PageResponseDTO<TenantResponseDTO> convertToPageResponse(
            Page<Tenant> tenantPage) {

        PageResponseDTO<TenantResponseDTO> response =
                new PageResponseDTO<>();

        response.setContent(
                tenantPage.getContent()
                        .stream()
                        .map(this::convertToResponse)
                        .collect(Collectors.toList()));

        response.setPageNumber(tenantPage.getNumber());
        response.setPageSize(tenantPage.getSize());
        response.setTotalElements(tenantPage.getTotalElements());
        response.setTotalPages(tenantPage.getTotalPages());
        response.setFirst(tenantPage.isFirst());
        response.setLast(tenantPage.isLast());

        return response;
    }

    // =========================================================
    // GET ALL TENANTS
    // =========================================================

    @Override
    @Transactional
    public PageResponseDTO<TenantResponseDTO> getAllTenants(
            int page,
            int size,
            String sortBy,
            String direction,
            TenantStatus status) {

        User currentUser = getCurrentUser();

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

        if (sortBy == null || sortBy.trim().isEmpty()) {
            sortBy = "id";
        }

        Sort sort = "desc".equalsIgnoreCase(direction)
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        Pageable pageable = PageRequest.of(page, size, sort);

        SubscriptionAccessScope scope =
                getOwnerAccessScope(currentUser);

        Page<Tenant> tenantPage;

        if (scope.isRestricted()) {

            tenantPage = getRestrictedTenantPage(
                    currentUser,
                    scope,
                    status,
                    pageable);

        } else {

            if (currentUser.getOrganization() == null) {
                throw new BadRequestException(
                        "User is not associated with an organization");
            }

            tenantPage = tenantRepository.findAllByOrganizationAndOwnershipStatus(
                    currentUser.getOrganization().getId(),
                    UnitOwnershipStatus.ACTIVE,
                    status,
                    pageable);
        }

        return convertToPageResponse(tenantPage);
    }

    // =========================================================
    // GET TENANT BY ID
    // =========================================================

    @Override
    @Transactional
    public TenantResponseDTO getTenantById(Long tenantId) {

        User currentUser = getCurrentUser();

        SubscriptionAccessScope scope =
                getOwnerAccessScope(currentUser);

        Tenant tenant = findOwnerTenant(
                tenantId,
                currentUser,
                scope);

        return convertToResponse(tenant);
    }

    // =========================================================
    // UPDATE TENANT
    // =========================================================

    @Override
    @Transactional
    public TenantResponseDTO updateTenant(
            Long tenantId,
            UpdateTenantRequestDTO request) {

        User currentUser = getCurrentUser();

        SubscriptionAccessScope scope =
                getOwnerAccessScope(currentUser);

        Tenant tenant = findOwnerTenant(
                tenantId,
                currentUser,
                scope);

        String oldEmail = tenant.getEmail();
        String newEmail = request.getEmail();

        if (!oldEmail.equalsIgnoreCase(newEmail)) {

            if (tenantRepository.existsByEmail(newEmail)) {
                throw new DuplicateResourceException(
                        "Email already exists");
            }

            User existingUser =
                    userRepository.findByEmail(newEmail).orElse(null);

            if (existingUser != null
                    && !existingUser.getId().equals(tenant.getUser().getId())) {

                throw new DuplicateResourceException(
                        "Email already exists");
            }
        }

        String oldPhone = tenant.getPhone();
        String newPhone = request.getPhone();

        if (!oldPhone.equals(newPhone)) {

            if (tenantRepository.existsByPhone(newPhone)) {
                throw new DuplicateResourceException(
                        "Phone number already exists");
            }

            User existingUser =
                    userRepository.findByPhone(newPhone).orElse(null);

            if (existingUser != null
                    && !existingUser.getId().equals(tenant.getUser().getId())) {

                throw new DuplicateResourceException(
                        "Phone number already exists");
            }
        }

        tenant.setFirstName(request.getFirstName());
        tenant.setLastName(request.getLastName());
        tenant.setEmail(newEmail);
        tenant.setPhone(newPhone);
        tenant.setGender(request.getGender());
        tenant.setOccupation(request.getOccupation());
        tenant.setCompanyName(request.getCompanyName());
        tenant.setPermanentAddress(request.getPermanentAddress());
        tenant.setEmergencyContact(request.getEmergencyContact());

        User tenantUser = tenant.getUser();

        if (tenantUser != null) {

            tenantUser.setFirstName(request.getFirstName());
            tenantUser.setLastName(request.getLastName());
            tenantUser.setEmail(newEmail);
            tenantUser.setPhone(newPhone);

            userRepository.save(tenantUser);
        }

        Tenant updated = tenantRepository.save(tenant);

        return convertToResponse(updated);
    }

    // =========================================================
    // GET MY PROFILE - TENANT
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public TenantResponseDTO getMyProfile() {

        User currentUser = getCurrentUser();

        Tenant tenant = tenantRepository.findByUser(currentUser)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Tenant profile not found"));

        return convertToResponse(tenant);
    }

    // =========================================================
    // DEACTIVATE TENANT
    // =========================================================

    @Transactional
    @Override
    public void deactivateTenant(Long tenantId) {

        User currentUser = getCurrentUser();

        SubscriptionAccessScope scope =
                getOwnerAccessScope(currentUser);

        Tenant tenant = findOwnerTenant(
                tenantId,
                currentUser,
                scope);

        Lease activeLease = leaseRepository
                .findByTenantAndStatus(
                        tenant,
                        LeaseStatus.ACTIVE)
                .orElse(null);

        if (activeLease != null) {
            throw new BadRequestException(
                    "Tenant has an active lease. "
                    + "Terminate the lease before deactivating the tenant.");
        }

        tenant.setStatus(TenantStatus.INACTIVE);
        tenant.setMoveOutDate(LocalDate.now());

        // Lease lifecycle controls unit occupancy.
        // Do not change UnitStatus here.

        User tenantUser = tenant.getUser();

        if (tenantUser != null) {
            tenantUser.setEnabled(false);
            userRepository.save(tenantUser);
        }

        tenantRepository.save(tenant);
    }

    // =========================================================
    // GET MY PROPERTY - TENANT
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public PropertyResponseDTO getMyProperty() {

        User currentUser = getCurrentUser();

        Tenant tenant = tenantRepository.findByUser(currentUser)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Tenant profile not found"));

        Property property = null;

        if (tenant.getUnit() != null
                && tenant.getUnit().getProperty() != null) {

            property = tenant.getUnit().getProperty();

        } else if (tenant.getProperty() != null) {

            property = tenant.getProperty();
        }

        if (property == null) {
            throw new ResourceNotFoundException(
                    "Property not found for tenant");
        }

        PropertyResponseDTO response =
                modelMapper.map(property, PropertyResponseDTO.class);

        if (property.getOwner() != null) {

            response.setOwnerId(property.getOwner().getId());

            response.setOwnerName(
                    property.getOwner().getFirstName()
                    + " "
                    + property.getOwner().getLastName());
        }

        return response;
    }

    // =========================================================
    // UPDATE MY PROFILE - TENANT
    // =========================================================

    @Override
    @Transactional
    public TenantResponseDTO updateMyProfile(
            UpdateMyTenantRequestDTO request) {

        User currentUser = getCurrentUser();

        Tenant tenant = tenantRepository.findByUser(currentUser)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Tenant profile not found"));

        String oldPhone = tenant.getPhone();
        String newPhone = request.getPhone();

        if (!oldPhone.equals(newPhone)) {

            if (tenantRepository.existsByPhone(newPhone)) {
                throw new DuplicateResourceException(
                        "Phone number already exists");
            }

            User existingUser =
                    userRepository.findByPhone(newPhone).orElse(null);

            if (existingUser != null
                    && !existingUser.getId().equals(currentUser.getId())) {

                throw new DuplicateResourceException(
                        "Phone number already exists");
            }
        }

        tenant.setFirstName(request.getFirstName());
        tenant.setLastName(request.getLastName());
        tenant.setPhone(newPhone);
        tenant.setGender(request.getGender());
        tenant.setOccupation(request.getOccupation());
        tenant.setCompanyName(request.getCompanyName());
        tenant.setPermanentAddress(request.getPermanentAddress());
        tenant.setEmergencyContact(request.getEmergencyContact());

        User tenantUser = tenant.getUser();

        if (tenantUser != null) {

            tenantUser.setFirstName(request.getFirstName());
            tenantUser.setLastName(request.getLastName());
            tenantUser.setPhone(newPhone);

            userRepository.save(tenantUser);
        }

        Tenant updated = tenantRepository.save(tenant);

        return convertToResponse(updated);
    }

    // =========================================================
    // FILTER TENANTS
    // =========================================================

    @Override
    @Transactional
    public PageResponseDTO<TenantResponseDTO> filterTenants(
            TenantFilterRequestDTO request,
            int page,
            int size,
            String sortBy,
            String direction) {

        User currentUser = getCurrentUser();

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

        if (sortBy == null || sortBy.trim().isEmpty()) {
            sortBy = "id";
        }

        Sort sort = "desc".equalsIgnoreCase(direction)
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        Pageable pageable = PageRequest.of(page, size, sort);

        SubscriptionAccessScope scope =
                getOwnerAccessScope(currentUser);

        Page<Tenant> tenantPage;

        if (scope.isRestricted()) {

            tenantPage = getRestrictedTenantPage(
                    currentUser,
                    scope,
                    request.getStatus(),
                    pageable);

            // The restricted scope contains at most one tenant.
            // Apply the requested filters to that permitted record.
            List<Tenant> filtered = tenantPage.getContent()
                    .stream()
                    .filter(tenant ->
                            request.getSearch() == null
                            || request.getSearch().trim().isEmpty()
                            || containsIgnoreCase(
                                    tenant.getFirstName(),
                                    request.getSearch())
                            || containsIgnoreCase(
                                    tenant.getLastName(),
                                    request.getSearch())
                            || containsIgnoreCase(
                                    tenant.getEmail(),
                                    request.getSearch())
                            || containsIgnoreCase(
                                    tenant.getPhone(),
                                    request.getSearch()))
                    .filter(tenant ->
                            request.getOccupation() == null
                            || request.getOccupation().trim().isEmpty()
                            || containsIgnoreCase(
                                    tenant.getOccupation(),
                                    request.getOccupation()))
                    .filter(tenant ->
                            request.getCompanyName() == null
                            || request.getCompanyName().trim().isEmpty()
                            || containsIgnoreCase(
                                    tenant.getCompanyName(),
                                    request.getCompanyName()))
                    .collect(Collectors.toList());

            tenantPage = new PageImpl<>(
                    filtered,
                    pageable,
                    filtered.size());

        } else {

            if (currentUser.getOrganization() == null) {
                throw new BadRequestException(
                        "User is not associated with an organization");
            }

            tenantPage = tenantRepository.findAll(
                    TenantSpecification.filterTenants(
                            currentUser.getOrganization().getId(),
                            request.getSearch(),
                            request.getStatus(),
                            request.getOccupation(),
                            request.getCompanyName()),
                    pageable);
        }

        return convertToPageResponse(tenantPage);
    }

    private boolean containsIgnoreCase(String value, String search) {

        if (value == null || search == null) {
            return false;
        }

        return value.toLowerCase()
                .contains(search.trim().toLowerCase());
    }
}
