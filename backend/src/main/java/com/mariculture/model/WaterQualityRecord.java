package com.mariculture.model;

import java.time.LocalDate;

public record WaterQualityRecord(
        String recordCode,
        String cageCode,
        String inspector,
        String waterTemperature,
        String dissolvedOxygen,
        String ph,
        String salinity,
        String riskLevel,
        String remark,
        LocalDate recordedOn
) {
}
