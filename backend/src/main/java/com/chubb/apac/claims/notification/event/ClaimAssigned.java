package com.chubb.apac.claims.notification.event;

import java.time.Instant;
import java.util.UUID;

public record ClaimAssigned(
        String eventId,
        UUID claimId,
        String claimNumber,
        UUID customerId,
        UUID officerId,
        String officerName,
        String marketCode,
        String currency,
        Instant occurredAt
) implements ClaimDomainEvent {
}
