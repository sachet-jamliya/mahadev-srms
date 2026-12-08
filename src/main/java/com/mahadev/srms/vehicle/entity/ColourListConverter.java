package com.mahadev.srms.vehicle.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Stores a model's colour names in one column, one per line, in the order staff entered them. */
@Converter
public class ColourListConverter implements AttributeConverter<List<String>, String> {

    @Override
    public String convertToDatabaseColumn(List<String> colours) {
        return colours == null || colours.isEmpty() ? null : String.join("\n", colours);
    }

    @Override
    public List<String> convertToEntityAttribute(String value) {
        if (value == null || value.isBlank()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.stream(value.split("\n")).map(String::trim).filter(s -> !s.isEmpty()).toList());
    }
}
