
package com.RentFlow.service.Impl;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.entity.Notification;
import com.RentFlow.entity.User;
import com.RentFlow.enums.NotificationStatus;
import com.RentFlow.enums.NotificationType;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.NotificationRepository;
import com.RentFlow.repository.UserRepository;

@Service
public class NotificationPersistenceService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationPersistenceService(
            NotificationRepository notificationRepository,
            UserRepository userRepository) {

        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveNotification(
            Long userId,
            NotificationType type,
            String title,
            String message,
            String eventKey) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"));

        Notification notification = new Notification();

        notification.setUser(user);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setStatus(NotificationStatus.UNREAD);
        notification.setCreatedAt(LocalDateTime.now());
        notification.setEventKey(eventKey);

        /*
         * Flush here so database constraint errors happen
         * inside this independently managed transaction.
         */
        notificationRepository.saveAndFlush(notification);
    }
}
