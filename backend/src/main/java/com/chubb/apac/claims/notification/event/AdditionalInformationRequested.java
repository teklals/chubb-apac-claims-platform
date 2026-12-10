package com.chubb.apac.claims.notification.event;

import java.time.Instant;
import java.util.UUID;

public record AdditionalInformationRequested(
        String eventId,
        UUID claimId,
        String claimNumber,
        UUID customerId,
        UUID officerId,
        String marketCode,
        String currency,
        String requestMessage,
        Instant occurredAt
) implements ClaimDomainEvent {
}
