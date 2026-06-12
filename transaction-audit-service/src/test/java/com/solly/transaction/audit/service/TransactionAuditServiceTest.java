package com.solly.transaction.audit.service;

import com.solly.transaction.audit.mapper.TransactionAuditRecordMapper;
import com.solly.transaction.audit.model.TransactionAuditRecord;
import com.solly.transaction.audit.model.TransactionEventMetadata;
import com.solly.transaction.audit.model.TransactionEventType;
import com.solly.transaction.audit.model.TransactionStatus;
import com.solly.transaction.audit.model.UserTransactionEvent;
import com.solly.transaction.audit.persistence.entity.TransactionAuditRecordEntity;
import com.solly.transaction.audit.persistence.repository.TransactionAuditRecordRepository;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionAuditServiceTest {

    private final AtomicReference<TransactionAuditRecordEntity> savedEntity = new AtomicReference<>();
    private final TransactionAuditRecordRepository repository = repositoryRecordingSaves(savedEntity);
    private final PersistentTransactionAuditService service = new PersistentTransactionAuditService(
        new TransactionAuditRecordMapper(),
        repository
    );

    @Test
    void mapsMetadataAndPayloadToAuditRecord() {
        Instant eventTime = Instant.parse("2026-05-25T10:15:30Z");
        Instant ingestedAt = Instant.parse("2026-05-25T10:15:31Z");
        TransactionEventMetadata metadata = new TransactionEventMetadata("event_10001", eventTime, ingestedAt);

        TransactionAuditRecord auditRecord = service.audit(metadata, userTransactionEvent(eventTime));

        assertThat(auditRecord)
            .extracting(
                TransactionAuditRecord::eventId,
                TransactionAuditRecord::transactionId,
                TransactionAuditRecord::userId,
                TransactionAuditRecord::accountId,
                TransactionAuditRecord::merchantId,
                TransactionAuditRecord::eventType,
                TransactionAuditRecord::transactionStatus,
                TransactionAuditRecord::amountMinor,
                TransactionAuditRecord::currency,
                TransactionAuditRecord::countryCode,
                TransactionAuditRecord::riskScore,
                TransactionAuditRecord::eventTime,
                TransactionAuditRecord::ingestedAt
            )
            .containsExactly(
                "event_10001",
                "txn_10001",
                "user_42",
                "acct_987",
                "merchant_123",
                TransactionEventType.TRANSACTION_CREATED,
                TransactionStatus.PENDING,
                1299L,
                "USD",
                "US",
                12,
                eventTime,
                ingestedAt
            );
        assertThat(savedEntity.get())
            .extracting(
                TransactionAuditRecordEntity::getEventId,
                TransactionAuditRecordEntity::getTransactionId,
                TransactionAuditRecordEntity::getUserId,
                TransactionAuditRecordEntity::getAccountId,
                TransactionAuditRecordEntity::getMerchantId,
                TransactionAuditRecordEntity::getEventType,
                TransactionAuditRecordEntity::getTransactionStatus,
                TransactionAuditRecordEntity::getAmountMinor,
                TransactionAuditRecordEntity::getCurrency,
                TransactionAuditRecordEntity::getCountryCode,
                TransactionAuditRecordEntity::getRiskScore,
                TransactionAuditRecordEntity::getEventTime,
                TransactionAuditRecordEntity::getIngestedAt
            )
            .containsExactly(
                "event_10001",
                "txn_10001",
                "user_42",
                "acct_987",
                "merchant_123",
                TransactionEventType.TRANSACTION_CREATED,
                TransactionStatus.PENDING,
                1299L,
                "USD",
                "US",
                12,
                eventTime,
                ingestedAt
            );
    }

    private TransactionAuditRecordRepository repositoryRecordingSaves(
        AtomicReference<TransactionAuditRecordEntity> savedEntity
    ) {
        return (TransactionAuditRecordRepository) Proxy.newProxyInstance(
            TransactionAuditRecordRepository.class.getClassLoader(),
            new Class<?>[] { TransactionAuditRecordRepository.class },
            (proxy, method, args) -> {
                if ("save".equals(method.getName())) {
                    savedEntity.set((TransactionAuditRecordEntity) args[0]);
                    return args[0];
                }
                throw new UnsupportedOperationException(method.getName());
            }
        );
    }

    private UserTransactionEvent userTransactionEvent(Instant eventTime) {
        return new UserTransactionEvent(
            "txn_10001",
            "user_42",
            "acct_987",
            "merchant_123",
            TransactionEventType.TRANSACTION_CREATED,
            TransactionStatus.PENDING,
            1299,
            "USD",
            "US",
            12,
            eventTime
        );
    }
}
