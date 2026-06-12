package com.solly.transaction.service.messaging.publisher;

import com.solly.transaction.service.TransactionServiceApplication;
import com.solly.transaction.service.model.event.UserTransactionEvent;
import org.springframework.stereotype.Component;

@Component
public class TransactionEventTopicResolver {

    public String resolveTopic(Object payload) {
        if (payload instanceof UserTransactionEvent userTransactionEvent) {
            return switch (userTransactionEvent.eventType()) {
                case TRANSACTION_CREATED,
                     TRANSACTION_AUTHORIZED,
                     TRANSACTION_CAPTURED,
                     TRANSACTION_SETTLED,
                     TRANSACTION_FAILED,
                     TRANSACTION_REFUNDED -> TransactionServiceApplication.AUDIT_EVENTS_TOPIC;
            };
        }

        throw new IllegalArgumentException("Unsupported transaction event payload: " + payload.getClass().getName());
    }
}
