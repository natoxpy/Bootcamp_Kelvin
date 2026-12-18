package com.pluralsight.dealership.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Body of {@code POST /vehicles} and {@code PUT /vehicles/{vin}}. The VIN is required when adding
 * and ignored when updating (the path names the vehicle). {@code type} takes loose spellings such
 * as "suv" or "pickup".
 */
public record VehicleRequest(
        @Size(max = 17) @Pattern(regexp = "[A-Za-z0-9]*", message = "must be letters and digits") String vin,
        @NotNull @Min(1886) @Max(2100) Integer year,
        @NotBlank @Size(max = 50) String make,
        @NotBlank @Size(max = 50) String model,
        @NotBlank String type,
        @NotBlank @Size(max = 30) String color,
        @NotNull @PositiveOrZero Integer odometer,
        @NotNull @Positive @Max(99_999_999) BigDecimal price,
        Long dealershipId) {
}
