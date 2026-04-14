package com.mariculture.model;

public record FishRaftCage(
        String id,
        String cageCode,
        String label,
        int x,
        int y,
        int w,
        int h,
        String speciesName,
        String status,
        String operationState
) {
}
