package com.solly.transaction.audit.persistence.repository;

import com.solly.transaction.audit.persistence.entity.TransactionAuditRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionAuditRecordRepository extends JpaRepository<TransactionAuditRecordEntity, String> {
}
