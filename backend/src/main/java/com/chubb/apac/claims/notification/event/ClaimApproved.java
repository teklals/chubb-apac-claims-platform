package com.chubb.apac.claims.notification.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ClaimApproved(
        String eventId,
        UUID claimId,
        String claimNumber,
        UUID customerId,
        UUID officerId,
        String marketCode,
        String currency,
        BigDecimal approvedAmount,
        String remarks,
        Instant occurredAt
) implements ClaimDomainEvent {
}
