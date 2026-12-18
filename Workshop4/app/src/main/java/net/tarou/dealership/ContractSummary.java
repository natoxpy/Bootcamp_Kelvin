package net.tarou.dealership;

import java.math.BigDecimal;

/** One line of the API's contract list ({@code GET /contracts}): a sale or a lease. */
public record ContractSummary(
        String type,
        long id,
        String contractDate,
        String customerName,
        String vin,
        int year,
        String make,
        String model,
        BigDecimal totalPrice,
        BigDecimal monthlyPayment) {
}
