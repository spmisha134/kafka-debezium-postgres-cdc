package com.solly.transaction.audit.consumer;

import com.solly.transaction.audit.model.TransactionEventMetadata;
import com.solly.transaction.audit.model.UserTransactionEvent;
import com.solly.transaction.audit.service.TransactionAuditService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Component
public class TransactionAuditConsumer {

    private final TransactionAuditService transactionAuditService;

    public TransactionAuditConsumer(
        TransactionAuditService transactionAuditService
    ) {
        this.transactionAuditService = transactionAuditService;
    }

    @KafkaListener(topics = "${kafka.topics.auditEvents}")
    public void consume(ConsumerRecord<String, UserTransactionEvent> record) {
        transactionAuditService.audit(metadata(record), record.value());
    }

    private TransactionEventMetadata metadata(ConsumerRecord<String, UserTransactionEvent> record) {
        return new TransactionEventMetadata(
            headerValue(record, TransactionEventHeaders.EVENT_ID),
            Instant.parse(headerValue(record, TransactionEventHeaders.EVENT_TIME)),
            Instant.parse(headerValue(record, TransactionEventHeaders.INGESTED_AT))
        );
    }

    private String headerValue(ConsumerRecord<String, UserTransactionEvent> record, String headerName) {
        Header header = record.headers().lastHeader(headerName);
        if (header == null) {
            throw new IllegalArgumentException("Missing Kafka header: " + headerName);
        }
        return new String(header.value(), StandardCharsets.UTF_8);
    }
}
