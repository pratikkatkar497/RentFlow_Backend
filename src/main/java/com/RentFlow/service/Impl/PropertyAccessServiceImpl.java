package com.RentFlow.service.Impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.response.PropertyAccessResponseDTO;
import com.RentFlow.entity.Organization;
import com.RentFlow.entity.Property;
import com.RentFlow.entity.PropertyAccess;
import com.RentFlow.entity.User;
import com.RentFlow.enums.PropertyAccessStatus;
import com.RentFlow.enums.PropertyAccessType;
import com.RentFlow.enums.RoleType;
import com.RentFlow.exception.AccessDeniedException;
import com.RentFlow.exception.BadRequestException;
import com.RentFlow.exception.DuplicateResourceException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.PropertyAccessRepository;
import com.RentFlow.repository.PropertyRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.PropertyAccessService;

@Service
public class PropertyAccessServiceImpl
        implements PropertyAccessService {

    private final PropertyAccessRepository propertyAccessRepository;
    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;

    public PropertyAccessServiceImpl(
            PropertyAccessRepository propertyAccessRepository,
            PropertyRepository propertyRepository,
            UserRepository userRepository) {

        this.propertyAccessRepository =
                propertyAccessRepository;

        this.propertyRepository =
                propertyRepository;

        this.userRepository =
                userRepository;
    }

    // =========================================================
    // GRANT MANAGER ACCESS
    // =========================================================

    @Override
    @Transactional
    public PropertyAccessResponseDTO grantManagerAccess(
            Long propertyId,
            Long managerUserId) {

        User currentUser = getCurrentUser();

        validateAuthenticatedUser(currentUser);

        // Only OWNER can manage PropertyAccess.
        if (!isOwner(currentUser)) {
            throw new AccessDeniedException(
                    "Only organization owner can manage property access");
        }

        Organization organization =
                currentUser.getOrganization();

        if (organization == null) {
            throw new BadRequestException(
                    "Current user is not associated with an organization");
        }

        // ---------------------------------------------------------
        // Find property only inside current organization.
        //
        // This prevents:
        //
        // /properties/999
        //
        // from being used to access another organization's
        // property.
        // ---------------------------------------------------------

        Property property =
                propertyRepository
                        .findByIdAndOrganizationId(
                                propertyId,
                                organization.getId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Property not found"));

        // ---------------------------------------------------------
        // Validate manager
        // ---------------------------------------------------------

        User manager =
                userRepository
                        .findById(managerUserId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Manager user not found"));

        validateManager(manager, organization);

        // ---------------------------------------------------------
        // Existing access
        //
        // We lock the row when it already exists.
        // ---------------------------------------------------------

        PropertyAccess access;

        try {

            access =
                    propertyAccessRepository
                            .findByPropertyAndUserForUpdate(
                                    property,
                                    manager)
                            .orElse(null);

            if (access != null) {

                // Already active
                if (access.getStatus()
                        == PropertyAccessStatus.ACTIVE) {

                    throw new DuplicateResourceException(
                            "Manager already has access to this property");
                }

                // -------------------------------------------------
                // Previously revoked.
                //
                // Reactivate instead of creating another row.
                // -------------------------------------------------

                access.setOrganization(organization);
                access.setAccessType(
                        PropertyAccessType.MANAGER);
                access.setStatus(
                        PropertyAccessStatus.ACTIVE);
                access.setGrantedAt(
                        LocalDateTime.now());
                access.setRevokedAt(null);

            } else {

                // -------------------------------------------------
                // First-time access
                // -------------------------------------------------

                access = new PropertyAccess();

                access.setProperty(property);
                access.setOrganization(organization);
                access.setUser(manager);
                access.setAccessType(
                        PropertyAccessType.MANAGER);
                access.setStatus(
                        PropertyAccessStatus.ACTIVE);
                access.setGrantedAt(
                        LocalDateTime.now());
                access.setRevokedAt(null);
            }

            access =
                    propertyAccessRepository.saveAndFlush(
                            access);

        } catch (DataIntegrityViolationException ex) {

            /*
             * Database UNIQUE(property_id, user_id) is the
             * final protection against concurrent duplicate
             * access creation.
             */

            throw new DuplicateResourceException(
                    "Manager already has access to this property");
        }

        return toResponse(access);
    }

    // =========================================================
    // REVOKE MANAGER ACCESS
    // =========================================================

    @Override
    @Transactional
    public void revokeManagerAccess(
            Long propertyId,
            Long managerUserId) {

        User currentUser = getCurrentUser();

        validateAuthenticatedUser(currentUser);

        if (!isOwner(currentUser)) {
            throw new AccessDeniedException(
                    "Only organization owner can manage property access");
        }

        Organization organization =
                currentUser.getOrganization();

        if (organization == null) {
            throw new BadRequestException(
                    "Current user is not associated with an organization");
        }

        Property property =
                propertyRepository
                        .findByIdAndOrganizationId(
                                propertyId,
                                organization.getId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Property not found"));

        User manager =
                userRepository
                        .findById(managerUserId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Manager user not found"));

        // Prevent accidentally revoking a user from another org.
        if (manager.getOrganization() == null
                || !organization.getId()
                        .equals(manager.getOrganization().getId())) {

            throw new AccessDeniedException(
                    "Manager does not belong to your organization");
        }

        PropertyAccess access =
                propertyAccessRepository
                        .findByPropertyAndOrganizationAndUser(
                                property,
                                organization,
                                manager)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Property access not found"));

        if (access.getStatus()
                == PropertyAccessStatus.INACTIVE) {

            return;
        }

        access.setStatus(
                PropertyAccessStatus.INACTIVE);

        access.setRevokedAt(
                LocalDateTime.now());

        propertyAccessRepository.save(access);
    }

    // =========================================================
    // GET PROPERTY ACCESS
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<PropertyAccessResponseDTO> getPropertyAccess(
            Long propertyId) {

        User currentUser = getCurrentUser();

        validateAuthenticatedUser(currentUser);

        /*
         * We intentionally make this OWNER-only.
         *
         * A manager does not need to see all users who have
         * operational access to the property.
         */

        if (!isOwner(currentUser)) {
            throw new AccessDeniedException(
                    "Only organization owner can view property access");
        }

        Organization organization =
                currentUser.getOrganization();

        if (organization == null) {
            throw new BadRequestException(
                    "Current user is not associated with an organization");
        }

        Property property =
                propertyRepository
                        .findByIdAndOrganizationId(
                                propertyId,
                                organization.getId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Property not found"));

        return propertyAccessRepository
                .findByPropertyAndStatus(
                        property,
                        PropertyAccessStatus.ACTIVE)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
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

            throw new AccessDeniedException(
                    "User is not authenticated");
        }

        String email =
                authentication.getName();

        return userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Authenticated user not found"));
    }

    // =========================================================
    // USER VALIDATION
    // =========================================================

    private void validateAuthenticatedUser(
            User user) {

        if (user == null) {
            throw new AccessDeniedException(
                    "User is not authenticated");
        }

        if (!Boolean.TRUE.equals(
                user.getEnabled())) {

            throw new AccessDeniedException(
                    "User account is disabled");
        }

        if (user.getRole() == null) {
            throw new AccessDeniedException(
                    "User role is not configured");
        }
    }

    // =========================================================
    // OWNER CHECK
    // =========================================================

    private boolean isOwner(User user) {

        return user.getRole() != null
                && user.getRole().getName()
                        == RoleType.OWNER;
    }

    // =========================================================
    // MANAGER VALIDATION
    // =========================================================

    private void validateManager(
            User manager,
            Organization organization) {

        if (manager == null) {
            throw new ResourceNotFoundException(
                    "Manager user not found");
        }

        if (!Boolean.TRUE.equals(
                manager.getEnabled())) {

            throw new BadRequestException(
                    "Manager account is disabled");
        }

        if (manager.getRole() == null
                || manager.getRole().getName()
                        != RoleType.MANAGER) {

            throw new BadRequestException(
                    "Selected user is not a manager");
        }

        if (manager.getOrganization() == null
                || !organization.getId()
                        .equals(
                                manager.getOrganization().getId())) {

            throw new AccessDeniedException(
                    "Manager does not belong to your organization");
        }
    }

    // =========================================================
    // ENTITY → RESPONSE DTO
    // =========================================================

    private PropertyAccessResponseDTO toResponse(
            PropertyAccess access) {

        PropertyAccessResponseDTO response =
                new PropertyAccessResponseDTO();

        response.setId(
                access.getId());

        response.setPropertyId(
                access.getProperty().getId());

        response.setOrganizationId(
                access.getOrganization().getId());

        response.setUserId(
                access.getUser().getId());

        response.setUserName(
                access.getUser().getFirstName()
                        + " "
                        + access.getUser().getLastName());

        response.setUserEmail(
                access.getUser().getEmail());

        response.setAccessType(
                access.getAccessType());

        response.setStatus(
                access.getStatus());

        response.setGrantedAt(
                access.getGrantedAt());

        response.setRevokedAt(
                access.getRevokedAt());

        return response;
    }
}