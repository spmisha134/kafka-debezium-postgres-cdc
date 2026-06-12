package com.solly.transaction.audit.consumer;

import com.solly.transaction.audit.model.TransactionEventMetadata;
import com.solly.transaction.audit.model.TransactionEventType;
import com.solly.transaction.audit.model.TransactionStatus;
import com.solly.transaction.audit.model.UserTransactionEvent;
import com.solly.transaction.audit.service.TransactionAuditService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionAuditConsumerTest {

    private final RecordingTransactionAuditService auditService = new RecordingTransactionAuditService();
    private final TransactionAuditConsumer consumer = new TransactionAuditConsumer(auditService);

    @Test
    void readsMetadataFromHeadersAndAuditsPayload() {
        TransactionEventMetadata metadata = new TransactionEventMetadata(
            "event_10001",
            Instant.parse("2026-05-25T10:15:30Z"),
            Instant.parse("2026-05-25T10:15:31Z")
        );
        UserTransactionEvent event = userTransactionEvent();
        ConsumerRecord<String, UserTransactionEvent> record = new ConsumerRecord<>(
            "transaction.audit.events.v1",
            0,
            0,
            "txn_10001",
            event
        );
        addHeader(record, TransactionEventHeaders.EVENT_ID, metadata.eventId());
        addHeader(record, TransactionEventHeaders.EVENT_TIME, metadata.eventTime().toString());
        addHeader(record, TransactionEventHeaders.INGESTED_AT, metadata.ingestedAt().toString());

        consumer.consume(record);

        assertThat(auditService.metadata).isEqualTo(metadata);
        assertThat(auditService.transactionEvent)
            .extracting(
                UserTransactionEvent::transactionId,
                UserTransactionEvent::userId,
                UserTransactionEvent::eventType,
                UserTransactionEvent::transactionStatus,
                UserTransactionEvent::amountMinor,
                UserTransactionEvent::eventTime
            )
            .containsExactly(
                "txn_10001",
                "user_42",
                TransactionEventType.TRANSACTION_CREATED,
                TransactionStatus.PENDING,
                1299L,
                Instant.parse("2026-05-25T10:15:30Z")
            );
    }

    private void addHeader(ConsumerRecord<String, UserTransactionEvent> record, String key, String value) {
        record.headers().add(key, value.getBytes(StandardCharsets.UTF_8));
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

    private static class RecordingTransactionAuditService implements TransactionAuditService {

        private TransactionEventMetadata metadata;
        private UserTransactionEvent transactionEvent;

        @Override
        public com.solly.transaction.audit.model.TransactionAuditRecord audit(
            TransactionEventMetadata metadata,
            UserTransactionEvent transactionEvent
        ) {
            this.metadata = metadata;
            this.transactionEvent = transactionEvent;
            return null;
        }
    }
}
