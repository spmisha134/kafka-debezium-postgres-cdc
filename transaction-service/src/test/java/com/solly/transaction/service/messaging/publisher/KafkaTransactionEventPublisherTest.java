package com.solly.transaction.service.messaging.publisher;

import com.solly.transaction.service.TransactionServiceApplication;
import com.solly.transaction.service.model.event.TransactionEvent;
import com.solly.transaction.service.model.event.TransactionEventType;
import com.solly.transaction.service.model.event.TransactionStatus;
import com.solly.transaction.service.model.event.UserTransactionEvent;
import org.apache.kafka.clients.producer.MockProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.Serializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.KafkaProducerException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.ExecutionException;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaTransactionEventPublisherTest {

    private final MockProducer<String, Object> producer = new MockProducer<String, Object>(
        true,
        null,
        new StringSerializer(),
        new NoOpObjectSerializer()
    );
    private final KafkaTemplate<String, Object> kafkaTemplate = new KafkaTemplate<>(() -> producer);
    private final KafkaTransactionEventPublisher publisher = new KafkaTransactionEventPublisher(
        kafkaTemplate,
        new TransactionEventKeyResolver(),
        new TransactionEventTopicResolver()
    );

    @Test
    void sendsEventToResolvedTopicAndKey() {
        TransactionEvent<UserTransactionEvent> event = TransactionEvent.of(
            userTransactionEvent(),
            Instant.parse("2026-05-25T10:15:30Z")
        );

        TransactionEvent<UserTransactionEvent> publishedEvent = publisher.publish(event).join();

        assertThat(publishedEvent).isSameAs(event);
        assertThat(producer.history()).hasSize(1);

        ProducerRecord<String, Object> record = producer.history().getFirst();
        assertThat(record.topic()).isEqualTo(TransactionServiceApplication.AUDIT_EVENTS_TOPIC);
        assertThat(record.key()).isEqualTo("txn_10001");
        assertThat(record.value()).isSameAs(event.payload());
        assertThat(headerValue(record, TransactionEventHeaders.EVENT_ID)).isEqualTo(event.metadata().eventId());
        assertThat(headerValue(record, TransactionEventHeaders.EVENT_TIME)).isEqualTo("2026-05-25T10:15:30Z");
        assertThat(headerValue(record, TransactionEventHeaders.INGESTED_AT)).isEqualTo(event.metadata().ingestedAt().toString());
    }

    @Test
    void completesExceptionallyWhenKafkaRejectsTheSend() {
        MockProducer<String, Object> failingProducer = new MockProducer<>(
            false,
            null,
            new StringSerializer(),
            new NoOpObjectSerializer()
        );
        KafkaTransactionEventPublisher failingPublisher = new KafkaTransactionEventPublisher(
            new KafkaTemplate<>(() -> failingProducer),
            new TransactionEventKeyResolver(),
            new TransactionEventTopicResolver()
        );
        TransactionEvent<UserTransactionEvent> event = TransactionEvent.of(
            userTransactionEvent(),
            Instant.parse("2026-05-25T10:15:30Z")
        );
        var publication = failingPublisher.publish(event);
        failingProducer.errorNext(new IllegalStateException("broker unavailable"));

        assertThat(publication)
            .failsWithin(java.time.Duration.ofSeconds(1))
            .withThrowableOfType(ExecutionException.class)
            .withCauseInstanceOf(KafkaProducerException.class);
    }

    private String headerValue(ProducerRecord<String, Object> record, String headerName) {
        return new String(record.headers().lastHeader(headerName).value(), StandardCharsets.UTF_8);
    }

    private UserTransactionEvent userTransactionEvent() {
        return new UserTransactionEvent(
            "txn_10001",
            "user_42",
            "acct_987",
            "merchant_123",
            TransactionEventType.TRANSACTION_CREATED,
            TransactionStatus.PENDING,
            1299,
            "USD",
            "US",
            12,
            Instant.parse("2026-05-25T10:15:30Z")
        );
    }

    private static class NoOpObjectSerializer implements Serializer<Object> {

        @Override
        public byte[] serialize(String topic, Object data) {
            return new byte[0];
        }
    }
}
