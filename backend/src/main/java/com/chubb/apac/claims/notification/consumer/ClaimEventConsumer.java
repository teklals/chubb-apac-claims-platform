package com.chubb.apac.claims.notification.consumer;

import com.chubb.apac.claims.notification.event.ClaimDomainEvent;
import com.chubb.apac.claims.notification.service.NotificationProcessingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class ClaimEventConsumer {

    private final NotificationProcessingService notificationProcessingService;

    @KafkaListener(
            topics = "${app.kafka.topics.claim-events:chubb.claims.events}",
            groupId = "${spring.kafka.consumer.group-id:chubb-claims-notification-group}"
    )
    public void onClaimEvent(
            @Payload ClaimDomainEvent event,
            @Header(value = KafkaHeaders.RECEIVED_PARTITION, required = false) Integer partition,
            @Header(value = KafkaHeaders.OFFSET, required = false) Long offset) {
        log.info("Consumed Kafka event type={} eventId={} claim={} partition={} offset={}",
                event.eventTypeName(), event.eventId(), event.claimNumber(), partition, offset);
        notificationProcessingService.processEvent(event);
    }
}
