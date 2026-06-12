package com.solly.transaction.audit.mapper;

import com.solly.transaction.audit.model.TransactionAuditRecord;
import com.solly.transaction.audit.model.TransactionEventMetadata;
import com.solly.transaction.audit.model.UserTransactionEvent;
import com.solly.transaction.audit.persistence.entity.TransactionAuditRecordEntity;
import org.springframework.stereotype.Component;

@Component
public class TransactionAuditRecordMapper {

    public TransactionAuditRecord toTransactionAuditRecord(
        TransactionEventMetadata metadata,
        UserTransactionEvent transactionEvent
    ) {
        return new TransactionAuditRecord(
            metadata.eventId(),
            transactionEvent.transactionId(),
            transactionEvent.userId(),
            transactionEvent.accountId(),
            transactionEvent.merchantId(),
            transactionEvent.eventType(),
            transactionEvent.transactionStatus(),
            transactionEvent.amountMinor(),
            transactionEvent.currency(),
            transactionEvent.countryCode(),
            transactionEvent.riskScore(),
            metadata.eventTime(),
            metadata.ingestedAt()
        );
    }

    public TransactionAuditRecordEntity toTransactionAuditRecordEntity(TransactionAuditRecord auditRecord) {
        return new TransactionAuditRecordEntity(
            auditRecord.eventId(),
            auditRecord.transactionId(),
            auditRecord.userId(),
            auditRecord.accountId(),
            auditRecord.merchantId(),
            auditRecord.eventType(),
            auditRecord.transactionStatus(),
            auditRecord.amountMinor(),
            auditRecord.currency(),
            auditRecord.countryCode(),
            auditRecord.riskScore(),
            auditRecord.eventTime(),
            auditRecord.ingestedAt()
        );
    }
}
