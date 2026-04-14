package com.mariculture.api;

import com.mariculture.auth.AppPermission;
import com.mariculture.auth.RequiresPermission;
import com.mariculture.model.AuditLogEntry;
import com.mariculture.service.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api")
public class AuditController {

    private final AuditLogService auditLogService;

    public AuditController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping("/audit-logs")
    @RequiresPermission(AppPermission.AUDIT_VIEW)
    @Operation(summary = "获取最近操作审计日志")
    public ApiResponse<List<AuditLogEntry>> auditLogs(
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int limit) {
        return ApiResponse.ok(auditLogService.recentLogs(limit));
    }
}
