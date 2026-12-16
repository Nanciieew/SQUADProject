package restaurant.ui;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;

import restaurant.common.Inspection;
import restaurant.common.NeighborhoodReport;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;

public class UI {
    private static final String INVALID_SELECTION = "Invalid selection";
    private static final String NO_DATA_FOUND = "No data found";
    private static final String NO_RESTAURANTS_FOUND = "No restaurants found";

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

    // Feature 1: Search by Neighborhood and Cuisine
    public void doRestaurantsByNeighborhoodAndCuisine(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();
        System.out.println("Enter a cuisine type: ");
        String cuisine = scanner.nextLine().trim();
        try {
            List<RestaurantSummary> restaurants =
                    processor.getRestaurantsByNeighborhoodAndCuisine(neighborhood, cuisine);
            if (restaurants.isEmpty()) {
                System.out.println(NO_RESTAURANTS_FOUND);
            } else {
                for (RestaurantSummary restaurant : restaurants) {
                    System.out.println(restaurant);
                }
            }
        } catch (IllegalArgumentException e) {
            // The processor rejects blank input; there are no restaurants for that either.
            System.out.println(NO_RESTAURANTS_FOUND);
        }
    }

    // Feature 2: Best Restaurants by Cuisine in Neighborhood
    public void doBestRestaurantsByCuisine(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();
        try {
            List<RestaurantSummary> restaurants = processor.getBestRestaurantsByCuisine(neighborhood);
            if (restaurants.isEmpty()) {
                System.out.println(NO_RESTAURANTS_FOUND);
            } else {
                for (RestaurantSummary restaurant : restaurants) {
                    System.out.println(restaurant);
                }
            }
        } catch (IllegalArgumentException e) {
            System.out.println(NO_RESTAURANTS_FOUND);
        }
    }

    // Feature 3: Neighborhood Report
    public void doNeighborhoodReport(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();
        try {
            Optional<NeighborhoodReport> report = processor.getNeighborhoodReport(neighborhood);
            if (report.isPresent()) {
                System.out.println(report.get());
            } else {
                System.out.println(NO_RESTAURANTS_FOUND);
            }
        } catch (IllegalArgumentException e) {
            System.out.println(NO_RESTAURANTS_FOUND);
        }
    }

    // Feature 4: Restaurants by Price Level
    public void doRestaurantsByPriceLevel(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();

        // Keep asking until the user enters a whole number from 1 to 4.
        int priceLevel = 0;
        boolean validPriceLevel = false;
        while (!validPriceLevel) {
            System.out.println("Enter a price level (1-4): ");
            String input = scanner.nextLine().trim();
            try {
                priceLevel = Integer.parseInt(input);
                if (priceLevel >= 1 && priceLevel <= 4) {
                    validPriceLevel = true;
                } else {
                    System.out.println(INVALID_SELECTION);
                }
            } catch (NumberFormatException e) {
                System.out.println(INVALID_SELECTION);
            }
        }

        try {
            List<RestaurantSummary> restaurants = processor.getRestaurantsByPriceLevel(neighborhood, priceLevel);
            if (restaurants.isEmpty()) {
                System.out.println(NO_RESTAURANTS_FOUND);
            } else {
                for (RestaurantSummary restaurant : restaurants) {
                    System.out.println(restaurant);
                }
            }
        } catch (IllegalArgumentException e) {
            System.out.println(NO_RESTAURANTS_FOUND);
        }
    }

    // Feature 5: Top N Restaurants by Inspection Grade and Rating
    public void doTopRestaurantsByGradeAndRating(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();

        // Keep asking until the user enters a number from 0 to 5.
        double minimumRating = 0.0;
        boolean validRating = false;
        while (!validRating) {
            System.out.println("Enter a minimum review rating (0-5.0): ");
            String input = scanner.nextLine().trim();
            try {
                minimumRating = Double.parseDouble(input);
                if (minimumRating >= 0.0 && minimumRating <= 5.0) {
                    validRating = true;
                } else {
                    System.out.println(INVALID_SELECTION);
                }
            } catch (NumberFormatException e) {
                System.out.println(INVALID_SELECTION);
            }
        }

        // Keep asking until the user enters A, B, or C (upper or lower case).
        String minimumGrade = "";
        boolean validGrade = false;
        while (!validGrade) {
            System.out.println("Enter a minimum inspection grade (A, B, or C): ");
            minimumGrade = scanner.nextLine().trim();
            if (minimumGrade.equalsIgnoreCase("A") || minimumGrade.equalsIgnoreCase("B")
                    || minimumGrade.equalsIgnoreCase("C")) {
                validGrade = true;
            } else {
                System.out.println(INVALID_SELECTION);
            }
        }

        // Keep asking until the user enters a whole number greater than 0.
        int maximumCount = 0;
        boolean validCount = false;
        while (!validCount) {
            System.out.println("Enter the number of restaurants to display: ");
            String input = scanner.nextLine().trim();
            try {
                maximumCount = Integer.parseInt(input);
                if (maximumCount > 0) {
                    validCount = true;
                } else {
                    System.out.println(INVALID_SELECTION);
                }
            } catch (NumberFormatException e) {
                System.out.println(INVALID_SELECTION);
            }
        }

        try {
            List<RestaurantSummary> restaurants = processor.getTopRestaurantsByGradeAndRating(
                    neighborhood, minimumRating, minimumGrade, maximumCount);
            if (restaurants.isEmpty()) {
                System.out.println(NO_RESTAURANTS_FOUND);
            } else {
                for (RestaurantSummary restaurant : restaurants) {
                    System.out.println(restaurant);
                }
            }
        } catch (IllegalArgumentException e) {
            System.out.println(NO_RESTAURANTS_FOUND);
        }
    }

    // Feature 6: Restaurants by Cuisine
    public void doRestaurantsByCuisine(Scanner scanner){
        System.out.println("Enter a cuisine type: ");
        String cuisine = scanner.nextLine().trim();
        try {
            Map<String, List<RestaurantSummary>> restaurantsByNeighborhood =
                    processor.getRestaurantsByCuisine(cuisine);
            if (restaurantsByNeighborhood.isEmpty()) {
                System.out.println(NO_RESTAURANTS_FOUND);
            } else {
                // Show each neighborhood name, followed by the restaurants in that neighborhood.
                for (String neighborhood : restaurantsByNeighborhood.keySet()) {
                    System.out.println(neighborhood);
                    for (RestaurantSummary restaurant : restaurantsByNeighborhood.get(neighborhood)) {
                        System.out.println("  " + restaurant);
                    }
                }
            }
        } catch (IllegalArgumentException e) {
            System.out.println(NO_RESTAURANTS_FOUND);
        }
    }

    public void showMenu(){
        System.out.println("1: Show inspection for restaurant");
        System.out.println("2: Show restaurant info");
        System.out.println("3: Get restaurants in neighborhood");
        System.out.println("4: Search by neighborhood and cuisine");
        System.out.println("5: Best restaurants by cuisine in neighborhood");
        System.out.println("6: Neighborhood report");
        System.out.println("7: Restaurants by price level");
        System.out.println("8: Top N restaurants by inspection grade and rating");
        System.out.println("9: Restaurants by cuisine");
        System.out.println("0: Exit");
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
            } else if (option.equals("4")){
                doRestaurantsByNeighborhoodAndCuisine(scanner);
            } else if (option.equals("5")){
                doBestRestaurantsByCuisine(scanner);
            } else if (option.equals("6")){
                doNeighborhoodReport(scanner);
            } else if (option.equals("7")){
                doRestaurantsByPriceLevel(scanner);
            } else if (option.equals("8")){
                doTopRestaurantsByGradeAndRating(scanner);
            } else if (option.equals("9")){
                doRestaurantsByCuisine(scanner);
            } else if (option.equals("0")){
                break;
            } else {
                System.out.println(INVALID_SELECTION);
            }
        }

    }
}
