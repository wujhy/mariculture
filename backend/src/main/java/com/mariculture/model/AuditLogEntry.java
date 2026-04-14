package com.mariculture.model;

public record AuditLogEntry(
        long id,
        String username,
        String displayName,
        String role,
        String action,
        String requestMethod,
        String requestPath,
        String result,
        int responseStatus,
        String detail,
        String happenedAt
) {
}
