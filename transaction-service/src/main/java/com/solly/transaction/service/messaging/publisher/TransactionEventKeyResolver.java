package com.solly.transaction.service.messaging.publisher;

import com.solly.transaction.service.model.event.UserTransactionEvent;
import org.springframework.stereotype.Component;

@Component
public class TransactionEventKeyResolver {

    public String resolveKey(Object payload) {
        if (payload instanceof UserTransactionEvent userTransactionEvent) {
            return userTransactionEvent.transactionId();
        }

        throw new IllegalArgumentException("Unsupported transaction event payload: " + payload.getClass().getName());
    }
}
