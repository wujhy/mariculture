package com.mariculture.model;

import java.util.List;

public record FishRaftLayout(
        int version,
        String updatedAt,
        List<FishRaft> rafts
) {
}
