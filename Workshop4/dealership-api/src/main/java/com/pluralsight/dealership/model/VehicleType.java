package com.pluralsight.dealership.model;

import java.util.Locale;

/** The four kinds of vehicle the dealership sells. */
public enum VehicleType {
    CAR,
    TRUCK,
    SUV,
    VAN;

    /** Maps loose spellings ("suv", "pickup", "minivan") to a type, or null when nothing matches. */
    public static VehicleType fromString(String value) {
        if (value == null) {
            return null;
        }

        return switch (value.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "")) {
            case "car", "auto", "automobile" -> CAR;
            case "truck", "pickup" -> TRUCK;
            case "suv", "sportutility" -> SUV;
            case "van", "minivan" -> VAN;
            default -> null;
        };
    }
}
