package com.mariculture.model;

public record SpeciesProfile(
        String code,
        String name,
        String scientificName,
        Integer growthCycleDays,
        String suitableTemperature,
        String suitableSalinity,
        String commonDiseases
) {
}
