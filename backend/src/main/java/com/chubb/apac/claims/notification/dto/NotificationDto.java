package com.chubb.apac.claims.notification.dto;

import com.chubb.apac.claims.notification.entity.Notification;
import com.chubb.apac.claims.notification.entity.NotificationChannel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationDto {
    private UUID id;
    private String eventId;
    private String eventType;
    private UUID claimId;
    private String claimNumber;
    private String title;
    private String message;
    private NotificationChannel channel;
    private boolean read;
    private Instant createdAt;

    public static NotificationDto from(Notification n) {
        return NotificationDto.builder()
                .id(n.getId())
                .eventId(n.getEventId())
                .eventType(n.getEventType())
                .claimId(n.getClaimId())
                .claimNumber(n.getClaimNumber())
                .title(n.getTitle())
                .message(n.getMessage())
                .channel(n.getChannel())
                .read(n.isRead())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
