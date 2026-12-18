package net.tarou.dealership;

import java.math.BigDecimal;

/** A lease as the API prices it. {@code id} is null on a quote, which is priced but not recorded. */
public record LeaseContract(
        Long id,
        String contractDate,
        String customerName,
        String customerEmail,
        Vehicle vehicle,
        BigDecimal expectedEndingValue,
        BigDecimal leaseFee,
        BigDecimal totalPrice,
        BigDecimal monthlyPayment) {
}
