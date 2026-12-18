package com.pluralsight.dealership.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * An optional extra on a sale. The catalog is fixed in code; a contract stores the name and the
 * price it was sold at, so a later price change never rewrites an old contract.
 */
@Embeddable
public class AddOn {
    private static final List<AddOn> CATALOG = List.of(
            new AddOn("Nitrogen tires", new BigDecimal("220.00")),
            new AddOn("All-season floor mats", new BigDecimal("120.00")),
            new AddOn("Cargo tray", new BigDecimal("150.00")),
            new AddOn("Window tinting", new BigDecimal("175.00")),
            new AddOn("Splash guards", new BigDecimal("95.00")),
            new AddOn("Wheel locks", new BigDecimal("85.00")));

    private String name;

    @Column(precision = 10, scale = 2)
    private BigDecimal price;

    protected AddOn() {
    }

    public AddOn(String name, BigDecimal price) {
        this.name = name;
        this.price = price;
    }

    public static List<AddOn> catalog() {
        return CATALOG;
    }

    /** The catalog entry with this name, ignoring case and surrounding spaces. */
    public static Optional<AddOn> byName(String name) {
        return CATALOG.stream().filter(addOn -> addOn.name.equalsIgnoreCase(name.trim())).findFirst();
    }

    public String getName() {
        return name;
    }

    public BigDecimal getPrice() {
        return price;
    }
}
