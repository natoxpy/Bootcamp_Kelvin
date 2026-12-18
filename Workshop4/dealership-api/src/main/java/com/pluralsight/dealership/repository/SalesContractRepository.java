package com.pluralsight.dealership.repository;

import com.pluralsight.dealership.model.SalesContract;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalesContractRepository extends JpaRepository<SalesContract, Long> {
    boolean existsByVehicleVin(String vin);
}
