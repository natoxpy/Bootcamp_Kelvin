package net.tarou.dealership;

import java.math.BigDecimal;
import java.util.List;

/**
 * A sale as the API prices it. {@code id} is null on a quote, which is priced but not recorded.
 * All the amounts are worked out by the API; the console only shows them.
 */
public record SalesContract(
        Long id,
        String contractDate,
        String customerName,
        String customerEmail,
        Vehicle vehicle,
        BigDecimal salesTax,
        BigDecimal recordingFee,
        BigDecimal processingFee,
        BigDecimal totalPrice,
        boolean financed,
        BigDecimal monthlyPayment,
        List<AddOn> addOns) {
}
