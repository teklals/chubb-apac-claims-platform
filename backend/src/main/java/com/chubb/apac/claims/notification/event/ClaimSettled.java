package com.chubb.apac.claims.notification.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ClaimSettled(
        String eventId,
        UUID claimId,
        String claimNumber,
        UUID customerId,
        UUID settledByOfficerId,
        String marketCode,
        String currency,
        BigDecimal settledAmount,
        String paymentReference,
        Instant occurredAt
) implements ClaimDomainEvent {
}
