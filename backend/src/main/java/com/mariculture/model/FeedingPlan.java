package com.mariculture.model;

public record FeedingPlan(
        String planCode,
        String batchCode,
        String cageCode,
        String feedName,
        String recommendedAmount,
        String feedingWindow,
        String strategy,
        String status
) {
}
