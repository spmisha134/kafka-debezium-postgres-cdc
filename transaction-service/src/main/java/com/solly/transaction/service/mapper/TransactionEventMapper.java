package com.solly.transaction.service.mapper;

import com.solly.transaction.service.model.dto.CreateTransactionRequest;
import com.solly.transaction.service.model.dto.CreateTransactionResponse;
import com.solly.transaction.service.model.event.TransactionEvent;
import com.solly.transaction.service.model.event.UserTransactionEvent;
import org.springframework.stereotype.Component;

@Component
public class TransactionEventMapper {

    public TransactionEvent<UserTransactionEvent> toTransactionEvent(CreateTransactionRequest request) {
        return TransactionEvent.of(
            new UserTransactionEvent(
                request.transactionId(),
                request.userId(),
                request.accountId(),
                request.merchantId(),
                request.eventType(),
                request.transactionStatus(),
                request.amountMinor(),
                request.currency(),
                request.countryCode(),
                request.riskScore(),
                request.eventTime()
            ),
            request.eventTime()
        );
    }

    public CreateTransactionResponse toCreateTransactionResponse(TransactionEvent<UserTransactionEvent> event) {
        UserTransactionEvent payload = event.payload();

        return new CreateTransactionResponse(
            event.metadata().eventId(),
            payload.transactionId(),
            payload.eventType(),
            payload.transactionStatus(),
            event.metadata().eventTime(),
            event.metadata().ingestedAt()
        );
    }
}
