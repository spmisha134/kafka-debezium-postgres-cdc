package com.solly.transaction.service.model.event;

public interface TransactionEventEnvelope {

    TransactionEventMetadata metadata();

    Object payload();
}
