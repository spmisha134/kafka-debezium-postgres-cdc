package com.solly.transaction.service.messaging.publisher;

import com.solly.transaction.service.model.event.TransactionEvent;

public interface TransactionEventPublisher {

    <T> TransactionEvent<T> publish(TransactionEvent<T> event);
}
