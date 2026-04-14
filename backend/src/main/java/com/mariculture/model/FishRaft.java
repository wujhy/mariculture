package com.mariculture.model;

import java.util.List;

public record FishRaft(
        String id,
        String code,
        String name,
        String serialPrefix,
        int width,
        int height,
        String tone,
        List<FishRaftCage> cages
) {
}
