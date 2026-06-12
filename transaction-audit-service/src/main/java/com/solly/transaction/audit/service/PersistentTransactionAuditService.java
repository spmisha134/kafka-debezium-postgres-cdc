package com.solly.transaction.audit.service;

import com.solly.transaction.audit.mapper.TransactionAuditRecordMapper;
import com.solly.transaction.audit.model.TransactionAuditRecord;
import com.solly.transaction.audit.model.TransactionEventMetadata;
import com.solly.transaction.audit.model.UserTransactionEvent;
import com.solly.transaction.audit.persistence.repository.TransactionAuditRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PersistentTransactionAuditService implements TransactionAuditService {

    private static final Logger logger = LoggerFactory.getLogger(PersistentTransactionAuditService.class);

    private final TransactionAuditRecordMapper transactionAuditRecordMapper;
    private final TransactionAuditRecordRepository transactionAuditRecordRepository;

    public PersistentTransactionAuditService(
        TransactionAuditRecordMapper transactionAuditRecordMapper,
        TransactionAuditRecordRepository transactionAuditRecordRepository
    ) {
        this.transactionAuditRecordMapper = transactionAuditRecordMapper;
        this.transactionAuditRecordRepository = transactionAuditRecordRepository;
    }

    @Override
    @Transactional
    public TransactionAuditRecord audit(TransactionEventMetadata metadata, UserTransactionEvent transactionEvent) {
        TransactionAuditRecord auditRecord = transactionAuditRecordMapper.toTransactionAuditRecord(
            metadata,
            transactionEvent
        );
        transactionAuditRecordRepository.save(
            transactionAuditRecordMapper.toTransactionAuditRecordEntity(auditRecord)
        );

        logger.info(
            "Audit recorded eventId={}, transactionId={}, userId={}, eventType={}, status={}, amountMinor={}",
            auditRecord.eventId(),
            auditRecord.transactionId(),
            auditRecord.userId(),
            auditRecord.eventType(),
            auditRecord.transactionStatus(),
            auditRecord.amountMinor()
        );
        return auditRecord;
    }
}
