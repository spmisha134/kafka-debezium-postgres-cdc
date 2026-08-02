package com.solly.transaction.service.messaging.publisher;

import com.solly.transaction.service.model.event.TransactionEvent;

import java.util.concurrent.CompletableFuture;

public interface TransactionEventPublisher {

    <T> CompletableFuture<TransactionEvent<T>> publish(TransactionEvent<T> event);
}
