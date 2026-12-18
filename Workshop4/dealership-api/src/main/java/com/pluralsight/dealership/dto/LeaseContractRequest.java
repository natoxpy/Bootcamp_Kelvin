package com.pluralsight.dealership.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

/** Body of {@code POST /lease-contracts}. An empty date means today. */
public record LeaseContractRequest(
        @NotBlank String vin,
        LocalDate date,
        @NotBlank String customerName,
        @NotBlank @Email String customerEmail) {
}
