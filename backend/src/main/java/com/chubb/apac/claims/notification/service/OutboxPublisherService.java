package com.chubb.apac.claims.notification.service;

import com.chubb.apac.claims.notification.entity.OutboxEvent;
import com.chubb.apac.claims.notification.entity.OutboxStatus;
import com.chubb.apac.claims.notification.event.ClaimDomainEvent;
import com.chubb.apac.claims.notification.repository.OutboxEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class OutboxPublisherService {

    private static final int MAX_RETRIES = 5;

    private final OutboxEventRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<KafkaTemplate<String, Object>> kafkaTemplateProvider;
    private final NotificationProcessingService notificationProcessingService;
    private final TransactionTemplate requiresNewTxTemplate;

    @Value("${app.kafka.topics.claim-events:chubb.claims.events}")
    private String claimEventsTopic;

    @Value("${app.kafka.enabled:true}")
    private boolean kafkaEnabled;

    public OutboxPublisherService(
            OutboxEventRepository outboxRepository,
            ObjectMapper objectMapper,
            ObjectProvider<KafkaTemplate<String, Object>> kafkaTemplateProvider,
            NotificationProcessingService notificationProcessingService,
            PlatformTransactionManager transactionManager) {
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
        this.kafkaTemplateProvider = kafkaTemplateProvider;
        this.notificationProcessingService = notificationProcessingService;
        this.requiresNewTxTemplate = new TransactionTemplate(transactionManager);
        this.requiresNewTxTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(ClaimDomainEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            OutboxEvent outbox = OutboxEvent.builder()
                    .eventId(event.eventId())
                    .aggregateType("CLAIM")
                    .aggregateId(event.claimId().toString())
                    .eventType(event.eventTypeName())
                    .topic(claimEventsTopic)
                    .payload(payload)
                    .status(OutboxStatus.PENDING)
                    .build();

            OutboxEvent saved = outboxRepository.save(outbox);
            UUID outboxId = saved.getId();

            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        dispatchById(outboxId);
                    }
                });
            }
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize domain event " + event.eventTypeName(), ex);
        }
    }

    @Scheduled(fixedDelayString = "${app.outbox.relay-interval-ms:5000}")
    public void relayPendingEvents() {
        List<UUID> pendingIds = outboxRepository.findByStatusOrderByCreatedAtAsc(
                        OutboxStatus.PENDING, PageRequest.of(0, 50))
                .stream()
                .map(OutboxEvent::getId)
                .toList();
        for (UUID outboxId : pendingIds) {
            dispatchById(outboxId);
        }
    }

    public void dispatchById(UUID outboxId) {
        requiresNewTxTemplate.executeWithoutResult(status ->
                outboxRepository.findById(outboxId).ifPresent(event -> {
                    if (event.getStatus() == OutboxStatus.PENDING) {
                        dispatchOutboxEvent(event);
                    }
                })
        );
    }

    private void dispatchOutboxEvent(OutboxEvent outbox) {
        try {
            ClaimDomainEvent domainEvent = objectMapper.readValue(outbox.getPayload(), ClaimDomainEvent.class);

            if (kafkaEnabled) {
                KafkaTemplate<String, Object> kafkaTemplate = kafkaTemplateProvider.getIfAvailable();
                if (kafkaTemplate == null) {
                    throw new IllegalStateException("KafkaTemplate bean is not available while app.kafka.enabled=true");
                }
                kafkaTemplate.send(outbox.getTopic(), outbox.getAggregateId(), domainEvent)
                        .get(5, TimeUnit.SECONDS);
                log.debug("Published outbox eventId={} type={} to Kafka topic={}",
                        outbox.getEventId(), outbox.getEventType(), outbox.getTopic());
            } else {
                notificationProcessingService.processEvent(domainEvent);
                log.debug("Processed outbox eventId={} type={} in local dev mode (Kafka disabled)",
                        outbox.getEventId(), outbox.getEventType());
            }

            outbox.setStatus(OutboxStatus.PUBLISHED);
            outbox.setPublishedAt(Instant.now());
            outboxRepository.save(outbox);
        } catch (Exception ex) {
            int retries = outbox.getRetryCount() + 1;
            outbox.setRetryCount(retries);
            if (retries >= MAX_RETRIES) {
                outbox.setStatus(OutboxStatus.FAILED);
                log.error("Outbox eventId={} exceeded max retries and marked FAILED", outbox.getEventId(), ex);
            } else {
                log.warn("Outbox eventId={} dispatch failed (attempt {}/{}): {}",
                        outbox.getEventId(), retries, MAX_RETRIES, ex.getMessage());
            }
            outboxRepository.save(outbox);
        }
    }
}
