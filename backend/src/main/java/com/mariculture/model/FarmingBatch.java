package com.mariculture.model;

public record FarmingBatch(
        String batchCode,
        String speciesName,
        String cageCode,
        String seededOn,
        String targetHarvestOn,
        String feedBrand,
        String status
) {
}
