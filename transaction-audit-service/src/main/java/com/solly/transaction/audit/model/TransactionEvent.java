package com.solly.transaction.audit.model;

public record TransactionEvent(
    TransactionEventMetadata metadata,
    Object payload
) implements TransactionEventEnvelope {
}
