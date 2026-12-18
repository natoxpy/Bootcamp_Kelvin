package com.pluralsight.dealership.service;

import com.pluralsight.dealership.dto.VehicleRequest;
import com.pluralsight.dealership.dto.VehicleSearch;
import com.pluralsight.dealership.model.Vehicle;
import com.pluralsight.dealership.model.VehicleType;
import com.pluralsight.dealership.repository.LeaseContractRepository;
import com.pluralsight.dealership.repository.SalesContractRepository;
import com.pluralsight.dealership.repository.VehicleRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Searching the lot and adding, updating and removing vehicles. */
@Service
public class VehiclesService {
    private final VehicleRepository vehicles;
    private final SalesContractRepository salesContracts;
    private final LeaseContractRepository leaseContracts;

    public VehiclesService(
            VehicleRepository vehicles, SalesContractRepository salesContracts, LeaseContractRepository leaseContracts) {
        this.vehicles = vehicles;
        this.salesContracts = salesContracts;
        this.leaseContracts = leaseContracts;
    }

    /** Vehicles still on the lot that pass every filter given, cheapest first. */
    @Transactional(readOnly = true)
    public List<Vehicle> search(VehicleSearch search) {
        checkRange("price", search.minPrice(), search.maxPrice());
        checkRange("year", search.minYear(), search.maxYear());
        checkRange("miles", search.minMiles(), search.maxMiles());

        VehicleType type = null;
        if (search.type() != null && !search.type().isBlank()) {
            type = parseType(search.type());
        }

        return vehicles.findAll(matching(search, type), Sort.by("price", "vin"));
    }

    @Transactional(readOnly = true)
    public Vehicle get(String vin) {
        return vehicles.findById(vin).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "No vehicle has VIN " + vin));
    }

    @Transactional
    public Vehicle add(VehicleRequest request) {
        if (request.vin() == null || request.vin().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A VIN is required");
        }

        String vin = request.vin().trim();
        if (vehicles.existsById(vin)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A vehicle with VIN " + vin + " already exists");
        }

        Vehicle vehicle = new Vehicle(vin, 0, null, null, null, null, 0, null);
        apply(request, vehicle);
        return vehicles.save(vehicle);
    }

    @Transactional
    public Vehicle update(String vin, VehicleRequest request) {
        Vehicle vehicle = get(vin);
        apply(request, vehicle);
        return vehicles.save(vehicle);
    }

    /** Deletes a vehicle that no contract refers to; a sold or leased vehicle is kept for its contract. */
    @Transactional
    public void delete(String vin) {
        Vehicle vehicle = get(vin);

        if (salesContracts.existsByVehicleVin(vin) || leaseContracts.existsByVehicleVin(vin)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vehicle " + vin + " is on a contract");
        }

        vehicles.delete(vehicle);
    }

    /**
     * One query for any mix of filters: each filter that was given adds one condition, and the
     * conditions are ANDed. With no filters it lists the whole lot.
     */
    static Specification<Vehicle> matching(VehicleSearch search, VehicleType type) {
        return (root, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(cb.isFalse(root.get("sold")));

            if (search.minPrice() != null) {
                conditions.add(cb.greaterThanOrEqualTo(root.get("price"), search.minPrice()));
            }
            if (search.maxPrice() != null) {
                conditions.add(cb.lessThanOrEqualTo(root.get("price"), search.maxPrice()));
            }
            if (search.minYear() != null) {
                conditions.add(cb.greaterThanOrEqualTo(root.get("year"), search.minYear()));
            }
            if (search.maxYear() != null) {
                conditions.add(cb.lessThanOrEqualTo(root.get("year"), search.maxYear()));
            }
            if (search.minMiles() != null) {
                conditions.add(cb.greaterThanOrEqualTo(root.get("odometer"), search.minMiles()));
            }
            if (search.maxMiles() != null) {
                conditions.add(cb.lessThanOrEqualTo(root.get("odometer"), search.maxMiles()));
            }
            addTextMatch(conditions, cb, root.get("make"), search.make());
            addTextMatch(conditions, cb, root.get("model"), search.model());
            addTextMatch(conditions, cb, root.get("color"), search.color());
            if (type != null) {
                conditions.add(cb.equal(root.get("type"), type));
            }

            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }

    private static void addTextMatch(
            List<Predicate> conditions,
            jakarta.persistence.criteria.CriteriaBuilder cb,
            jakarta.persistence.criteria.Path<String> column,
            String wanted) {
        if (wanted != null && !wanted.isBlank()) {
            conditions.add(cb.equal(cb.lower(column), wanted.trim().toLowerCase(Locale.ROOT)));
        }
    }

    private static <T extends Comparable<T>> void checkRange(String name, T min, T max) {
        if (min != null && max != null && min.compareTo(max) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "min" + capitalize(name) + " is above max" + capitalize(name));
        }
    }

    private static String capitalize(String word) {
        return Character.toUpperCase(word.charAt(0)) + word.substring(1);
    }

    private static VehicleType parseType(String raw) {
        VehicleType type = VehicleType.fromString(raw);
        if (type == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Vehicle type \"" + raw + "\" is not car, truck, SUV or van");
        }
        return type;
    }

    private static void apply(VehicleRequest request, Vehicle vehicle) {
        vehicle.setYear(request.year());
        vehicle.setMake(request.make().trim());
        vehicle.setModel(request.model().trim());
        vehicle.setType(parseType(request.type()));
        vehicle.setColor(request.color().trim());
        vehicle.setOdometer(request.odometer());
        vehicle.setPrice(request.price().setScale(2, java.math.RoundingMode.HALF_UP));
        vehicle.setDealershipId(request.dealershipId());
    }
}
