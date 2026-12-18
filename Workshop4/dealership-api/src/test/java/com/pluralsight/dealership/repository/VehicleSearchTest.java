package com.pluralsight.dealership.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.pluralsight.dealership.dto.VehicleSearch;
import com.pluralsight.dealership.model.Vehicle;
import com.pluralsight.dealership.model.VehicleType;
import com.pluralsight.dealership.service.VehiclesService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

/** The search query against a real (H2) database: repository and service together. */
@DataJpaTest
@Import(VehiclesService.class)
class VehicleSearchTest {
    @Autowired
    private VehicleRepository vehicles;

    @Autowired
    private VehiclesService service;

    @BeforeEach
    void stockTheLot() {
        vehicles.save(vehicle("1", 1993, "Ford", "Explorer", VehicleType.SUV, "Red", 525123, "995.00"));
        vehicles.save(vehicle("2", 2001, "Ford", "Ranger", VehicleType.TRUCK, "Yellow", 172544, "1995.00"));
        vehicles.save(vehicle("3", 2012, "Honda", "Civic", VehicleType.CAR, "Gray", 103221, "6995.00"));
        vehicles.save(vehicle("4", 2015, "Chrysler", "Town & Country", VehicleType.VAN, "Gray", 97650, "12300.00"));

        Vehicle sold = vehicle("5", 2014, "Ford", "Focus", VehicleType.CAR, "Red", 80000, "5000.00");
        sold.setSold(true);
        vehicles.save(sold);
    }

    @Test
    void noFiltersListsTheWholeLotCheapestFirstWithoutSoldVehicles() {
        assertThat(vins(search(new VehicleSearch(null, null, null, null, null, null, null, null, null, null))))
                .containsExactly("1", "2", "3", "4");
    }

    @Test
    void rangesIncludeBothEnds() {
        List<Vehicle> found = search(new VehicleSearch(
                new BigDecimal("1995"), new BigDecimal("6995"), null, null, null, null, null, null, null, null));

        assertThat(vins(found)).containsExactly("2", "3");
    }

    @Test
    void textFiltersIgnoreCaseAndSpaces() {
        List<Vehicle> found = search(new VehicleSearch(
                null, null, " ford ", "RANGER", null, null, null, null, null, null));

        assertThat(vins(found)).containsExactly("2");
    }

    @Test
    void filtersCombine() {
        List<Vehicle> found = search(new VehicleSearch(
                null, null, null, null, 2010, null, "gray", null, 100000, "minivan"));

        assertThat(vins(found)).containsExactly("4");
    }

    private List<Vehicle> search(VehicleSearch search) {
        return service.search(search);
    }

    private static List<String> vins(List<Vehicle> found) {
        return found.stream().map(Vehicle::getVin).toList();
    }

    private static Vehicle vehicle(
            String vin, int year, String make, String model, VehicleType type, String color, int miles, String price) {
        return new Vehicle(vin, year, make, model, type, color, miles, new BigDecimal(price));
    }
}
