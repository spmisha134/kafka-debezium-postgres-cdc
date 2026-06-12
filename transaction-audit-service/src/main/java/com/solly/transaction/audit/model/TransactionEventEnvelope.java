package com.solly.transaction.audit.model;

public interface TransactionEventEnvelope {

    TransactionEventMetadata metadata();

    Object payload();
}
