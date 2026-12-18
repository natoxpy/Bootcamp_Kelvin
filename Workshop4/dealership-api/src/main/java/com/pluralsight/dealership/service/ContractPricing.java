package com.pluralsight.dealership.service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * The dealership's pricing rules for sales and leases.
 * Every amount is rounded to cents (half-up) as soon as it is worked out.
 */
public final class ContractPricing {
    static final BigDecimal SALES_TAX_RATE = new BigDecimal("0.05");
    static final BigDecimal RECORDING_FEE = new BigDecimal("100.00");
    static final BigDecimal LOW_PROCESSING_FEE = new BigDecimal("295.00");
    static final BigDecimal HIGH_PROCESSING_FEE = new BigDecimal("495.00");
    /** Vehicle price from which the higher processing fee and the longer loan apply. */
    static final BigDecimal PRICE_TIER = new BigDecimal("10000");

    static final BigDecimal LOW_PRICE_LOAN_RATE = new BigDecimal("5.25");
    static final int LOW_PRICE_LOAN_MONTHS = 24;
    static final BigDecimal HIGH_PRICE_LOAN_RATE = new BigDecimal("4.25");
    static final int HIGH_PRICE_LOAN_MONTHS = 48;

    static final BigDecimal EXPECTED_ENDING_VALUE_RATE = new BigDecimal("0.50");
    static final BigDecimal LEASE_FEE_RATE = new BigDecimal("0.07");
    static final BigDecimal LEASE_RATE = new BigDecimal("4.0");
    static final int LEASE_MONTHS = 36;
    static final int MAX_LEASE_AGE_YEARS = 3;

    public record SaleAmounts(
            BigDecimal salesTax,
            BigDecimal recordingFee,
            BigDecimal processingFee,
            BigDecimal totalPrice,
            BigDecimal monthlyPayment) {
    }

    public record LeaseAmounts(
            BigDecimal expectedEndingValue, BigDecimal leaseFee, BigDecimal totalPrice, BigDecimal monthlyPayment) {
    }

    private ContractPricing() {
    }

    /**
     * Vehicle price and add-ons + 5% sales tax on both + $100 recording fee + a processing fee
     * ($295 under $10,000, $495 from $10,000). Financing turns the total into a loan: 4.25% over
     * 48 months from $10,000, 5.25% over 24 months below. Both tiers key off the vehicle price alone.
     */
    public static SaleAmounts sale(BigDecimal vehiclePrice, BigDecimal addOnsTotal, boolean financed) {
        boolean upperTier = vehiclePrice.compareTo(PRICE_TIER) >= 0;

        BigDecimal taxable = vehiclePrice.add(addOnsTotal);
        BigDecimal salesTax = percentOf(taxable, SALES_TAX_RATE);
        BigDecimal processingFee = upperTier ? HIGH_PROCESSING_FEE : LOW_PROCESSING_FEE;
        BigDecimal total = taxable.add(salesTax).add(RECORDING_FEE).add(processingFee);

        BigDecimal monthly = !financed
                ? new BigDecimal("0.00")
                : upperTier
                        ? monthlyPayment(total, HIGH_PRICE_LOAN_RATE, HIGH_PRICE_LOAN_MONTHS)
                        : monthlyPayment(total, LOW_PRICE_LOAN_RATE, LOW_PRICE_LOAN_MONTHS);

        return new SaleAmounts(salesTax, RECORDING_FEE, processingFee, total.setScale(2, RoundingMode.HALF_UP), monthly);
    }

    /**
     * The customer hands the vehicle back at 50% of its price and pays a 7% lease fee; the
     * difference plus the fee is financed at 4.0% over 36 months.
     */
    public static LeaseAmounts lease(BigDecimal vehiclePrice) {
        BigDecimal endingValue = percentOf(vehiclePrice, EXPECTED_ENDING_VALUE_RATE);
        BigDecimal leaseFee = percentOf(vehiclePrice, LEASE_FEE_RATE);
        BigDecimal financed = vehiclePrice.subtract(endingValue).add(leaseFee);

        return new LeaseAmounts(
                endingValue,
                leaseFee,
                endingValue.add(leaseFee),
                monthlyPayment(financed, LEASE_RATE, LEASE_MONTHS));
    }

    /** A vehicle can be leased in its model year and the three years after. */
    public static boolean canLease(int modelYear, int contractYear) {
        return contractYear - modelYear <= MAX_LEASE_AGE_YEARS;
    }

    /**
     * Fixed monthly payment that pays {@code principal} off exactly after {@code months} payments
     * at {@code annualRatePercent} a year, compounded monthly.
     */
    static BigDecimal monthlyPayment(BigDecimal principal, BigDecimal annualRatePercent, int months) {
        if (principal.signum() <= 0) {
            return new BigDecimal("0.00");
        }

        BigDecimal monthlyRate = annualRatePercent.divide(BigDecimal.valueOf(1200), MathContext.DECIMAL128);
        BigDecimal growth = BigDecimal.ONE.add(monthlyRate).pow(months);
        BigDecimal factor = monthlyRate.multiply(growth)
                .divide(growth.subtract(BigDecimal.ONE), MathContext.DECIMAL128);

        return principal.multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal percentOf(BigDecimal amount, BigDecimal rate) {
        return amount.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }
}
