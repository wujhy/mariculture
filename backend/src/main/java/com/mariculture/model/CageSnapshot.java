package com.mariculture.model;

public record CageSnapshot(
        String cageCode,
        String speciesName,
        String status,
        String dissolvedOxygen,
        String ph,
        int stockCount,
        String operationState
) {
}
