package com.mariculture.api;

import com.mariculture.auth.AppPermission;
import com.mariculture.auth.RequiresPermission;
import com.mariculture.model.AnalyticsOverview;
import com.mariculture.service.FarmOverviewService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final FarmOverviewService farmOverviewService;

    public AnalyticsController(FarmOverviewService farmOverviewService) {
        this.farmOverviewService = farmOverviewService;
    }

    @GetMapping("/overview")
    @RequiresPermission(AppPermission.ANALYTICS_VIEW)
    @Operation(summary = "获取经营分析概览")
    public ApiResponse<AnalyticsOverview> overview() {
        return ApiResponse.ok(farmOverviewService.analyticsOverview());
    }
}
