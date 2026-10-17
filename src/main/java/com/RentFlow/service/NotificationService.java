
package com.RentFlow.service;

import java.util.List;

import com.RentFlow.dto.response.NotificationResponseDTO;
import com.RentFlow.enums.NotificationType;

public interface NotificationService {

    List<NotificationResponseDTO> getMyNotifications();

    List<NotificationResponseDTO> getMyUnreadNotifications();

    long getUnreadCount();

    void markAsRead(Long notificationId);

    void markAllAsRead();

    /*
     * Backward-compatible method for general notifications.
     */
    void createNotification(
            Long userId,
            NotificationType type,
            String title,
            String message);

    /*
     * Idempotent method for notifications tied to a stable event.
     */
    void createNotification(
            Long userId,
            NotificationType type,
            String title,
            String message,
            String eventKey);

    boolean notificationExists(
            Long userId,
            NotificationType type,
            String message);
}
