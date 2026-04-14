package com.mariculture.service;

import com.mariculture.auth.AuthenticatedUser;
import com.mariculture.model.AuditLogEntry;
import com.mariculture.repository.AuditLogRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class AuditLogService {

    private static final DateTimeFormatter AUDIT_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AuditLogRepository repository;
    private final AtomicLong memoryId = new AtomicLong();
    private final List<AuditLogEntry> memoryEntries = new CopyOnWriteArrayList<>();

    public AuditLogService(ObjectProvider<AuditLogRepository> repositoryProvider) {
        this.repository = repositoryProvider.getIfAvailable();
    }

    public void record(
            AuthenticatedUser user,
            String action,
            String requestMethod,
            String requestPath,
            int responseStatus,
            String detail) {
        AuditLogEntry entry = new AuditLogEntry(
                0L,
                user.username(),
                user.displayName(),
                user.roleCode(),
                action,
                requestMethod,
                requestPath,
                responseStatus < 400 ? "成功" : "失败",
                responseStatus,
                detail == null || detail.isBlank() ? "-" : detail,
                LocalDateTime.now().format(AUDIT_TIME_FORMATTER)
        );

        if (repository != null) {
            repository.save(entry);
            return;
        }

        memoryEntries.add(0, new AuditLogEntry(
                memoryId.incrementAndGet(),
                entry.username(),
                entry.displayName(),
                entry.role(),
                entry.action(),
                entry.requestMethod(),
                entry.requestPath(),
                entry.result(),
                entry.responseStatus(),
                entry.detail(),
                entry.happenedAt()
        ));
    }

    public List<AuditLogEntry> recentLogs(int limit) {
        if (repository != null) {
            return repository.findRecent(limit);
        }
        return memoryEntries.stream()
                .limit(limit)
                .toList();
    }
}
