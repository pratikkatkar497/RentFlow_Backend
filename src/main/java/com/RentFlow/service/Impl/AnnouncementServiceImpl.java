package com.RentFlow.service.Impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.request.CreateAnnouncementRequestDTO;
import com.RentFlow.dto.response.AnnouncementResponseDTO;
import com.RentFlow.entity.Announcement;
import com.RentFlow.entity.Notification;
import com.RentFlow.entity.Organization;
import com.RentFlow.entity.User;
import com.RentFlow.enums.AnnouncementAudience;
import com.RentFlow.enums.NotificationStatus;
import com.RentFlow.enums.NotificationType;
import com.RentFlow.enums.RoleType;
import com.RentFlow.exception.AccessDeniedException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.AnnouncementRepository;
import com.RentFlow.repository.NotificationRepository;
import com.RentFlow.repository.OrganizationRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.AnnouncementService;

@Service
@Transactional
public class AnnouncementServiceImpl
        implements AnnouncementService {

    private final AnnouncementRepository announcementRepository;
    private final NotificationRepository notificationRepository;
    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;

    public AnnouncementServiceImpl(
            AnnouncementRepository announcementRepository,
            NotificationRepository notificationRepository,
            OrganizationRepository organizationRepository,
            UserRepository userRepository) {

        this.announcementRepository = announcementRepository;
        this.notificationRepository = notificationRepository;
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
    }

    @Override
    public AnnouncementResponseDTO sendAnnouncement(
            CreateAnnouncementRequestDTO request) {

        validateRequest(request);

        User sender = getCurrentSuperAdmin();

        Organization organization = null;

        if (request.getAudience() == AnnouncementAudience.ORGANIZATION) {
            organization = organizationRepository
                    .findById(request.getOrganizationId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Organization not found"));
        } else if (request.getOrganizationId() != null) {
            throw new IllegalArgumentException(
                    "Organization ID is only allowed for ORGANIZATION audience");
        }

        List<User> recipients = resolveRecipients(
                request.getAudience(),
                organization);

        if (recipients.isEmpty()) {
            throw new IllegalArgumentException(
                    "No enabled users match the selected audience");
        }

        Announcement announcement = new Announcement();
        announcement.setTitle(request.getTitle().trim());
        announcement.setMessage(request.getMessage().trim());
        announcement.setAudience(request.getAudience());
        announcement.setOrganization(organization);
        announcement.setCreatedBy(sender);
        announcement.setRecipientCount(recipients.size());
        announcement.setSentAt(LocalDateTime.now());

        /*
         * Save first to obtain the announcement ID.
         * The announcement and its notification records are
         * written in the same transaction.
         */
        announcement = announcementRepository.saveAndFlush(announcement);

        LocalDateTime createdAt = LocalDateTime.now();

        for (User recipient : recipients) {
            Notification notification = new Notification();
            notification.setUser(recipient);
            notification.setType(NotificationType.SYSTEM_ANNOUNCEMENT);
            notification.setTitle(announcement.getTitle());
            notification.setMessage(announcement.getMessage());
            notification.setStatus(NotificationStatus.UNREAD);
            notification.setCreatedAt(createdAt);
            notification.setEventKey(
                    "announcement-" + announcement.getId()
                            + "-" + recipient.getId());

            notificationRepository.save(notification);
        }

        notificationRepository.flush();

        return toResponse(announcement);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AnnouncementResponseDTO> getAnnouncementHistory() {

        getCurrentSuperAdmin();

        return announcementRepository
                .findAllByOrderBySentAtDesc()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private List<User> resolveRecipients(
            AnnouncementAudience audience,
            Organization organization) {

        List<User> enabledUsers =
                userRepository.findAllEnabledUsersForAnnouncement();

        return enabledUsers.stream()
                .filter(user -> matchesAudience(
                        user,
                        audience,
                        organization))
                .collect(Collectors.toList());
    }

    private boolean matchesAudience(
            User user,
            AnnouncementAudience audience,
            Organization organization) {

        if (user.getRole() == null
                || user.getRole().getName() == null) {
            return false;
        }

        RoleType role = user.getRole().getName();

        switch (audience) {
            case ALL:
                return true;

            case OWNER:
                return role == RoleType.OWNER;

            case MANAGER:
                return role == RoleType.MANAGER;

            case TENANT:
                return role == RoleType.TENANT;

            case ORGANIZATION:
                return user.getOrganization() != null
                        && organization != null
                        && Objects.equals(
                                user.getOrganization().getId(),
                                organization.getId());

            default:
                return false;
        }
    }

    private void validateRequest(
            CreateAnnouncementRequestDTO request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Announcement request is required");
        }

        if (request.getTitle() == null
                || request.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Announcement title is required");
        }

        if (request.getTitle().trim().length() > 150) {
            throw new IllegalArgumentException(
                    "Title cannot exceed 150 characters");
        }

        if (request.getMessage() == null
                || request.getMessage().trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Announcement message is required");
        }

        if (request.getMessage().trim().length() > 1000) {
            throw new IllegalArgumentException(
                    "Message cannot exceed 1000 characters");
        }

        if (request.getAudience() == null) {
            throw new IllegalArgumentException(
                    "Please select an audience");
        }

        if (request.getAudience() == AnnouncementAudience.ORGANIZATION
                && request.getOrganizationId() == null) {
            throw new IllegalArgumentException(
                    "Organization ID is required for ORGANIZATION audience");
        }
    }

    private User getCurrentSuperAdmin() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new AccessDeniedException(
                    "Authentication is required");
        }

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (user.getRole() == null
                || user.getRole().getName() != RoleType.SUPER_ADMIN) {
            throw new AccessDeniedException(
                    "Only Super Admin can manage announcements");
        }

        return user;
    }

    private AnnouncementResponseDTO toResponse(
            Announcement announcement) {

        AnnouncementResponseDTO response =
                new AnnouncementResponseDTO();

        response.setId(announcement.getId());
        response.setTitle(announcement.getTitle());
        response.setMessage(announcement.getMessage());
        response.setAudience(announcement.getAudience());
        response.setRecipientCount(announcement.getRecipientCount());
        response.setSentAt(announcement.getSentAt());

        if (announcement.getOrganization() != null) {
            response.setOrganizationId(
                    announcement.getOrganization().getId());
            response.setOrganizationName(
                    announcement.getOrganization().getName());
        }

        if (announcement.getCreatedBy() != null) {
            response.setCreatedBy(
                    announcement.getCreatedBy().getFirstName()
                            + " "
                            + announcement.getCreatedBy().getLastName());
        }

        return response;
    }
}