package net.tarou.dealership;

import java.math.BigDecimal;

/** An optional extra on a sale, from the API's catalog ({@code GET /add-ons}). */
public record AddOn(String name, BigDecimal price) {
}
