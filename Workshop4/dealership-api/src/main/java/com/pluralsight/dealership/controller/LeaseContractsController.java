package com.pluralsight.dealership.controller;

import com.pluralsight.dealership.dto.LeaseContractRequest;
import com.pluralsight.dealership.model.LeaseContract;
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
@RequestMapping("/lease-contracts")
public class LeaseContractsController {
    private final ContractsService service;

    public LeaseContractsController(ContractsService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public LeaseContract get(@PathVariable long id) {
        return service.getLease(id);
    }

    @PostMapping
    public ResponseEntity<LeaseContract> add(@Valid @RequestBody LeaseContractRequest request) {
        LeaseContract contract = service.lease(request);
        return ResponseEntity.created(URI.create("/lease-contracts/" + contract.getId())).body(contract);
    }

    /** Prices the lease without recording it, so it can be shown before it is confirmed. */
    @PostMapping("/quote")
    public LeaseContract quote(@Valid @RequestBody LeaseContractRequest request) {
        return service.quoteLease(request);
    }
}
