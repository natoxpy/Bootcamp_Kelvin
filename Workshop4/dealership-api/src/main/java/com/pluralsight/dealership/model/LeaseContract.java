package com.pluralsight.dealership.model;

import jakarta.persistence.Column;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** A lease. Like {@link SalesContract}, its amounts are stored as they were on the day it was written. */
@JsonPropertyOrder({"id", "contractDate", "recordedAt", "customerName", "customerEmail", "vehicle", "expectedEndingValue", "leaseFee", "totalPrice", "monthlyPayment"})
@Entity
@Table(name = "lease_contracts")
public class LeaseContract {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate contractDate;

    /** When the contract was written; orders contracts that share a date. */
    private Instant recordedAt;
    private String customerName;
    private String customerEmail;

    @ManyToOne(optional = false)
    @JoinColumn(name = "vin")
    private Vehicle vehicle;

    @Column(precision = 10, scale = 2)
    private BigDecimal expectedEndingValue;

    @Column(precision = 10, scale = 2)
    private BigDecimal leaseFee;

    @Column(precision = 10, scale = 2)
    private BigDecimal totalPrice;

    @Column(precision = 10, scale = 2)
    private BigDecimal monthlyPayment;

    protected LeaseContract() {
    }

    public LeaseContract(LocalDate contractDate, String customerName, String customerEmail, Vehicle vehicle) {
        this.contractDate = contractDate;
        this.customerName = customerName;
        this.customerEmail = customerEmail;
        this.vehicle = vehicle;
    }

    /** Stores the amounts {@link com.pluralsight.dealership.service.ContractPricing} worked out. */
    public void setAmounts(
            BigDecimal expectedEndingValue, BigDecimal leaseFee, BigDecimal totalPrice, BigDecimal monthlyPayment) {
        this.expectedEndingValue = expectedEndingValue;
        this.leaseFee = leaseFee;
        this.totalPrice = totalPrice;
        this.monthlyPayment = monthlyPayment;
    }

    @PrePersist
    void stampRecordedAt() {
        recordedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public LocalDate getContractDate() {
        return contractDate;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public BigDecimal getExpectedEndingValue() {
        return expectedEndingValue;
    }

    public BigDecimal getLeaseFee() {
        return leaseFee;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public BigDecimal getMonthlyPayment() {
        return monthlyPayment;
    }
}
