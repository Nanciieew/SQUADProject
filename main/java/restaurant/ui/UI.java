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
            // Processor 不接受空白的名称；空白名称本来也查不到数据。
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

    // 功能 1：按社区和菜系查找餐厅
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
            // Processor 不接受空白的输入；空白输入本来也查不到餐厅。
            System.out.println(NO_RESTAURANTS_FOUND);
        }
    }

    // 功能 2：社区内各菜系评分最高的餐厅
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
            // 输入为空白时 Processor 会抛出异常，这里同样显示没有找到餐厅。
            System.out.println(NO_RESTAURANTS_FOUND);
        }
    }

    // 功能 3：社区报告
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
            // 输入为空白时 Processor 会抛出异常，这里同样显示没有找到餐厅。
            System.out.println(NO_RESTAURANTS_FOUND);
        }
    }

    // 功能 4：按价格档位查找餐厅
    public void doRestaurantsByPriceLevel(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();

        // 一直询问，直到用户输入 1 到 4 之间的整数。
        // Integer.parseInt() 遇到不是整数的输入会抛出 NumberFormatException，
        // 这种情况和数字超出范围一样：显示 Invalid selection，然后重新询问。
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
            // 输入为空白时 Processor 会抛出异常，这里同样显示没有找到餐厅。
            System.out.println(NO_RESTAURANTS_FOUND);
        }
    }

    // 功能 5：按检查等级和评分查找前 N 家餐厅
    public void doTopRestaurantsByGradeAndRating(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();

        // 一直询问，直到用户输入 0 到 5 之间的数。
        // Double.parseDouble() 遇到不是数字的输入会抛出 NumberFormatException，处理方式同上。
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

        // 一直询问，直到用户输入 A、B 或 C（大小写均可）。
        // 用 equalsIgnoreCase() 比较，所以小写的 a、b、c 也会被接受。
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

        // 一直询问，直到用户输入大于 0 的整数。处理方式和价格档位相同。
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
            // 输入为空白时 Processor 会抛出异常，这里同样显示没有找到餐厅。
            System.out.println(NO_RESTAURANTS_FOUND);
        }
    }

    // 功能 6：按菜系查找餐厅
    public void doRestaurantsByCuisine(Scanner scanner){
        System.out.println("Enter a cuisine type: ");
        String cuisine = scanner.nextLine().trim();
        try {
            Map<String, List<RestaurantSummary>> restaurantsByNeighborhood =
                    processor.getRestaurantsByCuisine(cuisine);
            if (restaurantsByNeighborhood.isEmpty()) {
                System.out.println(NO_RESTAURANTS_FOUND);
            } else {
                // 先显示社区名称，再显示该社区内的餐厅。
                // Processor 返回的是 树Map，键（社区名）已经按字母顺序排好，这里直接按顺序输出。
                for (String neighborhood : restaurantsByNeighborhood.keySet()) {
                    System.out.println(neighborhood);
                    for (RestaurantSummary restaurant : restaurantsByNeighborhood.get(neighborhood)) {
                        System.out.println("  " + restaurant);
                    }
                }
            }
        } catch (IllegalArgumentException e) {
            // 输入为空白时 Processor 会抛出异常，这里同样显示没有找到餐厅。
            System.out.println(NO_RESTAURANTS_FOUND);
        }
    }

    public void showMenu(){
        System.out.println("1: Show inspection for restaurant");
        System.out.println("2: Show restaurant info");
        System.out.println("3: Get restaurants in neighborhood");
        // 选项 4 到 9 是 Phase 2 新增的六个功能。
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
                break; // 输入已经结束，没有内容可读了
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
