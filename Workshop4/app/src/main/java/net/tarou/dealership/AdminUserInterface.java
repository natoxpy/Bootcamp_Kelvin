package net.tarou.dealership;

import java.util.List;
import java.util.Scanner;

/**
 * The password-gated side menu for looking at recorded contracts.
 *
 * <p>{@link UserInterface} only hands control here after the password check, so this class is
 * just the contract browsing loop: list all contracts, or the last ten, as the API returns them.
 */
public class AdminUserInterface {
    static final String PASSWORD = "admin";

    private static final int ALL_CONTRACTS = 1;
    private static final int LAST_TEN = 2;
    private static final int BACK = 99;
    private static final int RECENT_COUNT = 10;

    private final DealershipApi api;
    private final Scanner keyboard;

    public AdminUserInterface(DealershipApi api, Scanner keyboard) {
        this.api = api;
        this.keyboard = keyboard;
    }

    public static boolean acceptsPassword(String entry) {
        return PASSWORD.equals(entry);
    }

    public void display() {
        boolean staying = true;

        while (staying) {
            System.out.println();
            System.out.println("=== Admin ===");
            System.out.println("1 - List ALL contracts");
            System.out.println("2 - List the last 10 contracts");
            System.out.println("99 - Back to the dealership menu");
            System.out.print("Choose an option: ");

            String entry = keyboard.hasNextLine() ? keyboard.nextLine().trim() : null;

            if (entry == null) {
                return;
            }

            int command;
            try {
                command = Integer.parseInt(entry);
            } catch (NumberFormatException e) {
                System.out.println("That is not a menu option. Pick 1, 2, or 99.");
                continue;
            }

            switch (command) {
                case ALL_CONTRACTS -> displayContracts(null, "Contracts");
                case LAST_TEN -> displayContracts(RECENT_COUNT, "Last " + RECENT_COUNT + " contracts");
                case BACK -> staying = false;
                default -> System.out.println("That is not a menu option. Pick 1, 2, or 99.");
            }
        }
    }

    private void displayContracts(Integer last, String heading) {
        List<ContractSummary> contracts;
        try {
            contracts = api.contracts(last);
        } catch (ApiException e) {
            System.out.println(e.getMessage() + ".");
            return;
        }

        if (contracts.isEmpty()) {
            System.out.println("No contracts recorded yet.");
            return;
        }

        System.out.println();
        System.out.println(heading + ":");
        System.out.printf(
                "%-6s %-10s %-20s %-8s %-5s %-12s %-16s %12s %10s%n",
                "TYPE", "DATE", "CUSTOMER", "VIN", "YEAR", "MAKE", "MODEL", "TOTAL", "MONTHLY");

        for (ContractSummary contract : contracts) {
            System.out.printf(
                    "%-6s %-10s %-20s %-8s %-5d %-12s %-16s %12s %10s%n",
                    contract.type(),
                    contract.contractDate(),
                    contract.customerName(),
                    contract.vin(),
                    contract.year(),
                    contract.make(),
                    contract.model(),
                    contract.totalPrice().toPlainString(),
                    contract.monthlyPayment().toPlainString());
        }

        System.out.println();
        System.out.println(contracts.size() + " contract(s).");
    }
}
