
package com.RentFlow.service.Impl;

import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.response.NotificationResponseDTO;
import com.RentFlow.entity.Notification;
import com.RentFlow.entity.User;
import com.RentFlow.enums.NotificationStatus;
import com.RentFlow.enums.NotificationType;
import com.RentFlow.exception.AccessDeniedException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.NotificationRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.NotificationService;

@Service
@Transactional
public class NotificationServiceImpl
        implements NotificationService {

    private static final Logger logger =
            LoggerFactory.getLogger(NotificationServiceImpl.class);

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final NotificationPersistenceService persistenceService;

    public NotificationServiceImpl(
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            NotificationPersistenceService persistenceService) {

        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.persistenceService = persistenceService;
    }

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {

            throw new AccessDeniedException(
                    "User is not authenticated");
        }

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponseDTO> getMyNotifications() {

        User currentUser = getCurrentUser();

        return notificationRepository
                .findByUserOrderByCreatedAtDesc(currentUser)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponseDTO> getMyUnreadNotifications() {

        User currentUser = getCurrentUser();

        return notificationRepository
                .findByUserAndStatusOrderByCreatedAtDesc(
                        currentUser,
                        NotificationStatus.UNREAD)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public long getUnreadCount() {

        User currentUser = getCurrentUser();

        return notificationRepository.countByUserAndStatus(
                currentUser,
                NotificationStatus.UNREAD);
    }

    @Override
    public void markAsRead(Long notificationId) {

        if (notificationId == null) {
            throw new IllegalArgumentException(
                    "Notification ID is required");
        }

        User currentUser = getCurrentUser();

        Notification notification = notificationRepository
                .findById(notificationId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Notification not found"));

        if (!notification.getUser().getId()
                .equals(currentUser.getId())) {

            throw new AccessDeniedException(
                    "You are not authorized to update this notification");
        }

        if (notification.getStatus() == NotificationStatus.READ) {
            return;
        }

        notification.setStatus(NotificationStatus.READ);

        notificationRepository.save(notification);
    }

    @Override
    public void markAllAsRead() {

        User currentUser = getCurrentUser();

        List<Notification> notifications =
                notificationRepository
                        .findByUserAndStatusOrderByCreatedAtDesc(
                                currentUser,
                                NotificationStatus.UNREAD);

        if (notifications.isEmpty()) {
            return;
        }

        for (Notification notification : notifications) {
            notification.setStatus(NotificationStatus.READ);
        }

        notificationRepository.saveAll(notifications);
    }

    /*
     * Backward-compatible path for notifications that do not
     * have a stable event identifier.
     *
     * These notifications are not deduplicated by event_key.
     */
    @Override
    public void createNotification(
            Long userId,
            NotificationType type,
            String title,
            String message) {

        validateNotification(userId, type, title, message);

        persistenceService.saveNotification(
                userId,
                type,
                title.trim(),
                message.trim(),
                null);
    }

    /*
     * Idempotent path for notifications associated with a
     * stable business event.
     */
    @Override
    public void createNotification(
            Long userId,
            NotificationType type,
            String title,
            String message,
            String eventKey) {

        validateNotification(userId, type, title, message);

        if (eventKey == null || eventKey.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Event key is required for idempotent notifications");
        }

        String normalizedEventKey = eventKey.trim();

        if (normalizedEventKey.length() > 150) {
            throw new IllegalArgumentException(
                    "Event key must not exceed 150 characters");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"));

        /*
         * Fast path only. The unique database constraint is
         * still required to protect concurrent requests.
         */
        if (notificationRepository.existsByUserAndEventKey(
                user, normalizedEventKey)) {
            return;
        }

        try {
            persistenceService.saveNotification(
                    userId,
                    type,
                    title.trim(),
                    message.trim(),
                    normalizedEventKey);

        } catch (DataIntegrityViolationException exception) {

            /*
             * The insert transaction has already rolled back
             * because persistenceService is a separate bean
             * using REQUIRES_NEW.
             *
             * Only suppress the error if the event really
             * already exists. Do not hide unrelated constraints.
             */
            boolean duplicateExists =
                    notificationRepository.existsByUserAndEventKey(
                            user, normalizedEventKey);

            if (duplicateExists) {
                logger.debug(
                        "Notification already exists for user {} and event {}",
                        userId,
                        normalizedEventKey);
                return;
            }

            throw exception;
        }
    }

    private void validateNotification(
            Long userId,
            NotificationType type,
            String title,
            String message) {

        if (userId == null) {
            throw new IllegalArgumentException(
                    "User ID is required");
        }

        if (type == null) {
            throw new IllegalArgumentException(
                    "Notification type is required");
        }

        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Notification title is required");
        }

        if (title.trim().length() > 150) {
            throw new IllegalArgumentException(
                    "Notification title must not exceed 150 characters");
        }

        if (message == null || message.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Notification message is required");
        }

        if (message.trim().length() > 1000) {
            throw new IllegalArgumentException(
                    "Notification message must not exceed 1000 characters");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean notificationExists(
            Long userId,
            NotificationType type,
            String message) {

        if (userId == null || type == null
                || message == null || message.trim().isEmpty()) {
            return false;
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"));

        return notificationRepository.existsByUserAndTypeAndMessage(
                user,
                type,
                message);
    }

    private NotificationResponseDTO convertToResponse(
            Notification notification) {

        NotificationResponseDTO response =
                new NotificationResponseDTO();

        response.setId(notification.getId());
        response.setType(notification.getType());
        response.setTitle(notification.getTitle());
        response.setMessage(notification.getMessage());
        response.setStatus(notification.getStatus());
        response.setCreatedAt(notification.getCreatedAt());

        return response;
    }
}
