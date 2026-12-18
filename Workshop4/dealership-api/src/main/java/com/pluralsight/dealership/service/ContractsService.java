package com.pluralsight.dealership.service;

import com.pluralsight.dealership.dto.ContractSummary;
import com.pluralsight.dealership.dto.LeaseContractRequest;
import com.pluralsight.dealership.dto.SalesContractRequest;
import com.pluralsight.dealership.model.AddOn;
import com.pluralsight.dealership.model.LeaseContract;
import com.pluralsight.dealership.model.SalesContract;
import com.pluralsight.dealership.model.Vehicle;
import com.pluralsight.dealership.repository.LeaseContractRepository;
import com.pluralsight.dealership.repository.SalesContractRepository;
import com.pluralsight.dealership.repository.VehicleRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Pricing, writing and reading sales and lease contracts. A quote prices a contract without
 * saving it; writing one also takes the vehicle off the lot in the same transaction, so a
 * vehicle can never end up on two contracts.
 */
@Service
public class ContractsService {
    private final VehicleRepository vehicles;
    private final SalesContractRepository salesContracts;
    private final LeaseContractRepository leaseContracts;
    private final Clock clock;

    public ContractsService(
            VehicleRepository vehicles,
            SalesContractRepository salesContracts,
            LeaseContractRepository leaseContracts,
            Clock clock) {
        this.vehicles = vehicles;
        this.salesContracts = salesContracts;
        this.leaseContracts = leaseContracts;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public SalesContract getSale(long id) {
        return salesContracts.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "No sales contract has ID " + id));
    }

    @Transactional(readOnly = true)
    public LeaseContract getLease(long id) {
        return leaseContracts.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "No lease contract has ID " + id));
    }

    /** Sales and leases together, by contract date then by when they were written; {@code last} keeps only the most recent ones. */
    @Transactional(readOnly = true)
    public List<ContractSummary> all(Integer last) {
        if (last != null && last < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "last cannot be negative");
        }

        List<ContractSummary> contracts = Stream.concat(
                        salesContracts.findAll().stream().map(ContractSummary::of),
                        leaseContracts.findAll().stream().map(ContractSummary::of))
                .sorted(Comparator.comparing(ContractSummary::contractDate)
                        .thenComparing(ContractSummary::recordedAt, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(ContractSummary::type)
                        .thenComparing(ContractSummary::id))
                .toList();

        if (last == null || last >= contracts.size()) {
            return contracts;
        }
        return contracts.subList(contracts.size() - last, contracts.size());
    }

    /** The sale as it would be written, without writing it. */
    @Transactional(readOnly = true)
    public SalesContract quoteSale(SalesContractRequest request) {
        return priceSale(request, onLot(request.vin()));
    }

    @Transactional
    public SalesContract sell(SalesContractRequest request) {
        Vehicle vehicle = onLot(request.vin());
        SalesContract contract = priceSale(request, vehicle);
        vehicle.setSold(true);
        return salesContracts.save(contract);
    }

    /** The lease as it would be written, without writing it. */
    @Transactional(readOnly = true)
    public LeaseContract quoteLease(LeaseContractRequest request) {
        return priceLease(request, onLot(request.vin()));
    }

    @Transactional
    public LeaseContract lease(LeaseContractRequest request) {
        Vehicle vehicle = onLot(request.vin());
        LeaseContract contract = priceLease(request, vehicle);
        vehicle.setSold(true);
        return leaseContracts.save(contract);
    }

    private SalesContract priceSale(SalesContractRequest request, Vehicle vehicle) {
        List<AddOn> addOns = addOns(request.addOns());
        BigDecimal addOnsTotal = addOns.stream().map(AddOn::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);

        SalesContract contract = new SalesContract(
                dateOrToday(request.date()),
                request.customerName().trim(),
                request.customerEmail().trim(),
                vehicle,
                request.financed(),
                addOns);

        ContractPricing.SaleAmounts amounts = ContractPricing.sale(vehicle.getPrice(), addOnsTotal, request.financed());
        contract.setAmounts(
                amounts.salesTax(),
                amounts.recordingFee(),
                amounts.processingFee(),
                amounts.totalPrice(),
                amounts.monthlyPayment());
        return contract;
    }

    private LeaseContract priceLease(LeaseContractRequest request, Vehicle vehicle) {
        LocalDate date = dateOrToday(request.date());

        if (!ContractPricing.canLease(vehicle.getYear(), date.getYear())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A " + vehicle.getYear() + " vehicle is more than " + ContractPricing.MAX_LEASE_AGE_YEARS
                            + " years old in " + date.getYear() + " and cannot be leased");
        }

        LeaseContract contract = new LeaseContract(
                date, request.customerName().trim(), request.customerEmail().trim(), vehicle);

        ContractPricing.LeaseAmounts amounts = ContractPricing.lease(vehicle.getPrice());
        contract.setAmounts(
                amounts.expectedEndingValue(), amounts.leaseFee(), amounts.totalPrice(), amounts.monthlyPayment());
        return contract;
    }

    /** Catalog add-ons by name, each at most once. */
    private static List<AddOn> addOns(List<String> names) {
        List<AddOn> chosen = new ArrayList<>();

        for (String name : names == null ? List.<String>of() : names) {
            AddOn addOn = AddOn.byName(name).orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "\"" + name + "\" is not an add-on"));

            if (!chosen.contains(addOn)) {
                chosen.add(addOn);
            }
        }

        return chosen;
    }

    private Vehicle onLot(String vin) {
        Vehicle vehicle = vehicles.findById(vin.trim()).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "No vehicle has VIN " + vin));

        if (vehicle.isSold()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vehicle " + vin + " is already sold or leased");
        }

        return vehicle;
    }

    private LocalDate dateOrToday(LocalDate date) {
        return date != null ? date : LocalDate.now(clock);
    }
}
