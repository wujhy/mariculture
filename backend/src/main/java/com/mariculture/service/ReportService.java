package com.mariculture.service;

import com.mariculture.auth.AppPermission;
import com.mariculture.auth.AuthenticatedUser;
import com.mariculture.model.AlertItem;
import com.mariculture.model.AuditLogEntry;
import com.mariculture.model.DeviceAsset;
import com.mariculture.model.DeviceTelemetryRecord;
import com.mariculture.model.FeedingPlan;
import com.mariculture.model.MaintenanceWorkOrder;
import com.mariculture.model.MobileTask;
import com.mariculture.model.SalesOrder;
import com.mariculture.model.WaterQualityRecord;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ReportService {

    private final FarmOverviewService farmOverviewService;
    private final AuditLogService auditLogService;

    public ReportService(FarmOverviewService farmOverviewService, AuditLogService auditLogService) {
        this.farmOverviewService = farmOverviewService;
        this.auditLogService = auditLogService;
    }

    public String exportSalesCsv() {
        List<String> lines = new ArrayList<>();
        lines.add("销售追溯报表");
        lines.add(csvLine("订单号", "追溯码", "批次", "品种", "客户", "重量(kg)", "金额", "单价(元/kg)", "质量等级", "冷链状态", "订单状态", "发货日期"));

        for (SalesOrder order : farmOverviewService.salesOrders()) {
            lines.add(csvLine(
                    order.orderCode(),
                    order.traceCode(),
                    order.batchCode(),
                    order.speciesName(),
                    order.customerName(),
                    order.quantityKg(),
                    order.totalAmount(),
                    order.unitPrice(),
                    order.qualityGrade(),
                    order.coldChainStatus(),
                    order.status(),
                    order.shippedOn()
            ));
        }

        lines.add("");
        lines.add("经营分析");
        var analytics = farmOverviewService.analyticsOverview();
        lines.add(csvLine("指标", "值"));
        lines.add(csvLine("销售额", analytics.totalSalesAmount()));
        lines.add(csvLine("均价(元/kg)", analytics.averageUnitPrice()));
        lines.add(csvLine("毛利率(%)", analytics.grossMarginRate()));
        lines.add(csvLine("签收率(%)", analytics.signedOrderRate()));
        lines.add(csvLine("追溯覆盖率(%)", analytics.traceabilityCoverageRate()));
        lines.add(csvLine("告警闭环率(%)", analytics.alertClosureRate()));
        lines.add(csvLine("保养完成率(%)", analytics.maintenanceCompletionRate()));
        return String.join("\r\n", lines);
    }

    public String exportOperationsCsv(AuthenticatedUser user) {
        List<String> lines = new ArrayList<>();
        lines.add("运维日报");
        lines.add(csvLine("导出账号", user.displayName()));
        lines.add(csvLine("角色", user.roleCode()));
        lines.add("");

        if (user.hasPermission(AppPermission.ALERT_VIEW)) {
            lines.add("告警中心");
            lines.add(csvLine("告警编号", "优先级", "标题", "状态", "发生时间"));
            for (AlertItem alert : farmOverviewService.alerts()) {
                lines.add(csvLine(
                        alert.alertCode(),
                        alert.priority(),
                        alert.title(),
                        alert.status(),
                        alert.happenedAt()
                ));
            }
            lines.add("");
        }

        if (user.hasPermission(AppPermission.TASK_VIEW)) {
            lines.add("任务流转");
            lines.add(csvLine("任务编号", "标题", "区域", "截止时间", "状态"));
            for (MobileTask task : farmOverviewService.mobileTasks()) {
                lines.add(csvLine(
                        task.taskCode(),
                        task.title(),
                        task.area(),
                        task.deadline(),
                        task.status()
                ));
            }
            lines.add("");
        }

        if (user.hasPermission(AppPermission.WATER_QUALITY_VIEW)) {
            lines.add("最近水质");
            lines.add(csvLine("记录编号", "网箱", "巡检人", "水温", "溶解氧", "pH", "盐度", "风险", "记录日期", "备注"));
            for (WaterQualityRecord record : farmOverviewService.waterQualityRecords().stream().limit(10).toList()) {
                lines.add(csvLine(
                        record.recordCode(),
                        record.cageCode(),
                        record.inspector(),
                        record.waterTemperature(),
                        record.dissolvedOxygen(),
                        record.ph(),
                        record.salinity(),
                        record.riskLevel(),
                        record.recordedOn(),
                        record.remark()
                ));
            }
            lines.add("");
        }

        if (user.hasPermission(AppPermission.FEEDING_VIEW)) {
            lines.add("投喂建议");
            lines.add(csvLine("计划编号", "批次", "网箱", "饲料", "建议投喂量", "投喂窗口", "策略", "状态"));
            for (FeedingPlan plan : farmOverviewService.feedingPlans()) {
                lines.add(csvLine(
                        plan.planCode(),
                        plan.batchCode(),
                        plan.cageCode(),
                        plan.feedName(),
                        plan.recommendedAmount(),
                        plan.feedingWindow(),
                        plan.strategy(),
                        plan.status()
                ));
            }
            lines.add("");
        }

        if (user.hasPermission(AppPermission.DEVICE_VIEW)) {
            lines.add("设备资产");
            lines.add(csvLine("设备编号", "设备名称", "类型", "片区", "网箱", "状态", "最近通讯", "下次保养"));
            for (DeviceAsset device : farmOverviewService.devices()) {
                lines.add(csvLine(
                        device.deviceCode(),
                        device.deviceName(),
                        device.deviceType(),
                        device.areaName(),
                        device.cageCode(),
                        device.status(),
                        device.lastReadingAt(),
                        device.nextMaintenanceOn()
                ));
            }
            lines.add("");

            lines.add("最近遥测");
            lines.add(csvLine("记录编号", "设备编号", "设备名称", "指标", "值", "风险", "时间", "备注"));
            for (DeviceTelemetryRecord record : farmOverviewService.deviceTelemetryRecords().stream().limit(10).toList()) {
                lines.add(csvLine(
                        record.recordCode(),
                        record.deviceCode(),
                        record.deviceName(),
                        record.metricName(),
                        record.metricValue() + (record.unit().isBlank() ? "" : " " + record.unit()),
                        record.riskLevel(),
                        record.recordedAt(),
                        record.remark()
                ));
            }
            lines.add("");
        }

        if (user.hasPermission(AppPermission.MAINTENANCE_VIEW)) {
            lines.add("保养工单");
            lines.add(csvLine("工单编号", "设备编号", "标题", "优先级", "负责人", "计划日期", "状态", "备注"));
            for (MaintenanceWorkOrder order : farmOverviewService.maintenanceOrders()) {
                lines.add(csvLine(
                        order.orderCode(),
                        order.deviceCode(),
                        order.title(),
                        order.priority(),
                        order.assignee(),
                        order.plannedOn(),
                        order.status(),
                        order.remark()
                ));
            }
        }

        return String.join("\r\n", lines);
    }

    public String exportAuditCsv() {
        List<String> lines = new ArrayList<>();
        lines.add("操作审计报表");
        lines.add(csvLine("ID", "账号", "姓名", "角色", "动作", "请求方法", "请求路径", "结果", "状态码", "详情", "发生时间"));

        for (AuditLogEntry entry : auditLogService.recentLogs(200)) {
            lines.add(csvLine(
                    entry.id(),
                    entry.username(),
                    entry.displayName(),
                    entry.role(),
                    entry.action(),
                    entry.requestMethod(),
                    entry.requestPath(),
                    entry.result(),
                    entry.responseStatus(),
                    entry.detail(),
                    entry.happenedAt()
            ));
        }

        return String.join("\r\n", lines);
    }

    private String csvLine(Object... values) {
        return java.util.Arrays.stream(values)
                .map(value -> "\"" + String.valueOf(value == null ? "" : value).replace("\"", "\"\"") + "\"")
                .reduce((left, right) -> left + "," + right)
                .orElse("");
    }
}
