package com.mariculture.model;

public record MobileTask(
        String taskCode,
        String title,
        String area,
        String deadline,
        String status
) {
}
