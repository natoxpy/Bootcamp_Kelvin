package com.pluralsight.dealership.controller;

import com.pluralsight.dealership.model.Dealership;
import com.pluralsight.dealership.service.DealershipsService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dealerships")
public class DealershipsController {
    private final DealershipsService service;

    public DealershipsController(DealershipsService service) {
        this.service = service;
    }

    @GetMapping
    public List<Dealership> all() {
        return service.all();
    }

    @GetMapping("/{id}")
    public Dealership get(@PathVariable long id) {
        return service.get(id);
    }
}
