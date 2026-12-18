package com.pluralsight.dealership.controller;

import com.pluralsight.dealership.dto.ContractSummary;
import com.pluralsight.dealership.model.AddOn;
import com.pluralsight.dealership.service.ContractsService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Every contract, sales and leases together, and the add-on catalog for sales. */
@RestController
public class ContractsController {
    private final ContractsService service;

    public ContractsController(ContractsService service) {
        this.service = service;
    }

    /** {@code GET /contracts} lists all of them, oldest first; {@code ?last=10} only the ten most recent. */
    @GetMapping("/contracts")
    public List<ContractSummary> all(@RequestParam(required = false) Integer last) {
        return service.all(last);
    }

    @GetMapping("/add-ons")
    public List<AddOn> addOns() {
        return AddOn.catalog();
    }
}
