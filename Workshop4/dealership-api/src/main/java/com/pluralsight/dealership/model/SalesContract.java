package com.pluralsight.dealership.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.FetchType;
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
import java.util.ArrayList;
import java.util.List;

/**
 * A sale. The money columns are worked out once, when the contract is written (see
 * {@link com.pluralsight.dealership.service.ContractPricing}), and stored, so a later change of
 * the pricing rules never rewrites an old contract.
 */
@JsonPropertyOrder({"id", "contractDate", "recordedAt", "customerName", "customerEmail", "vehicle", "salesTax", "recordingFee", "processingFee", "totalPrice", "financed", "monthlyPayment", "addOns"})
@Entity
@Table(name = "sales_contracts")
public class SalesContract {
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
    private BigDecimal salesTax;

    @Column(precision = 10, scale = 2)
    private BigDecimal recordingFee;

    @Column(precision = 10, scale = 2)
    private BigDecimal processingFee;

    @Column(precision = 10, scale = 2)
    private BigDecimal totalPrice;

    private boolean financed;

    @Column(precision = 10, scale = 2)
    private BigDecimal monthlyPayment;

    // Eager: contracts are turned into JSON after the transaction has closed.
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "sales_contract_add_ons", joinColumns = @JoinColumn(name = "sales_contract_id"))
    private List<AddOn> addOns = new ArrayList<>();

    protected SalesContract() {
    }

    public SalesContract(
            LocalDate contractDate,
            String customerName,
            String customerEmail,
            Vehicle vehicle,
            boolean financed,
            List<AddOn> addOns) {
        this.contractDate = contractDate;
        this.customerName = customerName;
        this.customerEmail = customerEmail;
        this.vehicle = vehicle;
        this.financed = financed;
        this.addOns = new ArrayList<>(addOns);
    }

    /** Stores the amounts {@link com.pluralsight.dealership.service.ContractPricing} worked out. */
    public void setAmounts(
            BigDecimal salesTax,
            BigDecimal recordingFee,
            BigDecimal processingFee,
            BigDecimal totalPrice,
            BigDecimal monthlyPayment) {
        this.salesTax = salesTax;
        this.recordingFee = recordingFee;
        this.processingFee = processingFee;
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

    public BigDecimal getSalesTax() {
        return salesTax;
    }

    public BigDecimal getRecordingFee() {
        return recordingFee;
    }

    public BigDecimal getProcessingFee() {
        return processingFee;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public boolean isFinanced() {
        return financed;
    }

    public BigDecimal getMonthlyPayment() {
        return monthlyPayment;
    }

    public List<AddOn> getAddOns() {
        return addOns;
    }
}
