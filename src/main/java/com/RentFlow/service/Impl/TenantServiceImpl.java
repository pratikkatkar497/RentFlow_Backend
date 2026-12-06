
package com.RentFlow.service.Impl;

import java.time.LocalDate;
import java.util.stream.Collectors;

import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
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

	private final ModelMapper modelMapper;

	public TenantServiceImpl(TenantRepository tenantRepository, UnitRepository unitRepository,
			UnitOwnershipRepository unitOwnershipRepository, LeaseRepository leaseRepository,
			SubscriptionLimitService subscriptionLimitService, UserRepository userRepository,
			RoleRepository roleRepository, PasswordEncoder passwordEncoder, ModelMapper modelMapper) {

		this.tenantRepository = tenantRepository;

		this.unitRepository = unitRepository;

		this.unitOwnershipRepository = unitOwnershipRepository;

		this.leaseRepository = leaseRepository;

		this.subscriptionLimitService = subscriptionLimitService;

		this.userRepository = userRepository;

		this.roleRepository = roleRepository;

		this.passwordEncoder = passwordEncoder;

		this.modelMapper = modelMapper;
	}

	// =========================================================
	// Get Current Logged-in User
	// =========================================================

	private User getCurrentUser() {

		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

		if (authentication == null || !authentication.isAuthenticated()) {

			throw new BadRequestException("User is not authenticated");
		}

		String email = authentication.getName();

		return userRepository.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
	}

	// =========================================================
	// GET CURRENT ORGANIZATION ID
	// =========================================================

	private Long getCurrentOrganizationId(User currentUser) {

	    if (currentUser.getOrganization() == null
	            || currentUser.getOrganization().getId() == null) {

	        throw new BadRequestException(
	                "User is not associated with an organization");
	    }

	    return currentUser.getOrganization().getId();
	}
	
	// =========================================================
	// CREATE TENANT
	// =========================================================

	@Transactional
	@Override
	public TenantResponseDTO createTenant(CreateTenantRequestDTO request) {

		User currentUser = getCurrentUser();

		// -----------------------------------------------------
		// 1. Validate Organization
		// -----------------------------------------------------

		if (currentUser.getOrganization() == null) {

			throw new BadRequestException("User is not associated with an organization");
		}

		Long organizationId = currentUser.getOrganization().getId();

		// -----------------------------------------------------
		// 2. Validate Email
		// -----------------------------------------------------

		if (tenantRepository.existsByEmail(request.getEmail())) {

			throw new DuplicateResourceException("Email already exists");
		}

		if (userRepository.findByEmail(request.getEmail()).isPresent()) {

			throw new DuplicateResourceException("User email already exists");
		}

		// -----------------------------------------------------
		// 3. Validate Phone
		// -----------------------------------------------------

		if (tenantRepository.existsByPhone(request.getPhone())) {

			throw new DuplicateResourceException("Phone already exists");
		}

		if (userRepository.existsByPhone(request.getPhone())) {

			throw new DuplicateResourceException("Phone already exists");
		}

		// -----------------------------------------------------
		// 4. Subscription Validation
		// -----------------------------------------------------

		subscriptionLimitService.checkSubscriptionActive(organizationId);

		subscriptionLimitService.checkTenantLimit(organizationId);

		// -----------------------------------------------------
		// 5. Unit is Required
		// -----------------------------------------------------

		if (request.getUnitId() == null) {

			throw new BadRequestException("Unit Id is required");
		}

		// -----------------------------------------------------
		// 6. LOCK UNIT
		// -----------------------------------------------------
		//
		// Pessimistic lock prevents two concurrent requests
		// from assigning active tenants to the same unit.
		// -----------------------------------------------------

		Unit unit = unitRepository.findByIdForUpdate(request.getUnitId())
				.orElseThrow(() -> new ResourceNotFoundException("Unit not found"));

		// -----------------------------------------------------
		// 7. Resolve Property From Unit
		// -----------------------------------------------------

		Property property = unit.getProperty();

		if (property == null) {

			throw new ResourceNotFoundException("Property not found for unit");
		}

		// -----------------------------------------------------
		// 8. Verify Unit Ownership
		// -----------------------------------------------------
		//
		// IMPORTANT:
		//
		// Unit ownership is now the authoritative permission
		// for tenant creation.
		//
		// We do NOT require:
		//
		// property.owner == currentUser
		//
		// because a property can contain units which have
		// different ownership relationships.
		// -----------------------------------------------------

		UnitOwnership ownership = unitOwnershipRepository
				.findByUnitAndUserAndStatus(unit, currentUser, UnitOwnershipStatus.ACTIVE)
				.orElseThrow(() -> new ResourceNotFoundException("Unit not found"));

		// -----------------------------------------------------
		// 9. Verify Ownership Organization
		// -----------------------------------------------------
		//
		// The active ownership must belong to the same
		// organization as the logged-in user.
		// -----------------------------------------------------

		if (ownership.getOrganization() == null || ownership.getOrganization().getId() == null
				|| !ownership.getOrganization().getId().equals(organizationId)) {

			throw new ResourceNotFoundException("Unit not found");
		}

		// -----------------------------------------------------
		// 10. Property ID Compatibility Check
		// -----------------------------------------------------

		if (request.getPropertyId() != null && !request.getPropertyId().equals(property.getId())) {

			throw new BadRequestException("Unit does not belong to the selected property");
		}

		// -----------------------------------------------------
		// 11. Unit Must Be Available
		// -----------------------------------------------------

		if (unit.getStatus() != UnitStatus.AVAILABLE) {

			throw new BadRequestException("Unit is not available");
		}

		// -----------------------------------------------------
		// 12. Prevent Multiple Active Tenants
		// -----------------------------------------------------
		//
		// This check happens AFTER the pessimistic lock.
		//
		// Therefore two concurrent requests cannot both
		// successfully create active tenants for this unit.
		// -----------------------------------------------------

		boolean activeTenantExists = tenantRepository.existsByUnitAndStatus(unit, TenantStatus.ACTIVE);

		if (activeTenantExists) {

			throw new BadRequestException("Unit already has an active tenant");
		}

		// -----------------------------------------------------
		// 13. Find TENANT Role
		// -----------------------------------------------------

		Role tenantRole = roleRepository.findByName(RoleType.TENANT)
				.orElseThrow(() -> new ResourceNotFoundException("TENANT role not found"));

		// -----------------------------------------------------
		// 14. Create Tenant User Account
		// -----------------------------------------------------

		User tenantUser = new User();

		tenantUser.setFirstName(request.getFirstName());

		tenantUser.setLastName(request.getLastName());

		tenantUser.setEmail(request.getEmail());

		tenantUser.setPhone(request.getPhone());

		tenantUser.setPassword(passwordEncoder.encode(request.getPassword()));

		tenantUser.setRole(tenantRole);

		/*
		 * Tenant belongs to the organization of the active unit ownership.
		 */
		tenantUser.setOrganization(ownership.getOrganization());

		tenantUser.setEnabled(true);

		User savedUser = userRepository.save(tenantUser);

		// -----------------------------------------------------
		// 15. Create Tenant Profile
		// -----------------------------------------------------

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

		// -----------------------------------------------------
		// 16. Legacy Property Relationship
		// -----------------------------------------------------
		//
		// Keep temporarily during migration.
		//
		// Primary relationship:
		//
		// Tenant -> Unit -> Property
		//
		// Legacy:
		//
		// Tenant -> Property
		// -----------------------------------------------------

		tenant.setProperty(property);

		// -----------------------------------------------------
		// 17. New Unit Relationship
		// -----------------------------------------------------

		tenant.setUnit(unit);

		// -----------------------------------------------------
		// 18. Linked User
		// -----------------------------------------------------

		tenant.setUser(savedUser);

		// -----------------------------------------------------
		// 19. Save Tenant
		// -----------------------------------------------------

		Tenant savedTenant = tenantRepository.save(tenant);

		// -----------------------------------------------------
		// IMPORTANT
		// -----------------------------------------------------
		//
		// DO NOT change UnitStatus here.
		//
		// Tenant creation != physical occupancy.
		//
		// Tenant created
		// ↓
		// Unit remains AVAILABLE
		//
		// Lease created
		// ↓
		// Unit becomes OCCUPIED
		// -----------------------------------------------------

		return convertToResponse(savedTenant);
	}

	// =========================================================
	// Convert Tenant -> Response
	// =========================================================

	private TenantResponseDTO convertToResponse(Tenant tenant) {

		TenantResponseDTO response = modelMapper.map(tenant, TenantResponseDTO.class);

		// -----------------------------------------------------
		// User
		// -----------------------------------------------------

		if (tenant.getUser() != null) {

			response.setUserId(tenant.getUser().getId());
		}

		// -----------------------------------------------------
		// Prefer Unit -> Property
		// -----------------------------------------------------

		Unit unit = tenant.getUnit();

		Property property = null;

		if (unit != null && unit.getProperty() != null) {

			property = unit.getProperty();

		} else if (tenant.getProperty() != null) {

			/*
			 * Temporary migration fallback.
			 */
			property = tenant.getProperty();
		}

		// -----------------------------------------------------
		// Property
		// -----------------------------------------------------

		if (property != null) {

			response.setPropertyId(property.getId());

			response.setPropertyName(property.getPropertyName());
		}

		// -----------------------------------------------------
		// Unit
		// -----------------------------------------------------

		if (unit != null) {

			response.setUnitId(unit.getId());

			response.setUnitNumber(unit.getUnitNumber());

			response.setFloorNumber(unit.getFloorNumber());
		}

		// -----------------------------------------------------
		// Created At
		// -----------------------------------------------------

		response.setCreatedAt(tenant.getCreatedAt());

		return response;
	}

	// =========================================================
	// Convert Page -> PageResponse
	// =========================================================

	private PageResponseDTO<TenantResponseDTO> convertToPageResponse(Page<Tenant> tenantPage) {

		PageResponseDTO<TenantResponseDTO> response = new PageResponseDTO<>();

		response.setContent(tenantPage.getContent().stream().map(this::convertToResponse).collect(Collectors.toList()));

		response.setPageNumber(tenantPage.getNumber());

		response.setPageSize(tenantPage.getSize());

		response.setTotalElements(tenantPage.getTotalElements());

		response.setTotalPages(tenantPage.getTotalPages());

		response.setFirst(tenantPage.isFirst());

		response.setLast(tenantPage.isLast());

		return response;
	}

	// =========================================================
	// Get All Tenants
	// =========================================================

	@Override
	@Transactional(readOnly = true)
	public PageResponseDTO<TenantResponseDTO> getAllTenants(
	        int page,
	        int size,
	        String sortBy,
	        String direction,
	        TenantStatus status) {

	    User currentUser = getCurrentUser();

	    Long organizationId =
	            getCurrentOrganizationId(currentUser);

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

	    Pageable pageable =
	            PageRequest.of(page, size, sort);

	    Page<Tenant> tenantPage =
	            tenantRepository.findAllByOrganizationAndOwnershipStatus(
	                    organizationId,
	                    UnitOwnershipStatus.ACTIVE,
	                    status,
	                    pageable
	            );

	    return convertToPageResponse(tenantPage);
	}
	// =========================================================
	// Get Tenant By ID
	// =========================================================

	@Override
	@Transactional(readOnly = true)
	public TenantResponseDTO getTenantById(Long tenantId) {

	    User currentUser = getCurrentUser();

	    Long organizationId =
	            getCurrentOrganizationId(currentUser);

	    Tenant tenant = tenantRepository
	            .findByIdAndOrganizationAndOwnershipStatus(
	                    tenantId,
	                    organizationId,
	                    UnitOwnershipStatus.ACTIVE
	            )
	            .orElseThrow(() ->
	                    new ResourceNotFoundException(
	                            "Tenant not found"));

	    return convertToResponse(tenant);
	}
	// =========================================================
	// Update Tenant
	// =========================================================

	@Override
	@Transactional
	public TenantResponseDTO updateTenant(
	        Long tenantId,
	        UpdateTenantRequestDTO request) {

		User currentUser = getCurrentUser();

		Long organizationId =
		        getCurrentOrganizationId(currentUser);

		Tenant tenant = tenantRepository
		        .findByIdAndOrganizationAndOwnershipStatus(
		                tenantId,
		                organizationId,
		                UnitOwnershipStatus.ACTIVE
		        )
		        .orElseThrow(() ->
		                new ResourceNotFoundException("Tenant not found"));

	    // -----------------------------------------------------
	    // Validate email uniqueness
	    // -----------------------------------------------------

	    String oldEmail = tenant.getEmail();
	    String newEmail = request.getEmail();

	    if (!oldEmail.equalsIgnoreCase(newEmail)) {

	        if (tenantRepository.existsByEmail(newEmail)) {
	            throw new DuplicateResourceException(
	                    "Email already exists");
	        }

	        User existingUser = userRepository
	                .findByEmail(newEmail)
	                .orElse(null);

	        if (existingUser != null
	                && (tenant.getUser() == null
	                || !existingUser.getId().equals(
	                        tenant.getUser().getId()))) {

	            throw new DuplicateResourceException(
	                    "User email already exists");
	        }
	    }

	    // -----------------------------------------------------
	    // Validate phone uniqueness
	    // -----------------------------------------------------

	    String oldPhone = tenant.getPhone();
	    String newPhone = request.getPhone();

	    if (!oldPhone.equals(newPhone)) {

	        if (tenantRepository.existsByPhone(newPhone)) {
	            throw new DuplicateResourceException(
	                    "Phone number already exists");
	        }

	        User existingUser = userRepository
	                .findByPhone(newPhone)
	                .orElse(null);

	        if (existingUser != null
	                && (tenant.getUser() == null
	                || !existingUser.getId().equals(
	                        tenant.getUser().getId()))) {

	            throw new DuplicateResourceException(
	                    "User phone number already exists");
	        }
	    }

	    // -----------------------------------------------------
	    // Lock and validate the requested unit
	    // -----------------------------------------------------

	    if (request.getUnitId() == null) {
	        throw new BadRequestException("Unit is required");
	    }

	    Unit currentUnit = tenant.getUnit();

	    boolean changingUnit = currentUnit == null
	            || !currentUnit.getId().equals(request.getUnitId());

	    Unit targetUnit = unitRepository
	            .findByIdForUpdate(request.getUnitId())
	            .orElseThrow(() ->
	                    new ResourceNotFoundException("Unit not found"));

	    Property targetProperty = targetUnit.getProperty();

	    if (targetProperty == null) {
	        throw new ResourceNotFoundException(
	                "Property not found for selected unit");
	    }

	    // -----------------------------------------------------
	    // Verify that the current user actively owns/manages
	    // the requested unit.
	    // -----------------------------------------------------

	    UnitOwnership ownership = unitOwnershipRepository
	            .findByUnitAndUserAndStatus(
	                    targetUnit,
	                    currentUser,
	                    UnitOwnershipStatus.ACTIVE)
	            .orElseThrow(() ->
	                    new ResourceNotFoundException("Unit not found"));

	    if (currentUser.getOrganization() == null
	            || ownership.getOrganization() == null
	            || !currentUser.getOrganization().getId().equals(
	                    ownership.getOrganization().getId())) {

	        throw new ResourceNotFoundException("Unit not found");
	    }

	    // -----------------------------------------------------
	    // Prevent unsafe reassignment
	    // -----------------------------------------------------

	    if (changingUnit) {

	        // A tenant must not be moved away from a unit while
	        // they have an active lease. Handle the lease lifecycle
	        // first, then retry the reassignment.
	        Lease activeLease = leaseRepository
	                .findByTenantAndStatus(
	                        tenant,
	                        LeaseStatus.ACTIVE)
	                .orElse(null);

	        if (activeLease != null) {
	            throw new BadRequestException(
	                    "Tenant has an active lease. "
	                    + "Terminate the lease before changing the unit.");
	        }

	        if (targetUnit.getStatus() != UnitStatus.AVAILABLE) {
	            throw new BadRequestException(
	                    "The selected unit is not available");
	        }

	        boolean activeTenantExists =
	                tenantRepository.existsByUnitAndStatus(
	                        targetUnit,
	                        TenantStatus.ACTIVE);

	        if (activeTenantExists) {
	            throw new BadRequestException(
	                    "The selected unit already has an active tenant");
	        }

	        // The target unit is now validated and locked.
	        // Keep the legacy property relationship in sync.
	        tenant.setUnit(targetUnit);
	        tenant.setProperty(targetProperty);
	    }

	    // -----------------------------------------------------
	    // Update tenant profile
	    // -----------------------------------------------------

	    tenant.setFirstName(request.getFirstName());
	    tenant.setLastName(request.getLastName());
	    tenant.setEmail(newEmail);
	    tenant.setPhone(newPhone);
	    tenant.setGender(request.getGender());
	    tenant.setOccupation(request.getOccupation());
	    tenant.setCompanyName(request.getCompanyName());
	    tenant.setAadhaarNumber(request.getAadhaarNumber());
	    tenant.setPermanentAddress(request.getPermanentAddress());
	    tenant.setEmergencyContact(request.getEmergencyContact());
	    tenant.setMoveInDate(request.getMoveInDate());

	    // -----------------------------------------------------
	    // Update linked login account
	    // -----------------------------------------------------

	    User tenantUser = tenant.getUser();

	    if (tenantUser != null) {
	        tenantUser.setFirstName(request.getFirstName());
	        tenantUser.setLastName(request.getLastName());
	        tenantUser.setEmail(newEmail);
	        tenantUser.setPhone(newPhone);

	        userRepository.save(tenantUser);
	    }

	    // -----------------------------------------------------
	    // Save tenant
	    // -----------------------------------------------------

	    Tenant updatedTenant = tenantRepository.save(tenant);

	    return convertToResponse(updatedTenant);
	}
	// =========================================================
	// Get My Profile
	// =========================================================

	@Override
	@Transactional(readOnly = true)
	public TenantResponseDTO getMyProfile() {

		User currentUser = getCurrentUser();

		Tenant tenant = tenantRepository.findByUser(currentUser)
				.orElseThrow(() -> new ResourceNotFoundException("Tenant profile not found"));

		return convertToResponse(tenant);
	}

	// =========================================================
	// Deactivate Tenant
	// =========================================================

	@Transactional
	@Override
	public void deactivateTenant(Long tenantId) {

	    User currentUser = getCurrentUser();

	    Long organizationId =
	            getCurrentOrganizationId(currentUser);

	    Tenant tenant = tenantRepository
	            .findByIdAndOrganizationAndOwnershipStatus(
	                    tenantId,
	                    organizationId,
	                    UnitOwnershipStatus.ACTIVE
	            )
	            .orElseThrow(() ->
	                    new ResourceNotFoundException("Tenant not found"));

	    // Keep the existing active lease check,
	    // tenant deactivation and login disabling logic.

		// -----------------------------------------------------
		// Active Lease Check
		// -----------------------------------------------------

		Lease activeLease = leaseRepository.findByTenantAndStatus(tenant, LeaseStatus.ACTIVE).orElse(null);

		if (activeLease != null) {

			throw new BadRequestException(
					"Tenant has an active lease. " + "Terminate the lease before deactivating " + "the tenant.");
		}

		// -----------------------------------------------------
		// Deactivate Tenant
		// -----------------------------------------------------

		tenant.setStatus(TenantStatus.INACTIVE);

		tenant.setMoveOutDate(LocalDate.now());

		// -----------------------------------------------------
		// DO NOT CHANGE UNIT STATUS
		// -----------------------------------------------------
		//
		// Lease lifecycle controls occupancy.
		//
		// ACTIVE lease -> OCCUPIED
		// TERMINATED lease -> AVAILABLE
		// EXPIRED lease -> AVAILABLE
		// -----------------------------------------------------

		// -----------------------------------------------------
		// Disable Tenant Login
		// -----------------------------------------------------

		User tenantUser = tenant.getUser();

		if (tenantUser != null) {

			tenantUser.setEnabled(false);

			userRepository.save(tenantUser);
		}

		// -----------------------------------------------------
		// Save Tenant
		// -----------------------------------------------------

		tenantRepository.save(tenant);
	}

	// =========================================================
	// Get My Property
	// =========================================================

	@Override
	@Transactional(readOnly = true)
	public PropertyResponseDTO getMyProperty() {

		User currentUser = getCurrentUser();

		Tenant tenant = tenantRepository.findByUser(currentUser)
				.orElseThrow(() -> new ResourceNotFoundException("Tenant profile not found"));

		// -----------------------------------------------------
		// Prefer Unit -> Property
		// -----------------------------------------------------

		Property property = null;

		if (tenant.getUnit() != null && tenant.getUnit().getProperty() != null) {

			property = tenant.getUnit().getProperty();

		} else if (tenant.getProperty() != null) {

			/*
			 * Temporary migration fallback.
			 */
			property = tenant.getProperty();
		}

		if (property == null) {

			throw new ResourceNotFoundException("Property not found for tenant");
		}

		// -----------------------------------------------------
		// Convert Property Response
		// -----------------------------------------------------

		PropertyResponseDTO response = modelMapper.map(property, PropertyResponseDTO.class);

		if (property.getOwner() != null) {

			response.setOwnerId(property.getOwner().getId());

			response.setOwnerName(property.getOwner().getFirstName() + " " + property.getOwner().getLastName());
		}

		return response;
	}

	// =========================================================
	// Update My Profile
	// =========================================================

	@Override
	@Transactional
	public TenantResponseDTO updateMyProfile(UpdateMyTenantRequestDTO request) {

		User currentUser = getCurrentUser();

		Tenant tenant = tenantRepository.findByUser(currentUser)
				.orElseThrow(() -> new ResourceNotFoundException("Tenant profile not found"));

		// -----------------------------------------------------
		// Phone Validation
		// -----------------------------------------------------

		String oldPhone = tenant.getPhone();

		String newPhone = request.getPhone();

		if (!oldPhone.equals(newPhone)) {

			if (tenantRepository.existsByPhone(newPhone)) {

				throw new DuplicateResourceException("Phone number already exists");
			}

			User existingUser = userRepository.findByPhone(newPhone).orElse(null);

			if (existingUser != null && !existingUser.getId().equals(currentUser.getId())) {

				throw new DuplicateResourceException("Phone number already exists");
			}
		}

		// -----------------------------------------------------
		// Update Tenant Profile
		// -----------------------------------------------------

		tenant.setFirstName(request.getFirstName());

		tenant.setLastName(request.getLastName());

		tenant.setPhone(newPhone);

		tenant.setGender(request.getGender());

		tenant.setOccupation(request.getOccupation());

		tenant.setCompanyName(request.getCompanyName());

		tenant.setPermanentAddress(request.getPermanentAddress());

		tenant.setEmergencyContact(request.getEmergencyContact());

		// -----------------------------------------------------
		// Synchronize User
		// -----------------------------------------------------

		User tenantUser = tenant.getUser();

		if (tenantUser != null) {

			tenantUser.setFirstName(request.getFirstName());

			tenantUser.setLastName(request.getLastName());

			tenantUser.setPhone(newPhone);

			userRepository.save(tenantUser);
		}

		// -----------------------------------------------------
		// Save Tenant
		// -----------------------------------------------------

		Tenant updated = tenantRepository.save(tenant);

		return convertToResponse(updated);
	}

	// =========================================================
	// Filter Tenants
	// =========================================================

	@Override
	@Transactional(readOnly = true)
	public PageResponseDTO<TenantResponseDTO> filterTenants(
	        TenantFilterRequestDTO request,
	        int page,
	        int size,
	        String sortBy,
	        String direction) {

	    User currentUser = getCurrentUser();

	    Long organizationId =
	            getCurrentOrganizationId(currentUser);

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

	    Pageable pageable =
	            PageRequest.of(page, size, sort);

	    Page<Tenant> tenantPage =
	            tenantRepository.findAll(
	                    TenantSpecification.filterTenants(
	                            organizationId,
	                            request.getSearch(),
	                            request.getStatus(),
	                            request.getOccupation(),
	                            request.getCompanyName()
	                    ),
	                    pageable
	            );

	    return convertToPageResponse(tenantPage);
	}
}
