package com.mariculture.model;

public record MaintenanceWorkOrder(
        String orderCode,
        String deviceCode,
        String title,
        String priority,
        String assignee,
        String plannedOn,
        String status,
        String remark
) {
}
