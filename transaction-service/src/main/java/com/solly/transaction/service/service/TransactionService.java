package com.solly.transaction.service.service;

import com.solly.transaction.service.mapper.TransactionEventMapper;
import com.solly.transaction.service.messaging.publisher.TransactionEventPublisher;
import com.solly.transaction.service.model.dto.CreateTransactionRequest;
import com.solly.transaction.service.model.dto.CreateTransactionResponse;
import com.solly.transaction.service.model.event.TransactionEvent;
import com.solly.transaction.service.model.event.UserTransactionEvent;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class TransactionService {

    private final TransactionEventPublisher transactionEventPublisher;
    private final TransactionEventMapper transactionEventMapper;

    public TransactionService(
        TransactionEventPublisher transactionEventPublisher,
        TransactionEventMapper transactionEventMapper
    ) {
        this.transactionEventPublisher = transactionEventPublisher;
        this.transactionEventMapper = transactionEventMapper;
    }

    public CompletableFuture<CreateTransactionResponse> createTransaction(CreateTransactionRequest request) {
        TransactionEvent<UserTransactionEvent> event = transactionEventMapper.toTransactionEvent(request);
        return transactionEventPublisher.publish(event)
            .thenApply(transactionEventMapper::toCreateTransactionResponse);
    }
}
