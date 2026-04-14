package com.mariculture.api;

import com.mariculture.auth.AppPermission;
import com.mariculture.auth.AuditAction;
import com.mariculture.auth.RequiresPermission;
import com.mariculture.model.CageSnapshot;
import com.mariculture.service.FarmOverviewService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cages")
public class CageController {

    private final FarmOverviewService farmOverviewService;

    public CageController(FarmOverviewService farmOverviewService) {
        this.farmOverviewService = farmOverviewService;
    }

    @GetMapping
    @RequiresPermission(AppPermission.CAGE_VIEW)
    @Operation(summary = "获取网箱列表")
    public ApiResponse<List<CageSnapshot>> list() {
        return ApiResponse.ok(farmOverviewService.cages());
    }

    @PatchMapping("/{cageCode}/state")
    @RequiresPermission(AppPermission.CAGE_MANAGE)
    @AuditAction("更新网箱状态")
    @Operation(summary = "更新网箱状态")
    public ApiResponse<CageSnapshot> updateState(
            @PathVariable String cageCode,
            @Valid @RequestBody CageStateRequest request) {
        return ApiResponse.ok(farmOverviewService.updateCageState(
                cageCode,
                request.status(),
                request.operationState()
        ));
    }

    public record CageStateRequest(
            @NotBlank(message = "请填写网箱状态")
            String status,
            @NotBlank(message = "请填写作业状态")
            String operationState
    ) {
    }
}
