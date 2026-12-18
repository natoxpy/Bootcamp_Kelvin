package net.tarou.dealership;

import java.util.Scanner;

/**
 * Entry point. The lot lives in the dealership API: set {@code DEALERSHIP_API_URL} when it does
 * not run at {@value DealershipApi#DEFAULT_URL}.
 */
public class Program {
    public static void main(String[] args) {
        UserInterface userInterface = new UserInterface(DealershipApi.fromEnvironment(), new Scanner(System.in));
        userInterface.display();
    }
}
