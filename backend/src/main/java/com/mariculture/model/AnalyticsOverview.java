package com.mariculture.model;

import java.math.BigDecimal;

public record AnalyticsOverview(
        BigDecimal totalSalesAmount,
        BigDecimal averageUnitPrice,
        BigDecimal grossMarginRate,
        BigDecimal signedOrderRate,
        BigDecimal traceabilityCoverageRate,
        BigDecimal alertClosureRate,
        BigDecimal maintenanceCompletionRate
) {
}
