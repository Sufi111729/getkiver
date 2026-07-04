package com.sufi.getkiver.repository;

import com.sufi.getkiver.entity.ProviderAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProviderAuditLogRepository extends JpaRepository<ProviderAuditLog, Long> {
}
