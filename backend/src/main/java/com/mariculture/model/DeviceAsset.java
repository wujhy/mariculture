package com.mariculture.model;

public record DeviceAsset(
        String deviceCode,
        String deviceName,
        String deviceType,
        String areaName,
        String cageCode,
        String status,
        String lastReadingAt,
        String lastMaintenanceOn,
        String nextMaintenanceOn
) {
}
