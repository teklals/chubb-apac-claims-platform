package com.chubb.apac.claims.notification.event;

import com.chubb.apac.claims.claim.entity.ClaimType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ClaimSubmitted(
        String eventId,
        UUID claimId,
        String claimNumber,
        UUID customerId,
        ClaimType claimType,
        String marketCode,
        String currency,
        BigDecimal estimatedAmount,
        Instant occurredAt
) implements ClaimDomainEvent {
}
