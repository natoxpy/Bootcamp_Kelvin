package com.pluralsight.dealership.controller;

import com.pluralsight.dealership.dto.SalesContractRequest;
import com.pluralsight.dealership.model.SalesContract;
import com.pluralsight.dealership.service.ContractsService;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/sales-contracts")
public class SalesContractsController {
    private final ContractsService service;

    public SalesContractsController(ContractsService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public SalesContract get(@PathVariable long id) {
        return service.getSale(id);
    }

    @PostMapping
    public ResponseEntity<SalesContract> add(@Valid @RequestBody SalesContractRequest request) {
        SalesContract contract = service.sell(request);
        return ResponseEntity.created(URI.create("/sales-contracts/" + contract.getId())).body(contract);
    }

    /** Prices the sale without recording it, so it can be shown before it is confirmed. */
    @PostMapping("/quote")
    public SalesContract quote(@Valid @RequestBody SalesContractRequest request) {
        return service.quoteSale(request);
    }
}
