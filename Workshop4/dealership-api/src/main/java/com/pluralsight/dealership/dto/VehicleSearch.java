package com.pluralsight.dealership.dto;

import java.math.BigDecimal;

/**
 * The optional filters of {@code GET /vehicles}, bound from the query string. A null field does
 * not filter. Ranges include both ends; text compares ignore case and surrounding spaces.
 */
public record VehicleSearch(
        BigDecimal minPrice,
        BigDecimal maxPrice,
        String make,
        String model,
        Integer minYear,
        Integer maxYear,
        String color,
        Integer minMiles,
        Integer maxMiles,
        String type) {
}
