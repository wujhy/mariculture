package com.mariculture.model;

import java.math.BigDecimal;

public record DashboardSummary(
        int activeCages,
        int pendingAlerts,
        BigDecimal survivalRate,
        BigDecimal feedConversionRate,
        int dueTasks,
        String farmName
) {
}
