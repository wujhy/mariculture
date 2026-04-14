package com.mariculture.api;

import com.mariculture.auth.AppPermission;
import com.mariculture.auth.AuditAction;
import com.mariculture.auth.RequiresPermission;
import com.mariculture.model.AlertItem;
import com.mariculture.model.InspectionSubmission;
import com.mariculture.model.MobileTask;
import com.mariculture.service.FarmOverviewService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api")
public class OperationsController {

    private final FarmOverviewService farmOverviewService;

    public OperationsController(FarmOverviewService farmOverviewService) {
        this.farmOverviewService = farmOverviewService;
    }

    @GetMapping("/alerts")
    @RequiresPermission(AppPermission.ALERT_VIEW)
    @Operation(summary = "获取告警列表")
    public ApiResponse<List<AlertItem>> alerts() {
        return ApiResponse.ok(farmOverviewService.alerts());
    }

    @GetMapping("/tasks/mobile")
    @RequiresPermission(AppPermission.TASK_VIEW)
    @Operation(summary = "获取移动端任务清单")
    public ApiResponse<List<MobileTask>> mobileTasks() {
        return ApiResponse.ok(farmOverviewService.mobileTasks());
    }

    @GetMapping("/inspections")
    @RequiresPermission(AppPermission.INSPECTION_VIEW)
    @Operation(summary = "获取巡检记录")
    public ApiResponse<List<InspectionSubmission>> inspections() {
        return ApiResponse.ok(farmOverviewService.inspectionHistory());
    }

    @PostMapping("/inspections")
    @RequiresPermission(AppPermission.INSPECTION_CREATE)
    @AuditAction("提交巡检记录")
    @Operation(summary = "提交巡检记录")
    public ApiResponse<InspectionSubmission> submitInspection(
            @Valid @RequestBody InspectionRequest request) {
        return ApiResponse.ok(farmOverviewService.submitInspection(request));
    }

    @PatchMapping("/alerts/{alertCode}/status")
    @RequiresPermission(AppPermission.ALERT_MANAGE)
    @AuditAction("更新告警状态")
    @Operation(summary = "更新告警状态")
    public ApiResponse<AlertItem> updateAlertStatus(
            @PathVariable String alertCode,
            @Valid @RequestBody AlertStatusRequest request) {
        return ApiResponse.ok(farmOverviewService.updateAlertStatus(alertCode, request.status()));
    }

    @PatchMapping("/tasks/mobile/{taskCode}/status")
    @RequiresPermission(AppPermission.TASK_MANAGE)
    @AuditAction("更新任务状态")
    @Operation(summary = "更新移动任务状态")
    public ApiResponse<MobileTask> updateTaskStatus(
            @PathVariable String taskCode,
            @Valid @RequestBody TaskStatusRequest request) {
        return ApiResponse.ok(farmOverviewService.updateMobileTaskStatus(taskCode, request.status()));
    }

    public record InspectionRequest(
            @NotBlank(message = "请填写巡检人")
            String inspector,
            @NotBlank(message = "请填写网箱编号")
            @Pattern(regexp = "^\\s*(?i:[A-Z0-9-]{4,32})\\s*$", message = "网箱编号格式不正确")
            String cageCode,
            @NotBlank(message = "请填写水温")
            @Pattern(regexp = "^\\s*-?\\d+(\\.\\d+)?\\s*$", message = "水温必须为数字")
            String waterTemperature,
            @NotBlank(message = "请填写溶解氧")
            @Pattern(regexp = "^\\s*\\d+(\\.\\d+)?\\s*$", message = "溶解氧必须为数字")
            String dissolvedOxygen,
            String remark,
            java.time.LocalDate inspectedOn
    ) {
    }

    public record AlertStatusRequest(
            @NotBlank(message = "请填写告警状态")
            String status
    ) {
    }

    public record TaskStatusRequest(
            @NotBlank(message = "请填写任务状态")
            String status
    ) {
    }
}
