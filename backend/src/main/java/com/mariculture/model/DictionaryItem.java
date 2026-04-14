package com.mariculture.model;

public record DictionaryItem(
        String type,
        String code,
        String label,
        String description,
        Integer sortOrder
) {
}
