package com.pluralsight.dealership.service;

import com.pluralsight.dealership.model.Dealership;
import com.pluralsight.dealership.repository.DealershipRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DealershipsService {
    private final DealershipRepository dealerships;

    public DealershipsService(DealershipRepository dealerships) {
        this.dealerships = dealerships;
    }

    @Transactional(readOnly = true)
    public List<Dealership> all() {
        return dealerships.findAll();
    }

    @Transactional(readOnly = true)
    public Dealership get(long id) {
        return dealerships.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "No dealership has ID " + id));
    }
}
