package com.chubb.apac.claims.notification.service;

import com.chubb.apac.claims.auth.security.UserPrincipal;
import com.chubb.apac.claims.common.dto.PagedResponse;
import com.chubb.apac.claims.common.exception.ResourceNotFoundException;
import com.chubb.apac.claims.common.exception.UnauthorizedActionException;
import com.chubb.apac.claims.notification.dto.NotificationDto;
import com.chubb.apac.claims.notification.entity.Notification;
import com.chubb.apac.claims.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    @Transactional(readOnly = true)
    public PagedResponse<NotificationDto> getMyNotifications(UserPrincipal principal, int page, int size) {
        var result = notificationRepository
                .findByRecipientIdOrderByCreatedAtDesc(principal.getId(), PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)))
                .map(NotificationDto::from);
        return PagedResponse.from(result);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(UserPrincipal principal) {
        return notificationRepository.countByRecipientIdAndReadFalse(principal.getId());
    }

    @Transactional
    public NotificationDto markAsRead(UUID notificationId, UserPrincipal principal) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.getRecipient().getId().equals(principal.getId())) {
            throw new UnauthorizedActionException("Cannot modify another user's notification");
        }
        notification.setRead(true);
        return NotificationDto.from(notificationRepository.save(notification));
    }
}
