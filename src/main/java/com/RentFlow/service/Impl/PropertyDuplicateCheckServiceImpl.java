package com.RentFlow.service.Impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.request.PropertyRequestDTO;
import com.RentFlow.dto.response.PropertyDuplicateCandidateDTO;
import com.RentFlow.dto.response.PropertyDuplicateCheckResponseDTO;
import com.RentFlow.entity.Organization;
import com.RentFlow.entity.Property;
import com.RentFlow.entity.User;
import com.RentFlow.enums.OrganizationStatus;
import com.RentFlow.enums.RoleType;
import com.RentFlow.exception.AccessDeniedException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.PropertyRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.PropertyDuplicateCheckService;
import com.RentFlow.util.PropertyAddressNormalizer;

@Service
public class PropertyDuplicateCheckServiceImpl
        implements PropertyDuplicateCheckService {

    private final PropertyRepository propertyRepository;

    private final UserRepository userRepository;

    public PropertyDuplicateCheckServiceImpl(
            PropertyRepository propertyRepository,
            UserRepository userRepository) {

        this.propertyRepository =
                propertyRepository;

        this.userRepository =
                userRepository;
    }

    // =========================================================
    // CHECK DUPLICATE
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public PropertyDuplicateCheckResponseDTO
    checkForPossibleDuplicate(
            PropertyRequestDTO request) {

        // -----------------------------------------------------
        // 1. CURRENT USER
        // -----------------------------------------------------

        User currentUser =
                getCurrentUser();

        // -----------------------------------------------------
        // 2. ONLY OWNER CAN USE PROPERTY CREATION DISCOVERY
        //
        // This keeps the first version aligned with the current
        // Property creation rule.
        // -----------------------------------------------------

        requireOwner(currentUser);

        // -----------------------------------------------------
        // 3. CURRENT ORGANIZATION
        // -----------------------------------------------------

        Organization organization =
                getCurrentOrganization(
                        currentUser);

        // -----------------------------------------------------
        // 4. BUILD SAME PHYSICAL IDENTITY USED BY PROPERTY
        // -----------------------------------------------------

        String physicalIdentityKey =
                buildPhysicalIdentityKey(request);

        // -----------------------------------------------------
        // 5. GLOBAL SEARCH
        //
        // IMPORTANT:
        //
        // This searches ALL organizations.
        //
        // It does NOT mean that matching records are definitely
        // the same physical/legal property.
        //
        // It only identifies possible duplicates.
        // -----------------------------------------------------

        List<Property> candidates =
                propertyRepository.findAll()
                        .stream()
                        .filter(property ->
                                physicalIdentityKey.equals(
                                        PropertyAddressNormalizer.buildKey(
                                                property.getAddressLine1(),
                                                property.getAddressLine2(),
                                                property.getCity(),
                                                property.getState(),
                                                property.getCountry(),
                                                property.getPostalCode())))
                        .collect(Collectors.toList());

        // -----------------------------------------------------
        // 6. BUILD RESPONSE
        // -----------------------------------------------------

        List<PropertyDuplicateCandidateDTO>
                candidateResponses =
                candidates
                        .stream()
                        .map(property ->
                                convertToCandidate(
                                        property,
                                        organization))
                        .collect(Collectors.toList());

        PropertyDuplicateCheckResponseDTO response =
                new PropertyDuplicateCheckResponseDTO();

        response.setPossibleDuplicate(
                !candidateResponses.isEmpty());

        response.setCandidateCount(
                candidateResponses.size());

        response.setCandidates(
                candidateResponses);

        return response;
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
    // CURRENT ORGANIZATION
    // =========================================================

    private Organization getCurrentOrganization(
            User user) {

        if (user == null) {

            throw new AccessDeniedException(
                    "User is not available");
        }

        Organization organization =
                user.getOrganization();

        if (organization == null) {

            throw new AccessDeniedException(
                    "User is not associated with an organization");
        }

        if (organization.getStatus() == null) {

            throw new AccessDeniedException(
                    "Organization status is not configured");
        }

        if (organization.getStatus()
                != OrganizationStatus.ACTIVE) {

            throw new AccessDeniedException(
                    "Organization is not active");
        }

        return organization;
    }

    // =========================================================
    // OWNER CHECK
    // =========================================================

    private void requireOwner(
            User user) {

        if (user.getRole() == null ||
                user.getRole().getName() == null) {

            throw new AccessDeniedException(
                    "User role is not configured");
        }

        if (user.getRole().getName()
                != RoleType.OWNER) {

            throw new AccessDeniedException(
                    "Only organization owners can perform this action");
        }
    }

    // =========================================================
    // NORMALIZE
    // =========================================================

    private String normalizeValue(
            String value) {

        if (value == null) {

            return "";
        }

        return value
                .trim()
                .replaceAll("\\s+", " ")
                .toLowerCase();
    }

    // =========================================================
    // PHYSICAL IDENTITY
    //
    // MUST remain identical to the existing PropertyServiceImpl
    // implementation.
    //
    // Property name is intentionally NOT included.
    // =========================================================

    private String buildPhysicalIdentityKey(PropertyRequestDTO request) {
        return PropertyAddressNormalizer.buildKey(
                request.getAddressLine1(),
                request.getAddressLine2(),
                request.getCity(),
                request.getState(),
                request.getCountry(),
                request.getPostalCode()
        );
    }

    // =========================================================
    // PROPERTY → CANDIDATE DTO
    // =========================================================

    private PropertyDuplicateCandidateDTO
    convertToCandidate(
            Property property,
            Organization currentOrganization) {

        PropertyDuplicateCandidateDTO response =
                new PropertyDuplicateCandidateDTO();

        response.setPropertyId(
                property.getId());

        response.setPropertyName(
                property.getPropertyName());

        response.setAddressLine1(
                property.getAddressLine1());

        response.setAddressLine2(
                property.getAddressLine2());

        response.setCity(
                property.getCity());

        response.setState(
                property.getState());

        response.setCountry(
                property.getCountry());

        response.setPostalCode(
                property.getPostalCode());

        if (property.getOrganization() != null) {

            response.setOrganizationName(
                    property
                            .getOrganization()
                            .getName());

            response.setSameOrganization(
                    currentOrganization != null
                    && currentOrganization.getId() != null
                    && property.getOrganization().getId() != null
                    && currentOrganization.getId()
                            .equals(
                                    property
                                            .getOrganization()
                                            .getId()));
        }

        return response;
    }
}