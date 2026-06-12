package com.solly.transaction.service.controller;

import com.solly.transaction.service.mapper.TransactionEventMapper;
import com.solly.transaction.service.model.dto.CreateTransactionRequest;
import com.solly.transaction.service.model.dto.CreateTransactionResponse;
import com.solly.transaction.service.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;
    private final TransactionEventMapper transactionEventMapper;

    public TransactionController(
        TransactionService transactionService,
        TransactionEventMapper transactionEventMapper
    ) {
        this.transactionService = transactionService;
        this.transactionEventMapper = transactionEventMapper;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CreateTransactionResponse createTransaction(@Valid @RequestBody CreateTransactionRequest request) {
        return transactionEventMapper.toCreateTransactionResponse(
            transactionService.createTransaction(request)
        );
    }
}
