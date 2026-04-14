package com.mariculture.model;

import java.math.BigDecimal;

public record SalesOrder(
        String orderCode,
        String traceCode,
        String batchCode,
        String speciesName,
        String customerName,
        BigDecimal quantityKg,
        BigDecimal totalAmount,
        BigDecimal unitPrice,
        String qualityGrade,
        String coldChainStatus,
        String status,
        String shippedOn
) {
}
