package restaurant.ui;

import java.util.List;
import java.util.Optional;
import java.util.Scanner;

import restaurant.common.Inspection;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;

public class UI {
    private static final String INVALID_SELECTION = "Invalid selection";
    private static final String NO_DATA_FOUND = "No data found";

    private RestaurantProcessor processor;

    public UI(RestaurantProcessor rp){
        this.processor = rp;
    }

    public void doInspectionForRestaurant(Scanner scanner){
        System.out.println("Enter a restaurant name: ");
        String name = scanner.nextLine().trim();
        try {
            Optional<Inspection> inspection = processor.getInspectionForRestaurant(name);
            if (inspection.isPresent()) {
                System.out.println(inspection.get());
            } else {
                System.out.println(NO_DATA_FOUND);
            }
        } catch (IllegalArgumentException e) {
            // The processor rejects blank names; there is no data for those either.
            System.out.println(NO_DATA_FOUND);
        }
    }

    public void doRestaurantInfo(Scanner scanner){
        System.out.println("Enter a restaurant name: ");
        String name = scanner.nextLine().trim();
        try {
            Optional<RestaurantSummary> summary = processor.getRestaurantInfo(name);
            if (summary.isPresent()) {
                System.out.println(summary.get());
            } else {
                System.out.println(NO_DATA_FOUND);
            }
        } catch (IllegalArgumentException e) {
            System.out.println(NO_DATA_FOUND);
        }
    }

    public void doRestaurantsInNeighborhood(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String name = scanner.nextLine().trim();
        try {
            List<RestaurantSummary> list = processor.getRestaurantsInNeighborhood(name);
            if (list.isEmpty()) {
                System.out.println(NO_DATA_FOUND);
            } else {
                list.forEach(r -> System.out.println(r));
            }
        } catch (IllegalArgumentException e) {
            System.out.println(NO_DATA_FOUND);
        }
    }

    public void showMenu(){
        System.out.println("1: Show inspection for restaurant\n2: Show restaurant info\n3: Get restaurants in neighborhood\n0: Exit");
    }

    public void start() {

        Scanner scanner = new Scanner(System.in);
        while (true){
            showMenu();
            System.out.println("Hello! Please select an option: ");
            if (!scanner.hasNextLine()){
                break; // input was closed, so there is nothing left to read
            }
            String option = scanner.nextLine().trim();
            if (option.equals("1")){
                doInspectionForRestaurant(scanner);
            } else if (option.equals("2")){
                doRestaurantInfo(scanner);
            } else if (option.equals("3")){
                doRestaurantsInNeighborhood(scanner);
            } else if (option.equals("0")){
                break;
            } else {
                System.out.println(INVALID_SELECTION);
            }
        }

    }
}
