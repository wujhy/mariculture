package com.mariculture.api;

import com.mariculture.auth.AppPermission;
import com.mariculture.auth.AuditAction;
import com.mariculture.auth.RequiresPermission;
import com.mariculture.model.FishRaftLayout;
import com.mariculture.service.FarmOverviewService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rafts")
public class RaftController {

    private final FarmOverviewService farmOverviewService;

    public RaftController(FarmOverviewService farmOverviewService) {
        this.farmOverviewService = farmOverviewService;
    }

    @GetMapping("/layout")
    @RequiresPermission(AppPermission.CAGE_VIEW)
    @Operation(summary = "获取鱼排布局")
    public ApiResponse<FishRaftLayout> layout() {
        return ApiResponse.ok(farmOverviewService.raftLayout());
    }

    @PutMapping("/layout")
    @RequiresPermission(AppPermission.CAGE_MANAGE)
    @AuditAction("更新鱼排布局")
    @Operation(summary = "保存鱼排布局")
    public ApiResponse<FishRaftLayout> saveLayout(@RequestBody FishRaftLayout layout) {
        return ApiResponse.ok(farmOverviewService.saveRaftLayout(layout));
    }
}
