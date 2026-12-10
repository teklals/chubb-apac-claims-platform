package com.chubb.apac.claims.notification.service;

import com.chubb.apac.claims.notification.entity.Notification;
import com.chubb.apac.claims.notification.entity.NotificationChannel;
import com.chubb.apac.claims.notification.event.*;
import com.chubb.apac.claims.notification.repository.NotificationRepository;
import com.chubb.apac.claims.user.entity.User;
import com.chubb.apac.claims.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationProcessingService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    @Transactional
    public void processEvent(ClaimDomainEvent event) {
        if (notificationRepository.existsByEventId(event.eventId())) {
            log.info("Duplicate event skipped safely: eventId={} type={}", event.eventId(), event.eventTypeName());
            return;
        }

        NotificationContent content = buildNotificationContent(event);
        User recipient = userRepository.findById(content.recipientId()).orElse(null);
        if (recipient == null) {
            log.warn("Recipient user {} not found for eventId={}", content.recipientId(), event.eventId());
            return;
        }

        Notification notification = Notification.builder()
                .eventId(event.eventId())
                .eventType(event.eventTypeName())
                .recipient(recipient)
                .claimId(event.claimId())
                .claimNumber(event.claimNumber())
                .title(content.title())
                .message(content.message())
                .channel(NotificationChannel.IN_APP)
                .read(false)
                .build();

        try {
            notificationRepository.saveAndFlush(notification);
            log.info("Notification created for eventId={} recipient={} claim={}",
                    event.eventId(), recipient.getEmail(), event.claimNumber());
        } catch (DataIntegrityViolationException ex) {
            // Concurrent duplicate delivery caught at DB unique index level
            log.info("Concurrent duplicate event ignored safely: eventId={}", event.eventId());
        }
    }

    private NotificationContent buildNotificationContent(ClaimDomainEvent event) {
        return switch (event) {
            case ClaimSubmitted e -> new NotificationContent(
                    e.customerId(),
                    "Claim Submitted: " + e.claimNumber(),
                    String.format("Your %s claim %s (%s %s) has been submitted and queued for review.",
                            e.claimType(), e.claimNumber(), e.estimatedAmount().toPlainString(), e.currency())
            );
            case ClaimAssigned e -> new NotificationContent(
                    e.officerId(),
                    "Claim Assigned: " + e.claimNumber(),
                    String.format("Claim %s (%s market) has been assigned to you for assessment.",
                            e.claimNumber(), e.marketCode())
            );
            case AdditionalInformationRequested e -> new NotificationContent(
                    e.customerId(),
                    "Additional Info Required: " + e.claimNumber(),
                    String.format("Claims officer requested more information on %s: %s",
                            e.claimNumber(), e.requestMessage())
            );
            case ClaimApproved e -> new NotificationContent(
                    e.customerId(),
                    "Claim Approved: " + e.claimNumber(),
                    String.format("Your claim %s has been approved for %s %s. Remarks: %s",
                            e.claimNumber(), e.approvedAmount().toPlainString(), e.currency(), e.remarks())
            );
            case ClaimRejected e -> new NotificationContent(
                    e.customerId(),
                    "Claim Decision: " + e.claimNumber(),
                    String.format("Your claim %s was declined. Reason: %s",
                            e.claimNumber(), e.remarks())
            );
            case ClaimSettled e -> new NotificationContent(
                    e.customerId(),
                    "Claim Settled: " + e.claimNumber(),
                    String.format("Settlement of %s %s for claim %s has been processed (Ref: %s).",
                            e.settledAmount().toPlainString(), e.currency(), e.claimNumber(), e.paymentReference())
            );
        };
    }

    private record NotificationContent(UUID recipientId, String title, String message) {
    }
}
