package com.mariculture.model;

import java.time.LocalDate;

public record InspectionSubmission(
        String inspector,
        String cageCode,
        String waterTemperature,
        String dissolvedOxygen,
        String remark,
        LocalDate inspectedOn
) {
}
