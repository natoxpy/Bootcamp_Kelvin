package net.tarou.dealership;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;

/**
 * Talks to the dealership API: every search, change and contract of the console goes through here.
 * Any refusal comes back as an {@link ApiException} carrying the API's explanation.
 */
public class DealershipApi {
    /** Where the API runs unless {@code DEALERSHIP_API_URL} says otherwise. */
    public static final String DEFAULT_URL = "http://localhost:8080";

    private final URI baseUrl;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper json = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public DealershipApi(URI baseUrl) {
        String url = baseUrl.toString();
        this.baseUrl = URI.create(url.endsWith("/") ? url.substring(0, url.length() - 1) : url);
    }

    /** The API at {@code DEALERSHIP_API_URL}, or at {@link #DEFAULT_URL}. */
    public static DealershipApi fromEnvironment() {
        String url = System.getenv("DEALERSHIP_API_URL");
        return new DealershipApi(URI.create(url == null || url.isBlank() ? DEFAULT_URL : url.trim()));
    }

    public URI getBaseUrl() {
        return baseUrl;
    }

    /** The first dealership the API knows. */
    public Dealership getDealership() {
        List<Dealership> dealerships = send("GET", "/dealerships", null, new TypeReference<List<Dealership>>() { });

        if (dealerships.isEmpty()) {
            throw new ApiException(404, "The API has no dealership");
        }

        return dealerships.get(0);
    }

    /**
     * Vehicles on the lot matching the filters, cheapest first. Keys are the API's query
     * parameters (minPrice, make, type, ...); null values are left out.
     */
    public List<Vehicle> searchVehicles(Map<String, ?> filters) {
        StringJoiner query = new StringJoiner("&", "?", "").setEmptyValue("");

        filters.forEach((name, value) -> {
            if (value != null) {
                query.add(name + "=" + URLEncoder.encode(String.valueOf(value), StandardCharsets.UTF_8));
            }
        });

        return send("GET", "/vehicles" + query, null, new TypeReference<List<Vehicle>>() { });
    }

    /** The vehicle with this VIN, sold or not; empty when there is none. */
    public Optional<Vehicle> findVehicle(String vin) {
        try {
            return Optional.of(send("GET", "/vehicles/" + encode(vin), null, new TypeReference<Vehicle>() { }));
        } catch (ApiException e) {
            if (e.getStatus() == 404) {
                return Optional.empty();
            }
            throw e;
        }
    }

    public Vehicle addVehicle(Vehicle vehicle, Long dealershipId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("vin", vehicle.getVin());
        body.put("year", vehicle.getYear());
        body.put("make", vehicle.getMake());
        body.put("model", vehicle.getModel());
        body.put("type", vehicle.getType() == null ? null : vehicle.getType().name());
        body.put("color", vehicle.getColor());
        body.put("odometer", vehicle.getOdometer());
        body.put("price", vehicle.getPrice());
        body.put("dealershipId", dealershipId);

        return send("POST", "/vehicles", body, new TypeReference<Vehicle>() { });
    }

    public void deleteVehicle(String vin) {
        send("DELETE", "/vehicles/" + encode(vin), null, null);
    }

    public List<AddOn> addOnCatalog() {
        return send("GET", "/add-ons", null, new TypeReference<List<AddOn>>() { });
    }

    /** Prices a sale without recording it. */
    public SalesContract quoteSale(SaleRequest sale) {
        return send("POST", "/sales-contracts/quote", sale.body(), new TypeReference<SalesContract>() { });
    }

    /** Records the sale and takes the vehicle off the lot. */
    public SalesContract recordSale(SaleRequest sale) {
        return send("POST", "/sales-contracts", sale.body(), new TypeReference<SalesContract>() { });
    }

    /** Prices a lease without recording it. */
    public LeaseContract quoteLease(LeaseRequest lease) {
        return send("POST", "/lease-contracts/quote", lease.body(), new TypeReference<LeaseContract>() { });
    }

    /** Records the lease and takes the vehicle off the lot. */
    public LeaseContract recordLease(LeaseRequest lease) {
        return send("POST", "/lease-contracts", lease.body(), new TypeReference<LeaseContract>() { });
    }

    /** Every contract, oldest first; with {@code last}, only that many of the most recent. */
    public List<ContractSummary> contracts(Integer last) {
        String path = last == null ? "/contracts" : "/contracts?last=" + last;
        return send("GET", path, null, new TypeReference<List<ContractSummary>>() { });
    }

    /** What a sale needs: the API prices everything else. */
    public record SaleRequest(
            String vin, LocalDate date, String customerName, String customerEmail, boolean financed,
            List<String> addOns) {

        Map<String, Object> body() {
            Map<String, Object> body = commonBody(vin, date, customerName, customerEmail);
            body.put("financed", financed);
            body.put("addOns", addOns);
            return body;
        }
    }

    /** What a lease needs: the API prices everything else. */
    public record LeaseRequest(String vin, LocalDate date, String customerName, String customerEmail) {

        Map<String, Object> body() {
            return commonBody(vin, date, customerName, customerEmail);
        }
    }

    private static Map<String, Object> commonBody(
            String vin, LocalDate date, String customerName, String customerEmail) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("vin", vin);
        body.put("date", date == null ? null : date.toString());
        body.put("customerName", customerName);
        body.put("customerEmail", customerEmail);
        return body;
    }

    private <T> T send(String method, String path, Object body, TypeReference<T> responseType) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json");

        try {
            if (body == null) {
                request.method(method, HttpRequest.BodyPublishers.noBody());
            } else {
                request.header("Content-Type", "application/json")
                        .method(method, HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
            }

            HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 400) {
                throw new ApiException(response.statusCode(), problemDetail(response));
            }

            return responseType == null ? null : json.readValue(response.body(), responseType);
        } catch (JsonProcessingException e) {
            throw new ApiException("The API at " + baseUrl + " sent an answer this app cannot read", e);
        } catch (IOException e) {
            throw new ApiException("The dealership API at " + baseUrl + " cannot be reached", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException("The request to " + baseUrl + " was interrupted", e);
        }
    }

    /** The "detail" of the API's error response, or the bare status when it has none. */
    private String problemDetail(HttpResponse<String> response) {
        try {
            JsonNode detail = json.readTree(response.body()).get("detail");
            if (detail != null && !detail.asText().isBlank()) {
                return detail.asText();
            }
        } catch (JsonProcessingException e) {
            // Not JSON: fall through to the status.
        }

        return "The API answered " + response.statusCode() + " to " + response.request().method() + " "
                + response.request().uri().getPath();
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
