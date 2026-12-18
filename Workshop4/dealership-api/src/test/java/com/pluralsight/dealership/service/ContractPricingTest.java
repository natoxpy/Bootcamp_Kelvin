package com.pluralsight.dealership.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ContractPricingTest {

    @Test
    void cheapSalePaidInFullMatchesTheWorkbookExample() {
        ContractPricing.SaleAmounts sale = ContractPricing.sale(new BigDecimal("995.00"), BigDecimal.ZERO, false);

        assertEquals(new BigDecimal("49.75"), sale.salesTax());
        assertEquals(new BigDecimal("100.00"), sale.recordingFee());
        assertEquals(new BigDecimal("295.00"), sale.processingFee());
        assertEquals(new BigDecimal("1439.75"), sale.totalPrice());
        assertEquals(new BigDecimal("0.00"), sale.monthlyPayment());
    }

    @Test
    void tenThousandExactlyIsInTheUpperTier() {
        ContractPricing.SaleAmounts sale = ContractPricing.sale(new BigDecimal("10000.00"), BigDecimal.ZERO, true);

        assertEquals(new BigDecimal("495.00"), sale.processingFee());
        assertEquals(new BigDecimal("11095.00"), sale.totalPrice());
        // 11095.00 at 4.25% over 48 months
        assertEquals(new BigDecimal("251.76"), sale.monthlyPayment());
    }

    @Test
    void financingBelowTenThousandIsTwentyFourMonthsAtFivePointTwoFive() {
        ContractPricing.SaleAmounts sale = ContractPricing.sale(new BigDecimal("995.00"), BigDecimal.ZERO, true);

        // 1439.75 at 5.25% over 24 months
        assertEquals(new BigDecimal("63.33"), sale.monthlyPayment());
    }

    @Test
    void leaseMatchesTheWorkbookExample() {
        ContractPricing.LeaseAmounts lease = ContractPricing.lease(new BigDecimal("31995.00"));

        assertEquals(new BigDecimal("15997.50"), lease.expectedEndingValue());
        assertEquals(new BigDecimal("2239.65"), lease.leaseFee());
        assertEquals(new BigDecimal("18237.15"), lease.totalPrice());
        assertEquals(new BigDecimal("538.43"), lease.monthlyPayment());
    }

    @Test
    void onlyVehiclesUpToThreeModelYearsOldCanBeLeased() {
        assertTrue(ContractPricing.canLease(2023, 2026));
        assertTrue(ContractPricing.canLease(2027, 2026));
        assertFalse(ContractPricing.canLease(2022, 2026));
    }
}
