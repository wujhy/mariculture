package com.mariculture.api;

import com.mariculture.auth.AppPermission;
import com.mariculture.auth.AuditAction;
import com.mariculture.auth.RequiresPermission;
import com.mariculture.model.DeviceAsset;
import com.mariculture.model.DeviceTelemetryRecord;
import com.mariculture.model.MaintenanceWorkOrder;
import com.mariculture.service.FarmOverviewService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@Validated
@RestController
@RequestMapping("/api")
public class FacilityController {

    private final FarmOverviewService farmOverviewService;

    public FacilityController(FarmOverviewService farmOverviewService) {
        this.farmOverviewService = farmOverviewService;
    }

    @GetMapping("/devices")
    @RequiresPermission(AppPermission.DEVICE_VIEW)
    @Operation(summary = "获取设备资产列表")
    public ApiResponse<List<DeviceAsset>> devices() {
        return ApiResponse.ok(farmOverviewService.devices());
    }

    @GetMapping("/maintenance-orders")
    @RequiresPermission(AppPermission.MAINTENANCE_VIEW)
    @Operation(summary = "获取保养工单列表")
    public ApiResponse<List<MaintenanceWorkOrder>> maintenanceOrders() {
        return ApiResponse.ok(farmOverviewService.maintenanceOrders());
    }

    @GetMapping("/device-telemetry")
    @RequiresPermission(AppPermission.DEVICE_VIEW)
    @Operation(summary = "获取最近设备遥测记录")
    public ApiResponse<List<DeviceTelemetryRecord>> deviceTelemetry() {
        return ApiResponse.ok(farmOverviewService.deviceTelemetryRecords());
    }

    @PatchMapping("/maintenance-orders/{orderCode}/status")
    @RequiresPermission(AppPermission.MAINTENANCE_MANAGE)
    @AuditAction("更新保养工单状态")
    @Operation(summary = "更新保养工单状态")
    public ApiResponse<MaintenanceWorkOrder> updateMaintenanceOrderStatus(
            @PathVariable String orderCode,
            @Valid @RequestBody MaintenanceOrderStatusRequest request) {
        return ApiResponse.ok(farmOverviewService.updateMaintenanceOrderStatus(orderCode, request.status()));
    }

    @PostMapping("/devices/{deviceCode}/telemetry")
    @RequiresPermission(AppPermission.DEVICE_MANAGE)
    @AuditAction("提交设备遥测")
    @Operation(summary = "提交设备遥测记录")
    public ApiResponse<DeviceTelemetryRecord> submitDeviceTelemetry(
            @PathVariable String deviceCode,
            @Valid @RequestBody DeviceTelemetryRequest request) {
        return ApiResponse.ok(farmOverviewService.submitDeviceTelemetry(request, deviceCode));
    }

    public record MaintenanceOrderStatusRequest(
            @NotBlank(message = "请填写工单状态")
            String status
    ) {
    }

    public record DeviceTelemetryRequest(
            @NotBlank(message = "请填写指标类型")
            String metricCode,
            @NotBlank(message = "请填写指标值")
            @Pattern(regexp = "^\\s*-?\\d+(\\.\\d+)?\\s*$", message = "指标值必须为数字")
            String metricValue,
            String remark,
            LocalDateTime recordedAt
    ) {
    }
}
