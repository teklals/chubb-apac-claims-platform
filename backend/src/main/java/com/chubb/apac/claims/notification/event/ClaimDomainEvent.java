package com.chubb.apac.claims.notification.event;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "eventType")
@JsonSubTypes({
        @JsonSubTypes.Type(value = ClaimSubmitted.class, name = "ClaimSubmitted"),
        @JsonSubTypes.Type(value = ClaimAssigned.class, name = "ClaimAssigned"),
        @JsonSubTypes.Type(value = AdditionalInformationRequested.class, name = "AdditionalInformationRequested"),
        @JsonSubTypes.Type(value = ClaimApproved.class, name = "ClaimApproved"),
        @JsonSubTypes.Type(value = ClaimRejected.class, name = "ClaimRejected"),
        @JsonSubTypes.Type(value = ClaimSettled.class, name = "ClaimSettled")
})
public sealed interface ClaimDomainEvent permits
        ClaimSubmitted,
        ClaimAssigned,
        AdditionalInformationRequested,
        ClaimApproved,
        ClaimRejected,
        ClaimSettled {

    String eventId();
    UUID claimId();
    String claimNumber();
    String marketCode();
    String currency();
    Instant occurredAt();

    default String eventTypeName() {
        return this.getClass().getSimpleName();
    }
}
