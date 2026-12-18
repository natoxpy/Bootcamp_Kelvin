package net.tarou.dealership;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;
import java.util.function.Supplier;

/**
 * The menu, prompts and listings the sales manager works through. Every search, change and
 * contract goes to the dealership API, which keeps the lot and prices the contracts; this class
 * only asks the questions and shows the answers.
 */
public class UserInterface {
    private static final int PRICE_RANGE = 1;
    private static final int MAKE_MODEL = 2;
    private static final int YEAR_RANGE = 3;
    private static final int COLOR = 4;
    private static final int MILEAGE_RANGE = 5;
    private static final int TYPE = 6;
    private static final int ALL_VEHICLES = 7;
    private static final int ADD_VEHICLE = 8;
    private static final int REMOVE_VEHICLE = 9;
    private static final int SELL_OR_LEASE = 10;
    private static final int ADMIN = 11;
    private static final int QUIT = 99;

    private final DealershipApi api;
    private final Scanner keyboard;
    private Dealership dealership;

    public UserInterface(DealershipApi api, Scanner keyboard) {
        this.api = api;
        this.keyboard = keyboard;
    }

    public void display() {
        if (!init()) {
            return;
        }

        boolean running = true;
        while (running) {
            displayMenu();

            int command = readCommand();
            if (command == QUIT) {
                running = false;
                continue;
            }

            processUserRequest(command);
        }

        System.out.println();
        System.out.println("Goodbye.");
    }

    /** Fetches the dealership; false when the API cannot be reached, which ends the session. */
    private boolean init() {
        dealership = call(api::getDealership);

        if (dealership == null) {
            System.out.println("Start the dealership API, or point DEALERSHIP_API_URL at it, and run this again.");
            return false;
        }

        System.out.println("Connected to " + dealership.getName() + " at " + api.getBaseUrl());
        return true;
    }

    private void displayMenu() {
        System.out.println();
        System.out.println("=== " + (dealership.getName().isBlank() ? "Dealership" : dealership.getName()) + " ===");
        System.out.println("1 - Find vehicles within a price range");
        System.out.println("2 - Find vehicles by make / model");
        System.out.println("3 - Find vehicles by year range");
        System.out.println("4 - Find vehicles by color");
        System.out.println("5 - Find vehicles by mileage range");
        System.out.println("6 - Find vehicles by type (car, truck, SUV, van)");
        System.out.println("7 - List ALL vehicles");
        System.out.println("8 - Add a vehicle");
        System.out.println("9 - Remove a vehicle");
        System.out.println("10 - Sell / lease a vehicle");
        System.out.println("11 - Admin (password required)");
        System.out.println("99 - Quit");
        System.out.print("Choose an option: ");
    }

    private int readCommand() {
        String entry = readLine();

        if (entry == null) {
            System.out.println();
            System.out.println("No more input, ending the session.");
            return QUIT;
        }

        try {
            return Integer.parseInt(entry);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void processUserRequest(int command) {
        switch (command) {
            case PRICE_RANGE -> processGetVehiclesInPriceRangeRequest();
            case MAKE_MODEL -> processGetVehiclesByMakeModelRequest();
            case YEAR_RANGE -> processGetVehiclesByYearRequest();
            case COLOR -> processGetVehiclesByColorRequest();
            case MILEAGE_RANGE -> processGetVehiclesInMileageRangeRequest();
            case TYPE -> processGetVehiclesByTypeRequest();
            case ALL_VEHICLES -> processGetAllVehiclesRequest();
            case ADD_VEHICLE -> processAddVehicleRequest();
            case REMOVE_VEHICLE -> processRemoveVehicleRequest();
            case SELL_OR_LEASE -> processSellOrLeaseRequest();
            case ADMIN -> processAdminRequest();
            default -> System.out.println("That is not a menu option. Pick a number from 1 to 11, or 99 to quit.");
        }
    }

    private void displayVehicles(List<Vehicle> vehicles) {
        if (vehicles == null) {
            return;
        }

        if (vehicles.isEmpty()) {
            System.out.println("No vehicles match.");
            return;
        }

        System.out.println();
        System.out.printf(
                "%-8s %-5s %-12s %-16s %-6s %-8s %10s %12s%n",
                "VIN", "YEAR", "MAKE", "MODEL", "TYPE", "COLOR", "ODOMETER", "PRICE");

        for (Vehicle vehicle : vehicles) {
            System.out.printf(
                    "%-8s %-5d %-12s %-16s %-6s %-8s %10d %12s%n",
                    vehicle.getVin(),
                    vehicle.getYear(),
                    vehicle.getMake(),
                    vehicle.getModel(),
                    vehicle.getType(),
                    vehicle.getColor(),
                    vehicle.getOdometer(),
                    vehicle.getPrice().toPlainString());
        }

        System.out.println();
        System.out.println(vehicles.size() + " vehicle(s).");
    }

    /** One search on the API; the filter names are its query parameters. */
    private void search(Map<String, ?> filters) {
        displayVehicles(call(() -> api.searchVehicles(filters)));
    }

    private void processGetAllVehiclesRequest() {
        search(Map.of());
    }

    private void processGetVehiclesInPriceRangeRequest() {
        BigDecimal lowest = readPrice("Lowest price to include (for example 2000): ");
        if (lowest == null) {
            return;
        }

        BigDecimal highest = readPrice("Highest price to include (for example 15000): ");
        if (highest == null) {
            return;
        }

        if (lowest.compareTo(highest) > 0) {
            BigDecimal swap = lowest;
            lowest = highest;
            highest = swap;
            System.out.println("Using " + lowest + " to " + highest + ".");
        }

        System.out.println();
        System.out.println("Vehicles priced from " + lowest + " to " + highest + ":");
        search(Map.of("minPrice", lowest, "maxPrice", highest));
    }

    private void processGetVehiclesByMakeModelRequest() {
        String make = readLine("Make (for example Ford): ");
        if (make == null) {
            return;
        }

        String model = readLine("Model (for example Ranger): ");
        if (model == null) {
            return;
        }

        if (make.isEmpty() || model.isEmpty()) {
            System.out.println("Make and model are both needed. Search cancelled.");
            return;
        }

        System.out.println();
        System.out.println("Vehicles matching " + make + " " + model + ":");
        search(Map.of("make", make, "model", model));
    }

    private void processGetVehiclesByYearRequest() {
        Integer oldest = readInteger("First model year to include (for example 2000): ");
        if (oldest == null) {
            return;
        }

        Integer newest = readInteger("Last model year to include (for example 2015): ");
        if (newest == null) {
            return;
        }

        int lowestYear = Math.min(oldest, newest);
        int highestYear = Math.max(oldest, newest);
        if (oldest > newest) {
            System.out.println("Using " + lowestYear + " to " + highestYear + ".");
        }

        System.out.println();
        System.out.println("Vehicles from model years " + lowestYear + " to " + highestYear + ":");
        search(Map.of("minYear", lowestYear, "maxYear", highestYear));
    }

    private void processGetVehiclesByColorRequest() {
        String color = readLine("Color (for example Red): ");
        if (color == null) {
            return;
        }

        if (color.isEmpty()) {
            System.out.println("A color is needed. Search cancelled.");
            return;
        }

        System.out.println();
        System.out.println("Vehicles colored " + color + ":");
        search(Map.of("color", color));
    }

    private void processGetVehiclesInMileageRangeRequest() {
        Integer fewestMiles = readInteger("Lowest mileage to include (for example 10000): ");
        if (fewestMiles == null) {
            return;
        }

        Integer mostMiles = readInteger("Highest mileage to include (for example 150000): ");
        if (mostMiles == null) {
            return;
        }

        int lowestMileage = Math.min(fewestMiles, mostMiles);
        int highestMileage = Math.max(fewestMiles, mostMiles);
        if (fewestMiles > mostMiles) {
            System.out.println("Using " + lowestMileage + " to " + highestMileage + " miles.");
        }

        System.out.println();
        System.out.println("Vehicles with " + lowestMileage + " to " + highestMileage + " miles:");
        search(Map.of("minMiles", lowestMileage, "maxMiles", highestMileage));
    }

    private void processGetVehiclesByTypeRequest() {
        VehicleType type = readVehicleType("Vehicle type (car, truck, SUV or van): ");
        if (type == null) {
            return;
        }

        System.out.println();
        System.out.println("Vehicles of type " + type.name() + ":");
        search(Map.of("type", type.name()));
    }

    private void processAddVehicleRequest() {
        System.out.println();
        System.out.println("Add a vehicle. Leave the VIN empty to cancel.");

        String vin = readLine("VIN: ");
        if (vin == null || vin.isEmpty()) {
            System.out.println("A VIN is needed. Vehicle not added.");
            return;
        }

        Optional<Vehicle> existing = call(() -> api.findVehicle(vin));
        if (existing == null) {
            return;
        }
        if (existing.isPresent()) {
            System.out.println("A vehicle with VIN " + vin + " already exists. Vehicle not added.");
            return;
        }

        Integer year = readInteger("Model year (for example 2015): ");
        if (year == null) {
            System.out.println("Vehicle not added.");
            return;
        }

        String make = readLine("Make (for example Ford): ");
        String model = readLine("Model (for example Ranger): ");
        if (make == null || model == null || make.isEmpty() || model.isEmpty()) {
            System.out.println("Make and model are both needed. Vehicle not added.");
            return;
        }

        VehicleType type = readVehicleType("Type (car, truck, SUV or van): ");
        if (type == null) {
            System.out.println("Vehicle not added.");
            return;
        }

        String color = readLine("Color (for example Red): ");
        if (color == null || color.isEmpty()) {
            System.out.println("A color is needed. Vehicle not added.");
            return;
        }

        Integer odometer = readInteger("Odometer reading in miles (for example 87500): ");
        if (odometer == null) {
            System.out.println("Vehicle not added.");
            return;
        }

        BigDecimal price = readPrice("Price (for example 12345.99): ");
        if (price == null) {
            System.out.println("Vehicle not added.");
            return;
        }

        Vehicle vehicle = new Vehicle(vin, year, make, model, type, color, odometer, price);
        Vehicle added = call(() -> api.addVehicle(vehicle, dealership.getDealershipId()));

        if (added == null) {
            System.out.println("Vehicle not added.");
            return;
        }

        System.out.println();
        System.out.println("Added: " + added);
    }

    private void processRemoveVehicleRequest() {
        System.out.println();
        processGetAllVehiclesRequest();

        String vin = readLine("VIN of the vehicle to remove (empty to cancel): ");
        if (vin == null || vin.isEmpty()) {
            System.out.println("Nothing removed.");
            return;
        }

        Vehicle found = findOnLot(vin);
        if (found == null) {
            System.out.println("Nothing removed.");
            return;
        }

        System.out.println("About to remove: " + found);

        String confirmation = readLine("Remove it? (y to confirm, anything else keeps it): ");
        if (confirmation == null || !confirmation.equalsIgnoreCase("y")) {
            System.out.println("Kept " + found.getVin() + ". Nothing removed.");
            return;
        }

        Boolean removed = call(() -> {
            api.deleteVehicle(found.getVin());
            return true;
        });

        if (removed != null) {
            System.out.println("Removed " + found.getVin() + ".");
        }
    }

    private void processSellOrLeaseRequest() {
        System.out.println();
        processGetAllVehiclesRequest();

        String vin = readLine("VIN of the vehicle to sell or lease (empty to cancel): ");
        if (vin == null || vin.isEmpty()) {
            System.out.println("No contract created.");
            return;
        }

        Vehicle vehicle = findOnLot(vin);
        if (vehicle == null) {
            System.out.println("No contract created.");
            return;
        }

        System.out.println("Contracting for: " + vehicle);

        String customerName = readLine("Customer name: ");
        if (customerName == null || customerName.isEmpty()) {
            System.out.println("A customer name is needed. No contract created.");
            return;
        }

        String customerEmail = readLine("Customer email: ");
        if (customerEmail == null || customerEmail.isEmpty()) {
            System.out.println("A customer email is needed. No contract created.");
            return;
        }

        String date = readLine("Contract date (yyyyMMdd, empty for today): ");
        if (date == null) {
            return;
        }

        LocalDate contractDate = null;
        if (!date.isEmpty()) {
            try {
                contractDate = LocalDate.parse(date, DateTimeFormatter.BASIC_ISO_DATE);
            } catch (DateTimeParseException e) {
                System.out.println("\"" + date + "\" is not a date in yyyyMMdd form. No contract created.");
                return;
            }
        }

        String kind = readLine("Is this a SALE or a LEASE? (s or l): ");
        if (kind == null || (!kind.equalsIgnoreCase("s") && !kind.equalsIgnoreCase("l"))) {
            System.out.println("Answer s for a sale or l for a lease. No contract created.");
            return;
        }

        if (kind.equalsIgnoreCase("l")) {
            lease(new DealershipApi.LeaseRequest(vehicle.getVin(), contractDate, customerName, customerEmail));
        } else {
            sell(vehicle.getVin(), contractDate, customerName, customerEmail);
        }
    }

    private void sell(String vin, LocalDate contractDate, String customerName, String customerEmail) {
        String finance = readLine("Finance the purchase? (y for a loan, anything else pays in full): ");
        if (finance == null) {
            return;
        }

        List<String> addOns = chooseAddOns();
        if (addOns == null) {
            System.out.println("No contract created.");
            return;
        }

        DealershipApi.SaleRequest request = new DealershipApi.SaleRequest(
                vin, contractDate, customerName, customerEmail, finance.equalsIgnoreCase("y"), addOns);

        SalesContract quote = call(() -> api.quoteSale(request));
        if (quote == null) {
            System.out.println("No contract created.");
            return;
        }

        displaySale(quote);

        if (confirmed()) {
            SalesContract recorded = call(() -> api.recordSale(request));
            if (recorded != null) {
                System.out.println("Sales contract " + recorded.id() + " recorded; " + vin + " left the lot.");
            }
        }
    }

    private void lease(DealershipApi.LeaseRequest request) {
        LeaseContract quote = call(() -> api.quoteLease(request));
        if (quote == null) {
            System.out.println("No contract created.");
            return;
        }

        displayLease(quote);

        if (confirmed()) {
            LeaseContract recorded = call(() -> api.recordLease(request));
            if (recorded != null) {
                System.out.println("Lease contract " + recorded.id() + " recorded; " + request.vin() + " left the lot.");
            }
        }
    }

    private boolean confirmed() {
        String confirmation = readLine("Record this contract? (y to confirm, anything else cancels): ");
        if (confirmation == null || !confirmation.equalsIgnoreCase("y")) {
            System.out.println("Contract cancelled.");
            return false;
        }
        return true;
    }

    /** The names of the add-ons picked from the API's catalog; null when the catalog cannot be read. */
    private List<String> chooseAddOns() {
        List<AddOn> catalog = call(api::addOnCatalog);
        if (catalog == null) {
            return null;
        }

        System.out.println();
        System.out.println("Optional add-ons for this sale:");

        for (int i = 0; i < catalog.size(); i++) {
            AddOn addOn = catalog.get(i);
            System.out.println("  " + (i + 1) + " - " + addOn.name() + "  " + addOn.price().toPlainString());
        }

        List<String> chosen = new ArrayList<>();
        String entry = readLine("Add-on numbers separated by commas (empty for none): ");
        if (entry == null || entry.isEmpty()) {
            return chosen;
        }

        for (String part : entry.split(",")) {
            if (part.isBlank()) {
                continue;
            }

            try {
                int choice = Integer.parseInt(part.trim());

                if (choice < 1 || choice > catalog.size()) {
                    System.out.println("\"" + part.trim() + "\" is not an add-on number.");
                } else if (!chosen.contains(catalog.get(choice - 1).name())) {
                    chosen.add(catalog.get(choice - 1).name());
                }
            } catch (NumberFormatException e) {
                System.out.println("\"" + part.trim() + "\" is not an add-on number.");
            }
        }

        return chosen;
    }

    private void displaySale(SalesContract sale) {
        displayContractHeading(sale.customerName(), sale.vehicle(), sale.contractDate());
        System.out.println("  Vehicle price:      " + sale.vehicle().getPrice().toPlainString());

        for (AddOn addOn : sale.addOns()) {
            System.out.println("  Add-on:             " + addOn.name() + "  " + addOn.price().toPlainString());
        }

        System.out.println("  Sales tax (5%):     " + sale.salesTax().toPlainString());
        System.out.println("  Recording fee:      " + sale.recordingFee().toPlainString());
        System.out.println("  Processing fee:     " + sale.processingFee().toPlainString());
        System.out.println("  Total price:        " + sale.totalPrice().toPlainString());

        if (sale.financed()) {
            System.out.println("  Monthly payment:    " + sale.monthlyPayment().toPlainString());
        } else {
            System.out.println("  Paid in full, no monthly payment.");
        }
    }

    private void displayLease(LeaseContract lease) {
        displayContractHeading(lease.customerName(), lease.vehicle(), lease.contractDate());
        System.out.println("  Vehicle price:      " + lease.vehicle().getPrice().toPlainString());
        System.out.println("  Expected ending value: " + lease.expectedEndingValue().toPlainString());
        System.out.println("  Lease fee (7%):     " + lease.leaseFee().toPlainString());
        System.out.println("  Total price:        " + lease.totalPrice().toPlainString());
        System.out.println("  Monthly payment:    " + lease.monthlyPayment().toPlainString());
    }

    private void displayContractHeading(String customerName, Vehicle vehicle, String date) {
        System.out.println();
        System.out.println("Contract for " + customerName
                + " on " + vehicle.getYear() + " " + vehicle.getMake() + " " + vehicle.getModel()
                + " (" + vehicle.getVin() + "), dated " + date + ":");
    }

    private void processAdminRequest() {
        String password = readLine("Admin password: ");
        if (password == null || !AdminUserInterface.acceptsPassword(password)) {
            System.out.println("Wrong password.");
            return;
        }

        new AdminUserInterface(api, keyboard).display();
    }

    /** The vehicle with this VIN if it is still on the lot; null (with the reason printed) otherwise. */
    private Vehicle findOnLot(String vin) {
        Optional<Vehicle> found = call(() -> api.findVehicle(vin));
        if (found == null) {
            return null;
        }

        if (found.isEmpty()) {
            System.out.println("No vehicle has VIN " + vin + ".");
            return null;
        }

        if (found.get().isSold()) {
            System.out.println("Vehicle " + vin + " is already sold or leased.");
            return null;
        }

        return found.get();
    }

    /** Runs one API call; when the API refuses it or cannot be reached, prints why and returns null. */
    private static <T> T call(Supplier<T> request) {
        try {
            return request.get();
        } catch (ApiException e) {
            System.out.println(e.getMessage() + ".");
            return null;
        }
    }

    private String readLine() {
        return keyboard.hasNextLine() ? keyboard.nextLine().trim() : null;
    }

    private String readLine(String prompt) {
        System.out.print(prompt);

        String entry = readLine();

        if (entry == null) {
            System.out.println();
            System.out.println("No more input.");
        }

        return entry;
    }

    private Integer readInteger(String prompt) {
        String entry = readLine(prompt);

        if (entry == null) {
            return null;
        }

        try {
            return Integer.valueOf(entry);
        } catch (NumberFormatException e) {
            System.out.println("\"" + entry + "\" is not a whole number.");
            return null;
        }
    }

    private BigDecimal readPrice(String prompt) {
        String entry = readLine(prompt);

        if (entry == null) {
            return null;
        }

        try {
            return new BigDecimal(entry);
        } catch (NumberFormatException e) {
            System.out.println("\"" + entry + "\" is not a price.");
            return null;
        }
    }

    private VehicleType readVehicleType(String prompt) {
        while (true) {
            String entry = readLine(prompt);

            if (entry == null || entry.isEmpty()) {
                return null;
            }

            VehicleType type = VehicleType.fromString(entry);

            if (type != null) {
                return type;
            }

            System.out.println("\"" + entry + "\" is not a type this dealership uses.");
        }
    }
}
