package com.mariculture.api;

import com.mariculture.auth.AppPermission;
import com.mariculture.auth.AuditAction;
import com.mariculture.auth.RequiresPermission;
import com.mariculture.model.SalesOrder;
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
@RequestMapping("/api/sales")
public class SalesController {

    private final FarmOverviewService farmOverviewService;

    public SalesController(FarmOverviewService farmOverviewService) {
        this.farmOverviewService = farmOverviewService;
    }

    @GetMapping("/orders")
    @RequiresPermission(AppPermission.SALES_VIEW)
    @Operation(summary = "获取销售订单追溯列表")
    public ApiResponse<List<SalesOrder>> orders() {
        return ApiResponse.ok(farmOverviewService.salesOrders());
    }

    @PatchMapping("/orders/{orderCode}/status")
    @RequiresPermission(AppPermission.SALES_MANAGE)
    @AuditAction("更新销售订单状态")
    @Operation(summary = "更新销售订单状态")
    public ApiResponse<SalesOrder> updateSalesOrderStatus(
            @PathVariable String orderCode,
            @Valid @RequestBody SalesOrderStatusRequest request) {
        return ApiResponse.ok(farmOverviewService.updateSalesOrderStatus(orderCode, request.status()));
    }

    public record SalesOrderStatusRequest(
            @NotBlank(message = "请填写订单状态")
            String status
    ) {
    }
}
