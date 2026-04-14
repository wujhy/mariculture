package com.mariculture.api;

import com.mariculture.auth.AppPermission;
import com.mariculture.auth.RequiresPermission;
import com.mariculture.model.DashboardSummary;
import com.mariculture.service.FarmOverviewService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final FarmOverviewService farmOverviewService;

    public DashboardController(FarmOverviewService farmOverviewService) {
        this.farmOverviewService = farmOverviewService;
    }

    @GetMapping("/summary")
    @RequiresPermission(AppPermission.DASHBOARD_VIEW)
    @Operation(summary = "获取养殖看板概览")
    public ApiResponse<DashboardSummary> summary() {
        return ApiResponse.ok(farmOverviewService.dashboardSummary());
    }
}
