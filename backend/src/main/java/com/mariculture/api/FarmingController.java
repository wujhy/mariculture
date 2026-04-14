package com.mariculture.api;

import com.mariculture.auth.AppPermission;
import com.mariculture.auth.AuditAction;
import com.mariculture.auth.RequiresPermission;
import com.mariculture.model.FeedingPlan;
import com.mariculture.model.FarmingBatch;
import com.mariculture.model.SpeciesProfile;
import com.mariculture.service.FarmOverviewService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api")
public class FarmingController {

    private final FarmOverviewService farmOverviewService;

    public FarmingController(FarmOverviewService farmOverviewService) {
        this.farmOverviewService = farmOverviewService;
    }

    @GetMapping("/batches")
    @RequiresPermission(AppPermission.BATCH_VIEW)
    @Operation(summary = "获取养殖批次列表")
    public ApiResponse<List<FarmingBatch>> batches() {
        return ApiResponse.ok(farmOverviewService.batches());
    }

    @GetMapping("/species")
    @RequiresPermission(AppPermission.SPECIES_VIEW)
    @Operation(summary = "获取品种档案列表")
    public ApiResponse<List<SpeciesProfile>> species() {
        return ApiResponse.ok(farmOverviewService.species());
    }

    @GetMapping("/feeding-plans")
    @RequiresPermission(AppPermission.FEEDING_VIEW)
    @Operation(summary = "获取投喂建议列表")
    public ApiResponse<List<FeedingPlan>> feedingPlans() {
        return ApiResponse.ok(farmOverviewService.feedingPlans());
    }

    @PatchMapping("/feeding-plans/{planCode}/status")
    @RequiresPermission(AppPermission.FEEDING_MANAGE)
    @AuditAction("更新投喂计划状态")
    @Operation(summary = "更新投喂建议状态")
    public ApiResponse<FeedingPlan> updateFeedingPlanStatus(
            @PathVariable String planCode,
            @Valid @RequestBody FeedingPlanStatusRequest request) {
        return ApiResponse.ok(farmOverviewService.updateFeedingPlanStatus(planCode, request.status()));
    }

    public record FeedingPlanStatusRequest(
            @NotBlank(message = "请填写投喂计划状态")
            String status
    ) {
    }
}
