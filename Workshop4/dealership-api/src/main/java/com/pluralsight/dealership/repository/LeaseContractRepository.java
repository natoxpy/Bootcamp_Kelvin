package com.pluralsight.dealership.repository;

import com.pluralsight.dealership.model.LeaseContract;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeaseContractRepository extends JpaRepository<LeaseContract, Long> {
    boolean existsByVehicleVin(String vin);
}
