package com.solly.transaction.service.messaging.publisher;

import com.solly.transaction.service.model.event.TransactionEvent;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;

@Service
public class KafkaTransactionEventPublisher implements TransactionEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final TransactionEventKeyResolver keyResolver;
    private final TransactionEventTopicResolver topicResolver;

    public KafkaTransactionEventPublisher(
        KafkaTemplate<String, Object> kafkaTemplate,
        TransactionEventKeyResolver keyResolver,
        TransactionEventTopicResolver topicResolver
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.keyResolver = keyResolver;
        this.topicResolver = topicResolver;
    }

    @Override
    public <T> CompletableFuture<TransactionEvent<T>> publish(TransactionEvent<T> event) {
        ProducerRecord<String, Object> record = new ProducerRecord<>(
            topicResolver.resolveTopic(event.payload()),
            keyResolver.resolveKey(event.payload()),
            event.payload()
        );
        addHeader(record, TransactionEventHeaders.EVENT_ID, event.metadata().eventId());
        addHeader(record, TransactionEventHeaders.EVENT_TIME, event.metadata().eventTime());
        addHeader(record, TransactionEventHeaders.INGESTED_AT, event.metadata().ingestedAt());

        return kafkaTemplate.send(record).thenApply(sendResult -> event);
    }

    private void addHeader(ProducerRecord<String, Object> record, String key, Instant value) {
        addHeader(record, key, value.toString());
    }

    private void addHeader(ProducerRecord<String, Object> record, String key, String value) {
        record.headers().add(key, value.getBytes(StandardCharsets.UTF_8));
    }
}
