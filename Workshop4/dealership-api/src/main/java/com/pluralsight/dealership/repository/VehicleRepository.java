package com.pluralsight.dealership.repository;

import com.pluralsight.dealership.model.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** Vehicles by VIN; {@link JpaSpecificationExecutor} lets the search build its query from whichever filters were given. */
public interface VehicleRepository extends JpaRepository<Vehicle, String>, JpaSpecificationExecutor<Vehicle> {
}
