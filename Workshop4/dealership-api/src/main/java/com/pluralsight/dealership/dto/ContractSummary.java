package com.pluralsight.dealership.dto;

import com.pluralsight.dealership.model.LeaseContract;
import com.pluralsight.dealership.model.SalesContract;
import com.pluralsight.dealership.model.Vehicle;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** One line of {@code GET /contracts}: a sale or a lease, in the same shape. */
public record ContractSummary(
        String type,
        long id,
        LocalDate contractDate,
        Instant recordedAt,
        String customerName,
        String vin,
        int year,
        String make,
        String model,
        BigDecimal totalPrice,
        BigDecimal monthlyPayment) {

    public static ContractSummary of(SalesContract sale) {
        return of("SALE", sale.getId(), sale.getContractDate(), sale.getRecordedAt(), sale.getCustomerName(), sale.getVehicle(),
                sale.getTotalPrice(), sale.getMonthlyPayment());
    }

    public static ContractSummary of(LeaseContract lease) {
        return of("LEASE", lease.getId(), lease.getContractDate(), lease.getRecordedAt(), lease.getCustomerName(), lease.getVehicle(),
                lease.getTotalPrice(), lease.getMonthlyPayment());
    }

    private static ContractSummary of(
            String type, long id, LocalDate date, Instant recordedAt, String customer, Vehicle vehicle, BigDecimal total, BigDecimal monthly) {
        return new ContractSummary(type, id, date, recordedAt, customer, vehicle.getVin(), vehicle.getYear(),
                vehicle.getMake(), vehicle.getModel(), total, monthly);
    }
}
