package com.chubb.apac.claims.notification.controller;

import com.chubb.apac.claims.auth.security.UserPrincipal;
import com.chubb.apac.claims.common.dto.ApiResponse;
import com.chubb.apac.claims.common.dto.PagedResponse;
import com.chubb.apac.claims.notification.dto.NotificationDto;
import com.chubb.apac.claims.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Asynchronous claim notifications populated via Kafka consumer")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "List paginated notifications for the authenticated user")
    public ResponseEntity<ApiResponse<PagedResponse<NotificationDto>>> listNotifications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(notificationService.getMyNotifications(principal, page, size)));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Get unread notification count for the authenticated user")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getUnreadCount(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(Map.of("unreadCount", notificationService.getUnreadCount(principal))));
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public ResponseEntity<ApiResponse<NotificationDto>> markAsRead(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(notificationService.markAsRead(id, principal)));
    }
}
