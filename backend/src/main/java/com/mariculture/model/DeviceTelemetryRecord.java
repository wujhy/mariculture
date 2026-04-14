package com.mariculture.model;

public record DeviceTelemetryRecord(
        String recordCode,
        String deviceCode,
        String deviceName,
        String deviceType,
        String cageCode,
        String metricCode,
        String metricName,
        String metricValue,
        String unit,
        String riskLevel,
        String remark,
        String recordedAt
) {
}
