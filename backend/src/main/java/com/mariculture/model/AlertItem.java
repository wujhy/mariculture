package com.mariculture.model;

public record AlertItem(
        String alertCode,
        String priority,
        String title,
        String status,
        String happenedAt
) {
}
