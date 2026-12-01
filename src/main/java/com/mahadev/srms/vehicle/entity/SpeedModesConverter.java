package com.mahadev.srms.vehicle.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

/** Stores the speed modes in one column as "ECONOMY,CITY,POWER" (always in enum order). */
@Converter
public class SpeedModesConverter implements AttributeConverter<Set<SpeedMode>, String> {

    @Override
    public String convertToDatabaseColumn(Set<SpeedMode> modes) {
        if (modes == null || modes.isEmpty()) {
            return null;
        }
        return EnumSet.copyOf(modes).stream().map(Enum::name).collect(Collectors.joining(","));
    }

    @Override
    public Set<SpeedMode> convertToEntityAttribute(String value) {
        if (value == null || value.isBlank()) {
            return EnumSet.noneOf(SpeedMode.class);
        }
        return Arrays.stream(value.split(",")).map(String::trim).map(SpeedMode::valueOf)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(SpeedMode.class)));
    }
}
