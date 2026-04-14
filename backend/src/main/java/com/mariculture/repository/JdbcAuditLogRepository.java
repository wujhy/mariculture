package com.mariculture.repository;

import com.mariculture.model.AuditLogEntry;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@Profile("sqlite")
public class JdbcAuditLogRepository implements AuditLogRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcAuditLogRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public AuditLogEntry save(AuditLogEntry entry) {
        jdbcTemplate.update("""
                insert into audit_log (
                    username,
                    display_name,
                    role,
                    action,
                    request_method,
                    request_path,
                    result,
                    response_status,
                    detail,
                    happened_at
                ) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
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
        );

        Long id = jdbcTemplate.queryForObject("select last_insert_rowid()", Long.class);
        return new AuditLogEntry(
                id == null ? 0L : id,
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
        );
    }

    @Override
    public List<AuditLogEntry> findRecent(int limit) {
        return jdbcTemplate.query("""
                select id, username, display_name, role, action, request_method, request_path, result, response_status, detail, happened_at
                from audit_log
                order by id desc
                limit ?
                """, (rs, rowNum) -> new AuditLogEntry(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("display_name"),
                rs.getString("role"),
                rs.getString("action"),
                rs.getString("request_method"),
                rs.getString("request_path"),
                rs.getString("result"),
                rs.getInt("response_status"),
                rs.getString("detail"),
                rs.getString("happened_at")
        ), limit);
    }
}
