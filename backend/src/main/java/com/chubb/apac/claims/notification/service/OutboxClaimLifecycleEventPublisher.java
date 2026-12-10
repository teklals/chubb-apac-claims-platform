package com.chubb.apac.claims.notification.service;

import com.chubb.apac.claims.claim.entity.Claim;
import com.chubb.apac.claims.common.event.ClaimLifecycleEventPort;
import com.chubb.apac.claims.notification.event.*;
import com.chubb.apac.claims.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class OutboxClaimLifecycleEventPublisher implements ClaimLifecycleEventPort {

    private final OutboxPublisherService outboxPublisherService;

    @Override
    public void publishClaimSubmitted(Claim claim) {
        outboxPublisherService.enqueue(new ClaimSubmitted(
                UUID.randomUUID().toString(),
                claim.getId(),
                claim.getClaimNumber(),
                claim.getCustomer().getId(),
                claim.getClaimType(),
                claim.getMarketCode(),
                claim.getCurrency(),
                claim.getEstimatedAmount(),
                Instant.now()
        ));
    }

    @Override
    public void publishClaimAssigned(Claim claim, User officer) {
        outboxPublisherService.enqueue(new ClaimAssigned(
                UUID.randomUUID().toString(),
                claim.getId(),
                claim.getClaimNumber(),
                claim.getCustomer().getId(),
                officer.getId(),
                officer.getFullName(),
                claim.getMarketCode(),
                claim.getCurrency(),
                Instant.now()
        ));
    }

    @Override
    public void publishAdditionalInfoRequested(Claim claim, User officer, String message) {
        outboxPublisherService.enqueue(new AdditionalInformationRequested(
                UUID.randomUUID().toString(),
                claim.getId(),
                claim.getClaimNumber(),
                claim.getCustomer().getId(),
                officer.getId(),
                claim.getMarketCode(),
                claim.getCurrency(),
                message,
                Instant.now()
        ));
    }

    @Override
    public void publishClaimApproved(Claim claim, User officer, BigDecimal approvedAmount, String remarks) {
        outboxPublisherService.enqueue(new ClaimApproved(
                UUID.randomUUID().toString(),
                claim.getId(),
                claim.getClaimNumber(),
                claim.getCustomer().getId(),
                officer.getId(),
                claim.getMarketCode(),
                claim.getCurrency(),
                approvedAmount,
                remarks,
                Instant.now()
        ));
    }

    @Override
    public void publishClaimRejected(Claim claim, User officer, String remarks) {
        outboxPublisherService.enqueue(new ClaimRejected(
                UUID.randomUUID().toString(),
                claim.getId(),
                claim.getClaimNumber(),
                claim.getCustomer().getId(),
                officer.getId(),
                claim.getMarketCode(),
                claim.getCurrency(),
                remarks,
                Instant.now()
        ));
    }

    @Override
    public void publishClaimSettled(Claim claim, User settledBy, BigDecimal settledAmount, String paymentReference) {
        outboxPublisherService.enqueue(new ClaimSettled(
                UUID.randomUUID().toString(),
                claim.getId(),
                claim.getClaimNumber(),
                claim.getCustomer().getId(),
                settledBy.getId(),
                claim.getMarketCode(),
                claim.getCurrency(),
                settledAmount,
                paymentReference,
                Instant.now()
        ));
    }
}
