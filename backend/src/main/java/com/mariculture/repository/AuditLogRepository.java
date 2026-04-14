package com.mariculture.repository;

import com.mariculture.model.AuditLogEntry;

import java.util.List;

public interface AuditLogRepository {

    AuditLogEntry save(AuditLogEntry entry);

    List<AuditLogEntry> findRecent(int limit);
}
