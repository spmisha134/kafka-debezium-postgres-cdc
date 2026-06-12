package com.solly.transaction.audit.service;

import com.solly.transaction.audit.model.TransactionAuditRecord;
import com.solly.transaction.audit.model.TransactionEventMetadata;
import com.solly.transaction.audit.model.UserTransactionEvent;

public interface TransactionAuditService {

    TransactionAuditRecord audit(TransactionEventMetadata metadata, UserTransactionEvent transactionEvent);
}
