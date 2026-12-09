
package com.RentFlow.service.Impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.request.OrganizationRequestDTO;
import com.RentFlow.dto.response.OrganizationOverviewDTO;
import com.RentFlow.dto.response.OrganizationResponseDTO;
import com.RentFlow.entity.Organization;
import com.RentFlow.entity.Subscription;
import com.RentFlow.entity.User;
import com.RentFlow.enums.OrganizationStatus;
import com.RentFlow.enums.RoleType;
import com.RentFlow.enums.UnitOwnershipStatus;
import com.RentFlow.exception.BusinessException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.OrganizationRepository;
import com.RentFlow.repository.SubscriptionRepository;
import com.RentFlow.repository.TenantRepository;
import com.RentFlow.repository.UnitOwnershipRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.OrganizationService;

@Service
@Transactional
public class OrganizationServiceImpl implements OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final UnitOwnershipRepository unitOwnershipRepository;
    private final TenantRepository tenantRepository;
    private final SubscriptionRepository subscriptionRepository;

    public OrganizationServiceImpl(
            OrganizationRepository organizationRepository,
            UserRepository userRepository,
            UnitOwnershipRepository unitOwnershipRepository,
            TenantRepository tenantRepository,
            SubscriptionRepository subscriptionRepository) {

        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.unitOwnershipRepository = unitOwnershipRepository;
        this.tenantRepository = tenantRepository;
        this.subscriptionRepository = subscriptionRepository;
    }

    @Override
    public OrganizationResponseDTO createOrganization(
            OrganizationRequestDTO request) {

        String slug = request.getSlug().trim().toLowerCase();

        if (organizationRepository.existsBySlug(slug)) {
            throw new BusinessException(
                    "Organization slug already exists: " + slug);
        }

        Organization organization = new Organization();

        organization.setName(request.getName().trim());
        organization.setDescription(request.getDescription());
        organization.setSlug(slug);
        organization.setStatus(OrganizationStatus.ACTIVE);

        Organization savedOrganization =
                organizationRepository.save(organization);

        return mapToResponse(savedOrganization);
    }

    @Override
    @Transactional(readOnly = true)
    public OrganizationResponseDTO getOrganizationById(Long id) {

        Organization organization = organizationRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Organization not found with id: " + id));

        return mapToResponse(organization);
    }

    // ORGANIZATION 360 OVERVIEW
    @Override
    @Transactional(readOnly = true)
    public OrganizationOverviewDTO getOrganizationOverview(Long id) {

        Organization organization = organizationRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Organization not found with id: " + id));

        OrganizationOverviewDTO overview =
                new OrganizationOverviewDTO();

        overview.setOrganization(mapToResponse(organization));

        overview.setTotalUsers(
                userRepository.countByOrganizationId(id));

        overview.setActiveUsers(
                userRepository.countByOrganizationIdAndEnabledTrue(id));

        overview.setTotalProperties(
                unitOwnershipRepository
                        .countDistinctPropertiesByOrganizationIdAndStatus(
                                id, UnitOwnershipStatus.ACTIVE));

        overview.setManagedUnits(
                unitOwnershipRepository
                        .countDistinctUnitsByOrganizationIdAndStatus(
                                id, UnitOwnershipStatus.ACTIVE));

        overview.setTotalTenants(
                tenantRepository.countByOrganizationAndActiveUnitOwnership(
                        id, UnitOwnershipStatus.ACTIVE));

        subscriptionRepository.findByOrganizationId(id)
                .ifPresent(subscription ->
                        mapSubscriptionOverview(subscription, overview));

        return overview;
    }

    private void mapSubscriptionOverview(
            Subscription subscription,
            OrganizationOverviewDTO overview) {

        overview.setSubscriptionAssigned(true);
        overview.setSubscriptionId(subscription.getId());
        overview.setSubscriptionStatus(subscription.getStatus());
        overview.setSubscriptionPrice(subscription.getPrice());
        overview.setSubscriptionStartDate(subscription.getStartDate());
        overview.setSubscriptionEndDate(subscription.getEndDate());
        overview.setRenewalDate(subscription.getRenewalDate());
        overview.setAutoRenew(subscription.getAutoRenew());

        if (subscription.getPlan() != null) {
            overview.setPlanName(subscription.getPlan().getName());
            overview.setBillingCycle(
                    subscription.getPlan().getBillingCycle());

            overview.setMaxProperties(
                    subscription.getPlan().getMaxProperties());

            overview.setMaxUnits(
                    subscription.getPlan().getMaxUnits());

            overview.setMaxTenants(
                    subscription.getPlan().getMaxTenants());

            overview.setMaxUsers(
                    subscription.getPlan().getMaxUsers());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrganizationResponseDTO> getAllOrganizations() {

        return organizationRepository
                .findAllByOrderByIdDesc()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrganizationResponseDTO> getAllActiveOrganizations() {

        return organizationRepository
                .findByStatus(OrganizationStatus.ACTIVE)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public OrganizationResponseDTO updateOrganization(
            Long id,
            OrganizationRequestDTO request) {

        Organization organization = organizationRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Organization not found with id: " + id));

        // Slug is intentionally immutable.
        organization.setName(request.getName().trim());
        organization.setDescription(request.getDescription());

        Organization updatedOrganization =
                organizationRepository.save(organization);

        return mapToResponse(updatedOrganization);
    }

    @Override
    public void deactivateOrganization(Long id) {

        Organization organization = organizationRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Organization not found with id: " + id));

        if (organization.getStatus() == OrganizationStatus.SUSPENDED) {
            throw new BusinessException(
                    "Organization is already suspended");
        }

        if (organization.getStatus() == OrganizationStatus.CLOSED) {
            throw new BusinessException(
                    "Closed organization cannot be suspended");
        }

        organization.setStatus(OrganizationStatus.SUSPENDED);
        organizationRepository.save(organization);
    }

    @Override
    public void activateOrganization(Long id) {

        Organization organization = organizationRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Organization not found with id: " + id));

        if (organization.getStatus() == OrganizationStatus.ACTIVE) {
            throw new BusinessException(
                    "Organization is already active");
        }

        if (organization.getStatus() == OrganizationStatus.CLOSED) {
            throw new BusinessException(
                    "Closed organization cannot be activated");
        }

        organization.setStatus(OrganizationStatus.ACTIVE);
        organizationRepository.save(organization);
    }

    @Override
    public void assignOwner(Long organizationId, Long ownerId) {

        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Organization not found with id: " + organizationId));

        if (organization.getStatus() != OrganizationStatus.ACTIVE) {
            throw new BusinessException(
                    "Cannot assign owner to a non-active organization");
        }

        if (organization.getOwner() != null) {

            if (organization.getOwner().getId().equals(ownerId)) {
                throw new BusinessException(
                        "This user is already the primary owner");
            }

            throw new BusinessException(
                    "Organization already has a primary owner");
        }

        User owner = userRepository
                .findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Owner not found with id: " + ownerId));

        if (owner.getRole() == null
                || owner.getRole().getName() != RoleType.OWNER) {
            throw new BusinessException(
                    "Selected user is not an OWNER");
        }

        if (!Boolean.TRUE.equals(owner.getEnabled())) {
            throw new BusinessException(
                    "Cannot assign an inactive owner");
        }

        if (owner.getOrganization() == null
                || !organization.getId().equals(
                        owner.getOrganization().getId())) {
            throw new BusinessException(
                    "Owner does not belong to this organization");
        }

        organization.setOwner(owner);
        organizationRepository.save(organization);
    }

    @Override
    @Transactional(readOnly = true)
    public OrganizationResponseDTO getMyOrganization() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            throw new BusinessException("Authentication required");
        }

        User currentUser = userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Current user not found"));

        if (currentUser.getRole() == null
                || currentUser.getRole().getName() != RoleType.OWNER) {
            throw new BusinessException(
                    "Only OWNER can access this organization endpoint");
        }

        if (currentUser.getOrganization() == null) {
            throw new ResourceNotFoundException(
                    "No organization is assigned to the current owner");
        }

        return mapToResponse(currentUser.getOrganization());
    }

    private OrganizationResponseDTO mapToResponse(
            Organization organization) {

        OrganizationResponseDTO response =
                new OrganizationResponseDTO();

        response.setId(organization.getId());
        response.setName(organization.getName());
        response.setDescription(organization.getDescription());
        response.setSlug(organization.getSlug());
        response.setStatus(organization.getStatus());
        response.setCreatedAt(organization.getCreatedAt());
        response.setUpdatedAt(organization.getUpdatedAt());

        User owner = organization.getOwner();

        if (owner != null) {
            response.setOwnerId(owner.getId());
            response.setOwnerName(
                    owner.getFirstName() + " " + owner.getLastName());
            response.setOwnerEmail(owner.getEmail());
        }

        return response;
    }
}
