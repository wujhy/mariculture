package com.mariculture.api;

import com.mariculture.auth.AppPermission;
import com.mariculture.auth.AuditAction;
import com.mariculture.auth.RequiresPermission;
import com.mariculture.model.WaterQualityRecord;
import com.mariculture.service.FarmOverviewService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@Validated
@RestController
@RequestMapping("/api")
public class MonitoringController {

    private final FarmOverviewService farmOverviewService;

    public MonitoringController(FarmOverviewService farmOverviewService) {
        this.farmOverviewService = farmOverviewService;
    }

    @GetMapping("/water-quality-records")
    @RequiresPermission(AppPermission.WATER_QUALITY_VIEW)
    @Operation(summary = "获取水质记录")
    public ApiResponse<List<WaterQualityRecord>> waterQualityRecords() {
        return ApiResponse.ok(farmOverviewService.waterQualityRecords());
    }

    @PostMapping("/water-quality-records")
    @RequiresPermission(AppPermission.WATER_QUALITY_CREATE)
    @AuditAction("提交水质记录")
    @Operation(summary = "提交水质记录")
    public ApiResponse<WaterQualityRecord> submitWaterQualityRecord(
            @Valid @RequestBody WaterQualityRecordRequest request) {
        return ApiResponse.ok(farmOverviewService.submitWaterQualityRecord(request));
    }

    public record WaterQualityRecordRequest(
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
            @NotBlank(message = "请填写pH")
            @Pattern(regexp = "^\\s*\\d+(\\.\\d+)?\\s*$", message = "pH 必须为数字")
            String ph,
            @NotBlank(message = "请填写盐度")
            @Pattern(regexp = "^\\s*\\d+(\\.\\d+)?\\s*$", message = "盐度必须为数字")
            String salinity,
            String remark,
            LocalDate recordedOn
    ) {
    }
}
