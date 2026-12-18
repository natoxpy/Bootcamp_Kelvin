package com.pluralsight.dealership.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.util.List;

/** Body of {@code POST /sales-contracts}. An empty date means today; add-ons are catalog names (see {@code GET /add-ons}). */
public record SalesContractRequest(
        @NotBlank String vin,
        LocalDate date,
        @NotBlank String customerName,
        @NotBlank @Email String customerEmail,
        boolean financed,
        List<String> addOns) {
}
