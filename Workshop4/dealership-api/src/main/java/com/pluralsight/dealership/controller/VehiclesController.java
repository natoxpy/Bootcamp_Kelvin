package com.pluralsight.dealership.controller;

import com.pluralsight.dealership.dto.VehicleRequest;
import com.pluralsight.dealership.dto.VehicleSearch;
import com.pluralsight.dealership.model.Vehicle;
import com.pluralsight.dealership.service.VehiclesService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code /vehicles}: search the lot with any of minPrice, maxPrice, make, model, minYear,
 * maxYear, color, minMiles, maxMiles and type; add, update and delete vehicles by VIN.
 */
@RestController
@RequestMapping("/vehicles")
public class VehiclesController {
    private final VehiclesService service;

    public VehiclesController(VehiclesService service) {
        this.service = service;
    }

    @GetMapping
    public List<Vehicle> search(VehicleSearch search) {
        return service.search(search);
    }

    @GetMapping("/{vin}")
    public Vehicle get(@PathVariable String vin) {
        return service.get(vin);
    }

    @PostMapping
    public ResponseEntity<Vehicle> add(@Valid @RequestBody VehicleRequest request) {
        Vehicle added = service.add(request);
        return ResponseEntity.created(URI.create("/vehicles/" + added.getVin())).body(added);
    }

    @PutMapping("/{vin}")
    public Vehicle update(@PathVariable String vin, @Valid @RequestBody VehicleRequest request) {
        return service.update(vin, request);
    }

    @DeleteMapping("/{vin}")
    public ResponseEntity<Void> delete(@PathVariable String vin) {
        service.delete(vin);
        return ResponseEntity.noContent().build();
    }
}
