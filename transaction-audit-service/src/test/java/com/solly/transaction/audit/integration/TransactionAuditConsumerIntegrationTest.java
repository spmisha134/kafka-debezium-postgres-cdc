package com.solly.transaction.audit.integration;

import com.solly.transaction.audit.consumer.TransactionEventHeaders;
import com.solly.transaction.audit.model.TransactionEventType;
import com.solly.transaction.audit.model.TransactionStatus;
import com.solly.transaction.audit.model.UserTransactionEvent;
import com.solly.transaction.audit.TransactionAuditServiceApplication;
import com.solly.transaction.audit.persistence.entity.TransactionAuditRecordEntity;
import com.solly.transaction.audit.persistence.repository.TransactionAuditRecordRepository;
import io.confluent.kafka.serializers.AbstractKafkaSchemaSerDeConfig;
import io.confluent.kafka.serializers.json.KafkaJsonSchemaSerializer;
import io.confluent.kafka.serializers.json.KafkaJsonSchemaSerializerConfig;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.NONE;

@SpringBootTest(
    webEnvironment = NONE,
    classes = TransactionAuditServiceApplication.class
)
class TransactionAuditConsumerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private TransactionAuditRecordRepository auditRecordRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void consumesTransactionEventFromKafkaAndStoresAuditRecordInPostgres() throws Exception {
        UserTransactionEvent event = transactionEvent();

        publish(event);

        TransactionAuditRecordEntity auditRecord = awaitAuditRecord("event_it_10001");
        assertThat(auditRecord.getEventId()).isEqualTo("event_it_10001");
        assertThat(auditRecord.getTransactionId()).isEqualTo("txn_it_10001");
        assertThat(auditRecord.getUserId()).isEqualTo("user_42");
        assertThat(auditRecord.getAccountId()).isEqualTo("acct_987");
        assertThat(auditRecord.getMerchantId()).isEqualTo("merchant_123");
        assertThat(auditRecord.getEventType()).isEqualTo(TransactionEventType.TRANSACTION_CREATED);
        assertThat(auditRecord.getTransactionStatus()).isEqualTo(TransactionStatus.PENDING);
        assertThat(auditRecord.getAmountMinor()).isEqualTo(1299L);
        assertThat(auditRecord.getCurrency()).isEqualTo("USD");
        assertThat(auditRecord.getCountryCode()).isEqualTo("US");
        assertThat(auditRecord.getRiskScore()).isEqualTo(12);
        assertThat(auditRecord.getEventTime()).isEqualTo(Instant.parse("2026-05-25T10:15:30Z"));
        assertThat(auditRecord.getIngestedAt()).isEqualTo(Instant.parse("2026-05-25T10:15:31Z"));
        assertThat(isTransactionAuditPublished()).isTrue();
    }

    private void publish(UserTransactionEvent event) {
        try (KafkaProducer<String, UserTransactionEvent> producer = new KafkaProducer<>(producerProperties())) {
            ProducerRecord<String, UserTransactionEvent> record = new ProducerRecord<>(AUDIT_EVENTS_TOPIC, "txn_it_10001", event);
            addHeader(record, TransactionEventHeaders.EVENT_ID, "event_it_10001");
            addHeader(record, TransactionEventHeaders.EVENT_TIME, "2026-05-25T10:15:30Z");
            addHeader(record, TransactionEventHeaders.INGESTED_AT, "2026-05-25T10:15:31Z");
            producer.send(record);
            producer.flush();
        }
    }

    private void addHeader(ProducerRecord<String, UserTransactionEvent> record, String key, String value) {
        record.headers().add(key, value.getBytes(StandardCharsets.UTF_8));
    }

    private UserTransactionEvent transactionEvent() {
        Instant eventTime = Instant.parse("2026-05-25T10:15:30Z");
        return new UserTransactionEvent(
            "txn_it_10001",
            "user_42",
            "acct_987",
            "merchant_123",
            TransactionEventType.TRANSACTION_CREATED,
            TransactionStatus.PENDING,
            1299,
            "USD",
            "US",
            12,
            eventTime
        );
    }

    private TransactionAuditRecordEntity awaitAuditRecord(String eventId) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        Optional<TransactionAuditRecordEntity> auditRecord = auditRecordRepository.findById(eventId);
        while (auditRecord.isEmpty() && System.nanoTime() < deadline) {
            Thread.sleep(200);
            auditRecord = auditRecordRepository.findById(eventId);
        }
        assertThat(auditRecord).isPresent();
        return auditRecord.get();
    }

    private boolean isTransactionAuditPublished() {
        return Boolean.TRUE.equals(jdbcTemplate.queryForObject(
            """
                SELECT EXISTS (
                    SELECT 1
                    FROM pg_catalog.pg_publication_tables
                    WHERE pubname = 'transaction_audit_publication'
                        AND schemaname = 'public'
                        AND tablename = 'transaction_audit'
                )
                """,
            Boolean.class
        ));
    }

    private Properties producerProperties() {
        Properties properties = new Properties();
        properties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaContainer.getBootstrapServers());
        properties.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        properties.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, KafkaJsonSchemaSerializer.class);
        properties.put(AbstractKafkaSchemaSerDeConfig.SCHEMA_REGISTRY_URL_CONFIG, schemaRegistryUrl());
        properties.put(AbstractKafkaSchemaSerDeConfig.AUTO_REGISTER_SCHEMAS, true);
        properties.put(KafkaJsonSchemaSerializerConfig.WRITE_DATES_AS_ISO8601, true);
        properties.put(KafkaJsonSchemaSerializerConfig.ONEOF_FOR_NULLABLES, true);
        return properties;
    }
}
