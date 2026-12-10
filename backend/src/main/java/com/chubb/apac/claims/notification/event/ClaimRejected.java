package com.chubb.apac.claims.notification.event;

import java.time.Instant;
import java.util.UUID;

public record ClaimRejected(
        String eventId,
        UUID claimId,
        String claimNumber,
        UUID customerId,
        UUID officerId,
        String marketCode,
        String currency,
        String remarks,
        Instant occurredAt
) implements ClaimDomainEvent {
}
