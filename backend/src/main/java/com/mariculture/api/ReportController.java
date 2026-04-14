package com.mariculture.api;

import com.mariculture.auth.AppPermission;
import com.mariculture.auth.AuthService;
import com.mariculture.auth.AuthenticatedUser;
import com.mariculture.auth.RequiresPermission;
import com.mariculture.service.ReportService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private static final MediaType CSV_MEDIA_TYPE = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final ReportService reportService;
    private final AuthService authService;

    public ReportController(ReportService reportService, AuthService authService) {
        this.reportService = reportService;
        this.authService = authService;
    }

    @GetMapping("/sales.csv")
    @RequiresPermission({AppPermission.SALES_VIEW, AppPermission.ANALYTICS_VIEW})
    public ResponseEntity<byte[]> salesCsv() {
        return csvResponse(reportService.exportSalesCsv(), "mariculture-sales-report");
    }

    @GetMapping("/operations.csv")
    @RequiresPermission({
            AppPermission.ALERT_VIEW,
            AppPermission.TASK_VIEW,
            AppPermission.WATER_QUALITY_VIEW,
            AppPermission.FEEDING_VIEW,
            AppPermission.DEVICE_VIEW,
            AppPermission.MAINTENANCE_VIEW
    })
    public ResponseEntity<byte[]> operationsCsv(HttpServletRequest request) {
        AuthenticatedUser user = authService.currentUser(request);
        return csvResponse(reportService.exportOperationsCsv(user), "mariculture-operations-report");
    }

    @GetMapping("/audit.csv")
    @RequiresPermission(AppPermission.AUDIT_VIEW)
    public ResponseEntity<byte[]> auditCsv() {
        return csvResponse(reportService.exportAuditCsv(), "mariculture-audit-report");
    }

    private ResponseEntity<byte[]> csvResponse(String content, String filenamePrefix) {
        byte[] body = ("\uFEFF" + content).getBytes(StandardCharsets.UTF_8);
        String filename = filenamePrefix + "-" + LocalDate.now() + ".csv";
        return ResponseEntity.ok()
                .contentType(CSV_MEDIA_TYPE)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(filename, StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(body);
    }
}
