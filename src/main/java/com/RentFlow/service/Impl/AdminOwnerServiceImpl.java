package com.RentFlow.service.Impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.request.CreateOwnerRequestDTO;
import com.RentFlow.dto.request.UpdateOwnerRequestDTO;
import com.RentFlow.dto.response.AdminUserResponseDTO;
import com.RentFlow.entity.Organization;
import com.RentFlow.entity.Role;
import com.RentFlow.entity.User;
import com.RentFlow.enums.OrganizationStatus;
import com.RentFlow.enums.RoleType;
import com.RentFlow.exception.BusinessException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.OrganizationRepository;
import com.RentFlow.repository.RoleRepository;
import com.RentFlow.repository.SubscriptionRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.AdminOwnerService;
import com.RentFlow.service.SubscriptionLimitService;

@Service
@Transactional
public class AdminOwnerServiceImpl
        implements AdminOwnerService {

    private final UserRepository userRepository;

    private final RoleRepository roleRepository;

    private final OrganizationRepository
            organizationRepository;

    private final PasswordEncoder passwordEncoder;

    private final SubscriptionLimitService
            subscriptionLimitService;
    
    private final SubscriptionRepository subscriptionRepository;

    public AdminOwnerServiceImpl(
            UserRepository userRepository,
            RoleRepository roleRepository,
            OrganizationRepository organizationRepository,
            PasswordEncoder passwordEncoder,
            SubscriptionRepository subscriptionRepository,
            SubscriptionLimitService subscriptionLimitService) {

        this.userRepository =
                userRepository;

        this.roleRepository =
                roleRepository;

        this.organizationRepository =
                organizationRepository;

        this.passwordEncoder =
                passwordEncoder;

        this.subscriptionLimitService =
                subscriptionLimitService;
        this.subscriptionRepository = subscriptionRepository;
    }

    @Override
    public AdminUserResponseDTO createOwner(
            CreateOwnerRequestDTO request) {

        // =====================================================
        // 1. Find organization
        // =====================================================

        Organization organization =
                organizationRepository
                        .findById(
                                request.getOrganizationId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Organization not found with id: "
                                                + request.getOrganizationId()));

        // =====================================================
        // 2. Organization must be ACTIVE
        // =====================================================

        if (organization.getStatus()
                != OrganizationStatus.ACTIVE) {

            throw new BusinessException(
                    "Cannot create owner for a non-active organization");
        }

        // =====================================================
        // 3. Only one primary OWNER per organization
        // =====================================================

        if (organization.getOwner() != null) {

            throw new BusinessException(
                    "Organization already has a primary owner");
        }

        /*
         * Protect against inconsistent database state:
         *
         * organization.owner_id may be NULL while an OWNER
         * user already exists for this organization.
         */
        User existingOrganizationOwner =
                userRepository
                        .findFirstByOrganizationIdAndRole_Name(
                                organization.getId(),
                                RoleType.OWNER)
                        .orElse(null);

        if (existingOrganizationOwner != null) {

            throw new BusinessException(
                    "Organization already has an OWNER");
        }

        // =====================================================
        // 4. Subscription must be active
        // =====================================================

        subscriptionLimitService
                .checkSubscriptionActive(
                        organization.getId());

        // =====================================================
        // 5. OWNER consumes one staff seat
        // =====================================================

        subscriptionLimitService
                .checkUserLimit(
                        organization.getId());

        // =====================================================
        // 6. Normalize email
        // =====================================================

        String email =
                request.getEmail()
                        .trim()
                        .toLowerCase();

        String phone =
                request.getPhone()
                        .trim();

        // =====================================================
        // 7. Duplicate email
        // =====================================================

        if (userRepository.existsByEmail(
                email)) {

            throw new BusinessException(
                    "Email is already registered");
        }

        // =====================================================
        // 8. Duplicate phone
        // =====================================================

        if (userRepository.existsByPhone(
                phone)) {

            throw new BusinessException(
                    "Phone number is already registered");
        }

        // =====================================================
        // 9. Find OWNER role
        // =====================================================

        Role ownerRole =
                roleRepository
                        .findByName(
                                RoleType.OWNER)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "OWNER role not found"));

        // =====================================================
        // 10. Create OWNER
        // =====================================================

        User owner =
                new User();

        owner.setFirstName(
                request.getFirstName()
                        .trim());

        owner.setLastName(
                request.getLastName()
                        .trim());

        owner.setEmail(
                email);

        owner.setPhone(
                phone);

        owner.setPassword(
                passwordEncoder.encode(
                        request.getPassword()));

        owner.setEnabled(
                true);

        owner.setRole(
                ownerRole);

        owner.setOrganization(
                organization);

        User savedOwner =
                userRepository.save(
                        owner);

        // =====================================================
        // 11. Set primary organization owner
        // =====================================================

        organization.setOwner(
                savedOwner);

        organizationRepository.save(
                organization);

        // =====================================================
        // 12. Response
        // =====================================================

        return mapToResponse(
                savedOwner);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminUserResponseDTO>
            getAllOwners() {

        return userRepository
                .findByRole_NameOrderByIdDesc(
                        RoleType.OWNER)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public AdminUserResponseDTO getOwnerById(
            Long id) {

        User user =
                userRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Owner not found with id: "
                                                + id));

        if (user.getRole() == null
                || user.getRole().getName()
                        != RoleType.OWNER) {

            throw new ResourceNotFoundException(
                    "Owner not found with id: "
                            + id);
        }

        return mapToResponse(
                user);
    }

    @Override
    public AdminUserResponseDTO updateOwnerStatus(
            Long id,
            boolean enabled) {

        User owner =
                userRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Owner not found with id: "
                                                + id));

        if (owner.getRole() == null
                || owner.getRole().getName()
                        != RoleType.OWNER) {

            throw new ResourceNotFoundException(
                    "Owner not found with id: "
                            + id);
        }

        // =====================================================
        // Do not disable the primary organization owner
        // =====================================================

        if (!enabled
                && owner.getOrganization() != null) {

            Organization organization =
                    owner.getOrganization();

            if (organization.getOwner() != null
                    && organization.getOwner()
                            .getId()
                            .equals(owner.getId())) {

                throw new BusinessException(
                        "Primary organization owner cannot be disabled. "
                                + "Suspend the organization instead.");
            }
        }

        owner.setEnabled(
                enabled);

        User updatedOwner =
                userRepository.save(
                        owner);

        return mapToResponse(
                updatedOwner);
    }

    @Override
    public AdminUserResponseDTO updateOwner(
            Long id,
            UpdateOwnerRequestDTO request) {

        User owner =
                userRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Owner not found with id: "
                                                + id));

        if (owner.getRole() == null
                || owner.getRole().getName()
                        != RoleType.OWNER) {

            throw new ResourceNotFoundException(
                    "Owner not found with id: "
                            + id);
        }

        String phone =
                request.getPhone()
                        .trim();

        if (!phone.equals(
                owner.getPhone())
                && userRepository.existsByPhone(
                        phone)) {

            throw new BusinessException(
                    "Phone number is already registered");
        }

        owner.setFirstName(
                request.getFirstName()
                        .trim());

        owner.setLastName(
                request.getLastName()
                        .trim());

        owner.setPhone(
                phone);

        User updatedOwner =
                userRepository.save(
                        owner);

        return mapToResponse(
                updatedOwner);
    }

    private AdminUserResponseDTO mapToResponse(
            User user) {

        AdminUserResponseDTO response =
                new AdminUserResponseDTO();

        response.setId(
                user.getId());

        response.setFirstName(
                user.getFirstName());

        response.setLastName(
                user.getLastName());

        response.setEmail(
                user.getEmail());

        response.setPhone(
                user.getPhone());

        response.setEnabled(
                user.getEnabled());

        if (user.getRole() != null) {

            response.setRole(
                    user.getRole()
                            .getName()
                            .name());
        }

        if (user.getOrganization() != null) {

            response.setOrganizationId(
                    user.getOrganization()
                            .getId());

            response.setOrganizationName(
                    user.getOrganization()
                            .getName());
        }
        subscriptionRepository
        .findByOrganizationId(user.getOrganization().getId())
        .ifPresent(subscription -> {
            if (subscription.getPlan() != null) {
                response.setPlanName(
                        subscription.getPlan().getName()
                );
            }
        });

        response.setCreatedAt(
                user.getCreatedAt());

        response.setUpdatedAt(
                user.getUpdatedAt());

        return response;
    }
}