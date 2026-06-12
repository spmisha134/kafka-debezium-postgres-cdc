package com.solly.transaction.service.model.event;

import java.time.Instant;
import java.util.UUID;

public record TransactionEvent<T>(
    TransactionEventMetadata metadata,
    T payload
) implements TransactionEventEnvelope {

    public static <T> TransactionEvent<T> of(T payload, Instant eventTime) {
        Instant ingestedAt = Instant.now();
        return new TransactionEvent<>(
            new TransactionEventMetadata(
                UUID.randomUUID().toString(),
                eventTime != null ? eventTime : ingestedAt,
                ingestedAt
            ),
            payload
        );
    }
}
