
package com.RentFlow.service.Impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.response.PropertyAccessRequestResponseDTO;
import com.RentFlow.entity.Organization;
import com.RentFlow.entity.Property;
import com.RentFlow.entity.PropertyAccess;
import com.RentFlow.entity.PropertyAccessRequest;
import com.RentFlow.entity.User;
import com.RentFlow.enums.OrganizationStatus;
import com.RentFlow.enums.PropertyAccessRequestStatus;
import com.RentFlow.enums.PropertyAccessStatus;
import com.RentFlow.enums.PropertyAccessType;
import com.RentFlow.enums.RoleType;
import com.RentFlow.exception.AccessDeniedException;
import com.RentFlow.exception.BadRequestException;
import com.RentFlow.exception.DuplicateResourceException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.PropertyAccessRepository;
import com.RentFlow.repository.PropertyAccessRequestRepository;
import com.RentFlow.repository.PropertyRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.PropertyAccessRequestService;

@Service
@Transactional
public class PropertyAccessRequestServiceImpl
        implements PropertyAccessRequestService {

    private final PropertyAccessRequestRepository requestRepository;
    private final PropertyRepository propertyRepository;
    private final PropertyAccessRepository propertyAccessRepository;
    private final UserRepository userRepository;

    public PropertyAccessRequestServiceImpl(
            PropertyAccessRequestRepository requestRepository,
            PropertyRepository propertyRepository,
            PropertyAccessRepository propertyAccessRepository,
            UserRepository userRepository) {

        this.requestRepository = requestRepository;
        this.propertyRepository = propertyRepository;
        this.propertyAccessRepository = propertyAccessRepository;
        this.userRepository = userRepository;
    }

    // =========================================================
    // REQUEST ACCESS - ORGANIZATION OWNER
    // =========================================================

    @Override
    public PropertyAccessRequestResponseDTO requestAccess(
            Long propertyId,
            String message) {

        User currentUser = getCurrentUser();
        requireOwner(currentUser);

        Organization organization =
                getActiveOrganization(currentUser);

        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Property not found"));

        if (property.getOrganization() == null
                || property.getOrganization().getId() == null) {

            throw new BadRequestException(
                    "Property has no registered organization");
        }

        if (organization.getId().equals(
                property.getOrganization().getId())) {

            throw new BadRequestException(
                    "You cannot request access to your own organization's property");
        }

        boolean alreadyHasAccess =
                propertyAccessRepository
                        .existsByPropertyAndOrganizationAndStatus(
                                property,
                                organization,
                                PropertyAccessStatus.ACTIVE);

        if (alreadyHasAccess) {
            throw new DuplicateResourceException(
                    "Your organization already has access to this property");
        }

        boolean pendingRequestExists =
                requestRepository
                        .findByPropertyAndRequestingOrganizationAndStatus(
                                property,
                                organization,
                                PropertyAccessRequestStatus.PENDING)
                        .isPresent();

        if (pendingRequestExists) {
            throw new DuplicateResourceException(
                    "Your organization already has a pending access request");
        }

        PropertyAccessRequest request =
                new PropertyAccessRequest();

        request.setProperty(property);
        request.setRequestingOrganization(organization);
        request.setRequestingUser(currentUser);
        request.setRequestMessage(normalizeMessage(message));
        request.setStatus(PropertyAccessRequestStatus.PENDING);
        request.setRequestedAt(LocalDateTime.now());

        try {
            PropertyAccessRequest saved =
                    requestRepository.saveAndFlush(request);

            return toResponse(saved);

        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateResourceException(
                    "An access request already exists for this property");
        }
    }

    // =========================================================
    // APPROVE REQUEST - SUPER ADMIN ONLY
    // =========================================================

    @Override
    public PropertyAccessRequestResponseDTO approveRequest(
            Long requestId,
            String reviewNote) {

        User reviewer = getCurrentUser();
        requireSuperAdmin(reviewer);

        PropertyAccessRequest request =
                requestRepository.findByIdForUpdate(requestId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Property access request not found"));

        if (request.getStatus()
                != PropertyAccessRequestStatus.PENDING) {

            throw new BadRequestException(
                    "Only pending requests can be approved");
        }

        Property property = request.getProperty();

        if (property == null || property.getId() == null) {
            throw new BadRequestException(
                    "The requested property is not configured");
        }

        Organization requestingOrganization =
                request.getRequestingOrganization();

        if (requestingOrganization == null
                || requestingOrganization.getId() == null) {

            throw new BadRequestException(
                    "Requesting organization is not configured");
        }

        if (requestingOrganization.getStatus()
                != OrganizationStatus.ACTIVE) {

            throw new BadRequestException(
                    "The requesting organization is not active");
        }

        // The request must have been made by a user in that organization.
        User requester = request.getRequestingUser();

        if (requester == null
                || requester.getOrganization() == null
                || !requestingOrganization.getId().equals(
                        requester.getOrganization().getId())) {

            throw new BadRequestException(
                    "Requesting user does not belong to the requesting organization");
        }

        if (!Boolean.TRUE.equals(requester.getEnabled())) {
            throw new BadRequestException(
                    "The requesting user account is disabled");
        }

        /*
         * Grant property-level access to the requesting user.
         *
         * This does not transfer unit ownership and does not itself
         * authorize management of every unit. UnitOwnership and
         * existing unit-level authorization remain responsible for
         * which units the requesting organization may manage.
         */
        PropertyAccess access =
                propertyAccessRepository
                        .findByPropertyAndUserForUpdate(
                                property,
                                requester)
                        .orElse(null);

        if (access == null) {
            access = new PropertyAccess();
            access.setProperty(property);
            access.setUser(requester);
        }

        access.setOrganization(requestingOrganization);
        access.setAccessType(PropertyAccessType.MANAGER);
        access.setStatus(PropertyAccessStatus.ACTIVE);
        access.setGrantedAt(LocalDateTime.now());
        access.setRevokedAt(null);

        propertyAccessRepository.saveAndFlush(access);

        request.setStatus(PropertyAccessRequestStatus.APPROVED);
        request.setReviewedAt(LocalDateTime.now());
        request.setReviewedBy(reviewer);
        request.setReviewNote(normalizeNote(reviewNote));

        PropertyAccessRequest saved =
                requestRepository.saveAndFlush(request);

        return toResponse(saved);
    }

    // =========================================================
    // REJECT REQUEST - SUPER ADMIN ONLY
    // =========================================================

    @Override
    public PropertyAccessRequestResponseDTO rejectRequest(
            Long requestId,
            String reviewNote) {

        User reviewer = getCurrentUser();
        requireSuperAdmin(reviewer);

        PropertyAccessRequest request =
                requestRepository.findByIdForUpdate(requestId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Property access request not found"));

        if (request.getStatus()
                != PropertyAccessRequestStatus.PENDING) {

            throw new BadRequestException(
                    "Only pending requests can be rejected");
        }

        request.setStatus(PropertyAccessRequestStatus.REJECTED);
        request.setReviewedAt(LocalDateTime.now());
        request.setReviewedBy(reviewer);
        request.setReviewNote(normalizeNote(reviewNote));

        return toResponse(requestRepository.saveAndFlush(request));
    }

    // =========================================================
    // CANCEL REQUEST - REQUESTING ORGANIZATION OWNER
    // =========================================================

    @Override
    public void cancelRequest(Long requestId) {

        User currentUser = getCurrentUser();
        requireOwner(currentUser);

        Organization organization =
                getActiveOrganization(currentUser);

        PropertyAccessRequest request =
                requestRepository
                        .findByIdAndRequestingOrganization(
                                requestId,
                                organization)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Property access request not found"));

        if (request.getStatus()
                != PropertyAccessRequestStatus.PENDING) {

            throw new BadRequestException(
                    "Only pending requests can be cancelled");
        }

        request.setStatus(PropertyAccessRequestStatus.CANCELLED);
        request.setReviewedAt(LocalDateTime.now());
        request.setReviewedBy(currentUser);
        request.setReviewNote(
                "Cancelled by requesting organization");

        requestRepository.saveAndFlush(request);
    }

    // =========================================================
    // OUTGOING REQUESTS - REQUESTING ORGANIZATION OWNER
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<PropertyAccessRequestResponseDTO> getMyRequests() {

        User currentUser = getCurrentUser();
        requireOwner(currentUser);

        Organization organization =
                getActiveOrganization(currentUser);

        return requestRepository
                .findByRequestingOrganization_IdOrderByRequestedAtDesc(
                        organization.getId())
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // =========================================================
    // INCOMING REQUESTS - SUPER ADMIN REVIEW QUEUE
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<PropertyAccessRequestResponseDTO> getIncomingRequests() {

        User currentUser = getCurrentUser();
        requireSuperAdmin(currentUser);

        return requestRepository
                .findByStatusOrderByRequestedAtDesc(
                        PropertyAccessRequestStatus.PENDING)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // =========================================================
    // PENDING REQUESTS FOR ONE PROPERTY - SUPER ADMIN ONLY
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<PropertyAccessRequestResponseDTO> getPendingRequests(
            Long propertyId) {

        User currentUser = getCurrentUser();
        requireSuperAdmin(currentUser);

        if (propertyId == null) {
            throw new BadRequestException(
                    "Property ID is required");
        }

        if (!propertyRepository.existsById(propertyId)) {
            throw new ResourceNotFoundException(
                    "Property not found");
        }

        return requestRepository
                .findByProperty_IdAndStatusOrderByRequestedAtDesc(
                        propertyId,
                        PropertyAccessRequestStatus.PENDING)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // =========================================================
    // AUTHENTICATION
    // =========================================================

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || "anonymousUser".equals(authentication.getName())) {

            throw new AccessDeniedException(
                    "User is not authenticated");
        }

        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Authenticated user not found"));
    }

    // =========================================================
    // AUTHORIZATION
    // =========================================================

    private void requireOwner(User user) {

        if (user.getRole() == null
                || user.getRole().getName() != RoleType.OWNER) {

            throw new AccessDeniedException(
                    "Only organization owners can perform this action");
        }

        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new AccessDeniedException(
                    "User account is disabled");
        }
    }

    private void requireSuperAdmin(User user) {

        if (user == null
                || user.getRole() == null
                || user.getRole().getName() != RoleType.SUPER_ADMIN) {

            throw new AccessDeniedException(
                    "Only a Super Admin can review property access requests");
        }

        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new AccessDeniedException(
                    "Super Admin account is disabled");
        }
    }

    private Organization getActiveOrganization(User user) {

        Organization organization = user.getOrganization();

        if (organization == null) {
            throw new AccessDeniedException(
                    "User is not associated with an organization");
        }

        if (organization.getStatus() != OrganizationStatus.ACTIVE) {
            throw new AccessDeniedException(
                    "Organization is not active");
        }

        return organization;
    }

    // =========================================================
    // DTO MAPPING
    // =========================================================

    private PropertyAccessRequestResponseDTO toResponse(
            PropertyAccessRequest request) {

        PropertyAccessRequestResponseDTO response =
                new PropertyAccessRequestResponseDTO();

        response.setId(request.getId());

        Property property = request.getProperty();

        if (property != null) {
            response.setPropertyId(property.getId());
            response.setPropertyName(property.getPropertyName());
        }

        Organization organization =
                request.getRequestingOrganization();

        if (organization != null) {
            response.setRequestingOrganizationId(
                    organization.getId());
            response.setRequestingOrganizationName(
                    organization.getName());
        }

        User requestingUser = request.getRequestingUser();

        if (requestingUser != null) {
            response.setRequestingUserId(
                    requestingUser.getId());
            response.setRequestingUserName(
                    buildFullName(requestingUser));
        }

        response.setStatus(request.getStatus());
        response.setRequestMessage(request.getRequestMessage());
        response.setRequestedAt(request.getRequestedAt());

        User reviewedBy = request.getReviewedBy();

        if (reviewedBy != null) {
            response.setReviewedByUserId(reviewedBy.getId());
        }

        response.setReviewedAt(request.getReviewedAt());
        response.setReviewNote(request.getReviewNote());

        return response;
    }

    private String buildFullName(User user) {

        String firstName = user.getFirstName() == null
                ? ""
                : user.getFirstName().trim();

        String lastName = user.getLastName() == null
                ? ""
                : user.getLastName().trim();

        String fullName = (firstName + " " + lastName).trim();

        return fullName.isEmpty()
                ? user.getEmail()
                : fullName;
    }

    // =========================================================
    // INPUT VALIDATION
    // =========================================================

    private String normalizeMessage(String message) {

        if (message == null || message.trim().isEmpty()) {
            return null;
        }

        String normalized = message.trim();

        if (normalized.length() > 1000) {
            throw new BadRequestException(
                    "Request message cannot exceed 1000 characters");
        }

        return normalized;
    }

    private String normalizeNote(String note) {

        if (note == null || note.trim().isEmpty()) {
            return null;
        }

        String normalized = note.trim();

        if (normalized.length() > 1000) {
            throw new BadRequestException(
                    "Review note cannot exceed 1000 characters");
        }

        return normalized;
    }
}
