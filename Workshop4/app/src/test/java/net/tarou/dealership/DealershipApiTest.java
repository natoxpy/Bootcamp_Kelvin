package net.tarou.dealership;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The client against a small fake of the dealership API, which records what it was sent. */
class DealershipApiTest {
    private static final String CIVIC = """
            {"vin":"44901","year":2012,"make":"Honda","model":"Civic","type":"CAR","color":"Gray",
             "odometer":103221,"price":6995.00,"dealershipId":1,"sold":false}""";

    private HttpServer server;
    private DealershipApi api;

    /** "METHOD path?query" of every request, then its body when it had one. */
    private final List<String> received = new ArrayList<>();
    /** Path (without query) to status and body answered. */
    private final Map<String, Object[]> answers = new LinkedHashMap<>();

    @BeforeEach
    void startFakeApi() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String query = exchange.getRequestURI().getRawQuery();
            received.add(exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath()
                    + (query == null ? "" : "?" + query));

            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            if (!body.isEmpty()) {
                received.add(body);
            }

            Object[] answer = answers.getOrDefault(exchange.getRequestURI().getPath(), new Object[] {404,
                    "{\"status\":404,\"detail\":\"Nothing here\"}"});
            byte[] bytes = ((String) answer[1]).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders((int) answer[0], bytes.length == 0 ? -1 : bytes.length);
            if (bytes.length > 0) {
                exchange.getResponseBody().write(bytes);
            }
            exchange.close();
        });
        server.start();
        api = new DealershipApi(URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/"));
    }

    @AfterEach
    void stopFakeApi() {
        server.stop(0);
    }

    @Test
    void searchSendsOnlyTheFiltersGivenAndReadsTheVehicles() {
        answers.put("/vehicles", new Object[] {200, "[" + CIVIC + "]"});

        Map<String, Object> filters = new LinkedHashMap<>();
        filters.put("make", "Town & Country");
        filters.put("minPrice", new BigDecimal("2000"));
        filters.put("color", null);

        List<Vehicle> found = api.searchVehicles(filters);

        assertEquals("GET /vehicles?make=Town+%26+Country&minPrice=2000", received.get(0));
        assertEquals(1, found.size());
        assertEquals("44901", found.get(0).getVin());
        assertEquals(VehicleType.CAR, found.get(0).getType());
        assertEquals(0, new BigDecimal("6995.00").compareTo(found.get(0).getPrice()));
        assertFalse(found.get(0).isSold());
    }

    @Test
    void anUnknownVinIsEmptyNotAnError() {
        assertTrue(api.findVehicle("nope").isEmpty());
    }

    @Test
    void theApisExplanationBecomesTheErrorMessage() {
        answers.put("/vehicles", new Object[] {400,
                "{\"status\":400,\"detail\":\"price: must be greater than 0\"}"});

        ApiException problem = assertThrows(ApiException.class, () -> api.addVehicle(
                new Vehicle("X1", 2020, "Ford", "T", VehicleType.CAR, "Red", 1, new BigDecimal("-50")), 1L));

        assertEquals(400, problem.getStatus());
        assertEquals("price: must be greater than 0", problem.getMessage());
        assertEquals(
                "{\"vin\":\"X1\",\"year\":2020,\"make\":\"Ford\",\"model\":\"T\",\"type\":\"CAR\",\"color\":\"Red\","
                        + "\"odometer\":1,\"price\":-50,\"dealershipId\":1}",
                received.get(1));
    }

    @Test
    void aSaleQuoteSendsTheRequestAndReadsThePricedContract() {
        answers.put("/sales-contracts/quote", new Object[] {200, """
                {"id":null,"contractDate":"2026-12-18","customerName":"Dana Wyatt","customerEmail":"dana@example.com",
                 "vehicle":%s,"salesTax":349.75,"recordingFee":100.00,"processingFee":295.00,"totalPrice":7739.75,
                 "financed":true,"monthlyPayment":340.42,"addOns":[{"name":"Wheel locks","price":85.00}]}
                """.formatted(CIVIC)});

        SalesContract quote = api.quoteSale(new DealershipApi.SaleRequest(
                "44901", LocalDate.of(2026, 12, 18), "Dana Wyatt", "dana@example.com", true, List.of("Wheel locks")));

        assertEquals("POST /sales-contracts/quote", received.get(0));
        assertEquals(
                "{\"vin\":\"44901\",\"date\":\"2026-12-18\",\"customerName\":\"Dana Wyatt\","
                        + "\"customerEmail\":\"dana@example.com\",\"financed\":true,\"addOns\":[\"Wheel locks\"]}",
                received.get(1));
        assertNull(quote.id());
        assertEquals(0, new BigDecimal("340.42").compareTo(quote.monthlyPayment()));
        assertEquals("Wheel locks", quote.addOns().get(0).name());
        assertEquals("Civic", quote.vehicle().getModel());
    }

    @Test
    void contractsCanAskForOnlyTheLastFew() {
        answers.put("/contracts", new Object[] {200, """
                [{"type":"LEASE","id":1,"contractDate":"2026-12-18","customerName":"Zach Westly","vin":"10502",
                  "year":2024,"make":"Chevrolet","model":"Silverado","totalPrice":18237.15,"monthlyPayment":538.43}]
                """});

        List<ContractSummary> contracts = api.contracts(10);

        assertEquals("GET /contracts?last=10", received.get(0));
        assertEquals("LEASE", contracts.get(0).type());
    }

    @Test
    void deletingAnswersNothingAndIsFine() {
        answers.put("/vehicles/44901", new Object[] {204, ""});

        api.deleteVehicle("44901");

        assertEquals("DELETE /vehicles/44901", received.get(0));
    }

    @Test
    void anApiThatIsNotRunningIsReportedAsUnreachable() {
        server.stop(0);

        ApiException problem = assertThrows(ApiException.class, () -> api.getDealership());

        assertEquals(ApiException.UNREACHABLE, problem.getStatus());
        assertTrue(problem.getMessage().contains("cannot be reached"), problem.getMessage());
    }
}
