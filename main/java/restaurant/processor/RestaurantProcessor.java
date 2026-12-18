package restaurant.processor;

import restaurant.common.Inspection;
import restaurant.common.NeighborhoodReport;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;

import java.util.*;


public class RestaurantProcessor {

    /** Heading used for restaurants whose ZIP code is not listed in the ZIP code file. */
    public static final String UNKNOWN_NEIGHBORHOOD = "Unknown neighborhood";

    private static final int LOWEST_PRICE_LEVEL = 1;
    private static final int HIGHEST_PRICE_LEVEL = 4;
    private static final double LOWEST_RATING = 0.0;
    private static final double HIGHEST_RATING = 5.0;

    protected final List<Rating> ratings;
    protected final List<Inspection> inspections;
    protected final List<ZipCode> zipCodes;

    public RestaurantProcessor(RatingReader ratingReader,
                               InspectionReader inspectionReader,
                               ZipCodeReader zipCodeReader) {
        Objects.requireNonNull(ratingReader, "ratingReader must not be null");
        Objects.requireNonNull(inspectionReader, "inspectionReader must not be null");
        Objects.requireNonNull(zipCodeReader, "zipCodeReader must not be null");

        this.ratings = Collections.unmodifiableList(ratingReader.readRatings());
        this.inspections = Collections.unmodifiableList(inspectionReader.readInspections());
        this.zipCodes = Collections.unmodifiableList(zipCodeReader.readZipCodes());
    }



    public Optional<Inspection> getInspectionForRestaurant(String dba) {
        requireNonBlank(dba, "Restaurant name");
        for (Inspection inspection : inspections) {
            if (sameText(inspection.restaurant, dba)) {
                return Optional.of(inspection);
            }
        }
        return Optional.empty();
    }


    public Optional<RestaurantSummary> getRestaurantInfo(String name) {
        requireNonBlank(name, "Restaurant name");
        for (Rating r : ratings) {
            if (sameText(r.restaurant, name)) {
                return Optional.of(buildSummary(r));
            }
        }
        return Optional.empty();
    }


    public List<RestaurantSummary> getRestaurantsInNeighborhood(String neighborhood) {
        requireNonBlank(neighborhood, "Neighborhood");

        Set<String> zipsInNeighborhood = new HashSet<>();
        for (ZipCode z : zipCodes) {
            // System.out.println(z.neighborhood);
            if (sameText(z.neighborhood, neighborhood)) {
                zipsInNeighborhood.add(z.zip.trim());
            }
        }

        List<RestaurantSummary> results = new ArrayList<>();
        for (Rating r : ratings) {
            if (r.zip != null && zipsInNeighborhood.contains(r.zip.trim())) {
                results.add(buildSummary(r));
            }
        }

        results.sort((a,b) -> a.restaurant.compareToIgnoreCase(b.restaurant));
        return results;
    }


    /**
     * Feature 1: returns the restaurants in the neighborhood that serve the cuisine,
     * in alphabetical order by restaurant name. The list is empty if there are none.
     *
     * @throws IllegalArgumentException if the neighborhood or the cuisine is null or blank
     */
    public List<RestaurantSummary> getRestaurantsByNeighborhoodAndCuisine(String neighborhood, String cuisine) {
        requireNonBlank(neighborhood, "Neighborhood");
        requireNonBlank(cuisine, "Cuisine");

        // getRestaurantsInNeighborhood() already returns the restaurants in alphabetical order.
        List<RestaurantSummary> results = new ArrayList<>();
        for (RestaurantSummary restaurant : getRestaurantsInNeighborhood(neighborhood)) {
            if (sameText(restaurant.cuisine, cuisine)) {
                results.add(restaurant);
            }
        }
        return results;
    }


    /**
     * Feature 2: for each cuisine in the neighborhood, returns the restaurant with the highest
     * review rating. If several restaurants share the highest rating for a cuisine, all of them
     * are returned. The list is ordered by cuisine and then by restaurant name, and it is empty
     * if the neighborhood has no restaurants.
     *
     * @throws IllegalArgumentException if the neighborhood is null or blank
     */
    public List<RestaurantSummary> getBestRestaurantsByCuisine(String neighborhood) {
        requireNonBlank(neighborhood, "Neighborhood");

        List<RestaurantSummary> restaurants = getRestaurantsInNeighborhood(neighborhood);

        // Step 1: find the highest review rating for each cuisine.
        // The TreeMap keeps the cuisines in alphabetical order and ignores upper/lower case.
        Map<String, Double> highestRatingByCuisine = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (RestaurantSummary restaurant : restaurants) {
            Optional<Double> rating = parseNumber(restaurant.rating);
            boolean hasCuisine = restaurant.cuisine != null && !restaurant.cuisine.isBlank();
            if (hasCuisine && rating.isPresent()) {
                String cuisine = restaurant.cuisine.trim();
                Double highestSoFar = highestRatingByCuisine.get(cuisine);
                if (highestSoFar == null || rating.get() > highestSoFar) {
                    highestRatingByCuisine.put(cuisine, rating.get());
                }
            }
        }

        // Step 2: go through the cuisines in alphabetical order and keep every restaurant
        // whose rating equals the highest rating for its cuisine, so ties are all kept.
        List<RestaurantSummary> bestRestaurants = new ArrayList<>();
        for (String cuisine : highestRatingByCuisine.keySet()) {
            double highestRating = highestRatingByCuisine.get(cuisine);
            for (RestaurantSummary restaurant : restaurants) {
                Optional<Double> rating = parseNumber(restaurant.rating);
                boolean hasHighestRating = rating.isPresent() && rating.get() == highestRating;
                if (sameText(restaurant.cuisine, cuisine) && hasHighestRating) {
                    bestRestaurants.add(restaurant);
                }
            }
        }
        return bestRestaurants;
    }


    /**
     * Feature 3: returns a report about the restaurants in the neighborhood (how many there are,
     * their average review rating, inspection score and price level, and the most common
     * cuisine), or an empty Optional if the neighborhood has no restaurants.
     *
     * @throws IllegalArgumentException if the neighborhood is null or blank
     */
    public Optional<NeighborhoodReport> getNeighborhoodReport(String neighborhood) {
        requireNonBlank(neighborhood, "Neighborhood");

        List<RestaurantSummary> restaurants = getRestaurantsInNeighborhood(neighborhood);
        if (restaurants.isEmpty()) {
            return Optional.empty();
        }

        List<String> ratingValues = new ArrayList<>();
        List<String> inspectionScoreValues = new ArrayList<>();
        List<String> priceLevelValues = new ArrayList<>();
        for (RestaurantSummary restaurant : restaurants) {
            ratingValues.add(restaurant.rating);
            inspectionScoreValues.add(restaurant.inspectionScore);
            priceLevelValues.add(restaurant.priceLevel);
        }

        NeighborhoodReport report = new NeighborhoodReport(
                restaurants.size(),
                average(ratingValues),
                average(inspectionScoreValues),
                average(priceLevelValues),
                findMostCommonCuisines(restaurants));
        return Optional.of(report);
    }


    /**
     * Feature 4: returns the restaurants in the neighborhood whose price level is less than or
     * equal to the given level. Restaurants at the highest price level come first, then the next
     * highest level, and so on. The list is empty if there are none.
     *
     * @throws IllegalArgumentException if the neighborhood is null or blank,
     *                                  or if the price level is not between 1 and 4
     */
    public List<RestaurantSummary> getRestaurantsByPriceLevel(String neighborhood, int maximumPriceLevel) {
        requireNonBlank(neighborhood, "Neighborhood");
        if (maximumPriceLevel < LOWEST_PRICE_LEVEL || maximumPriceLevel > HIGHEST_PRICE_LEVEL) {
            throw new IllegalArgumentException("Price level must be between "
                    + LOWEST_PRICE_LEVEL + " and " + HIGHEST_PRICE_LEVEL + ".");
        }

        List<RestaurantSummary> restaurants = getRestaurantsInNeighborhood(neighborhood);

        // Start at the highest allowed price level and work down to the lowest one, so the
        // result is in descending order by price level. Restaurants at the same level stay
        // in alphabetical order, because that is the order of the "restaurants" list.
        List<RestaurantSummary> results = new ArrayList<>();
        for (int level = maximumPriceLevel; level >= LOWEST_PRICE_LEVEL; level--) {
            for (RestaurantSummary restaurant : restaurants) {
                Optional<Double> priceLevel = parseNumber(restaurant.priceLevel);
                if (priceLevel.isPresent() && priceLevel.get() == level) {
                    results.add(restaurant);
                }
            }
        }
        return results;
    }


    /**
     * Feature 5: returns up to maximumCount restaurants in the neighborhood whose review rating
     * is at least minimumRating and whose inspection grade is at least minimumGrade (A is better
     * than B, and B is better than C). Restaurants with any other grade, such as Z, are ignored.
     * The list is empty if no restaurant qualifies.
     *
     * @throws IllegalArgumentException if the neighborhood is null or blank, if the rating is not
     *                                  between 0 and 5, if the grade is not A, B, or C,
     *                                  or if maximumCount is not positive
     */
    public List<RestaurantSummary> getTopRestaurantsByGradeAndRating(String neighborhood, double minimumRating,
                                                                     String minimumGrade, int maximumCount) {
        requireNonBlank(neighborhood, "Neighborhood");
        boolean ratingIsInRange = minimumRating >= LOWEST_RATING && minimumRating <= HIGHEST_RATING;
        if (!ratingIsInRange) {
            throw new IllegalArgumentException("Review rating must be between "
                    + LOWEST_RATING + " and " + HIGHEST_RATING + ".");
        }
        int minimumGradeRank = gradeRank(minimumGrade);
        if (minimumGradeRank == 0) {
            throw new IllegalArgumentException("Inspection grade must be A, B, or C.");
        }
        if (maximumCount <= 0) {
            throw new IllegalArgumentException("Number of restaurants must be positive.");
        }

        List<RestaurantSummary> results = new ArrayList<>();
        for (RestaurantSummary restaurant : getRestaurantsInNeighborhood(neighborhood)) {
            if (results.size() == maximumCount) {
                break;
            }
            Optional<Double> rating = parseNumber(restaurant.rating);
            boolean ratingIsHighEnough = rating.isPresent() && rating.get() >= minimumRating;
            // A grade that is not A, B, or C (for example Z) has rank 0, so it never qualifies.
            boolean gradeIsHighEnough = gradeRank(restaurant.inspectionGrade) >= minimumGradeRank;
            if (ratingIsHighEnough && gradeIsHighEnough) {
                results.add(restaurant);
            }
        }
        return results;
    }


    /**
     * 功能 6：返回所有提供指定菜系的餐厅，并按社区分组。
     * 社区按字母顺序排列，每个社区内的餐厅也按字母顺序排列。若餐厅的邮政编码不在邮政编码文件中，
     * 则将其归入 UNKNOWN_NEIGHBORHOOD。如果没有餐厅提供该菜系，则返回空映射。
     * @throws IllegalArgumentException 如果菜系为 null 或空白
     */
    public Map<String, List<RestaurantSummary>> getRestaurantsByCuisine(String cuisine) {
        requireNonBlank(cuisine, "Cuisine");

        // TreeMap 按字母顺序排列社区名称，并忽略大小写差异。
        Map<String, List<RestaurantSummary>> restaurantsByNeighborhood =
                new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (Rating rating : ratings) {
            if (sameText(rating.cuisine, cuisine)) {
                String neighborhood = findNeighborhood(rating.zip);
                List<RestaurantSummary> restaurantsInNeighborhood = restaurantsByNeighborhood.get(neighborhood);
                if (restaurantsInNeighborhood == null) {
                    restaurantsInNeighborhood = new ArrayList<>();
                    restaurantsByNeighborhood.put(neighborhood, restaurantsInNeighborhood);
                }
                restaurantsInNeighborhood.add(buildSummary(rating));
            }
        }

        for (List<RestaurantSummary> restaurantsInNeighborhood : restaurantsByNeighborhood.values()) {
            restaurantsInNeighborhood.sort((a, b) -> a.restaurant.compareToIgnoreCase(b.restaurant));
        }
        return restaurantsByNeighborhood;
    }


    RestaurantSummary buildSummary(Rating r) {
        Optional<Inspection> inspection = Optional.empty();
        for (Inspection in : inspections) {
            if (sameText(in.restaurant, r.restaurant)) {
                inspection = Optional.of(in);
                break;
            }
        }

        String street = inspection.map(i -> i.street).orElse("N/A");
        String grade = inspection.map(i -> i.grade).orElse("N/A");
        String score = inspection.map(i -> i.score).orElse("N/A");

        return new RestaurantSummary(
                r.restaurant, street, r.zip, r.cuisine, r.rating, r.priceLevel, grade, score);
    }

    static boolean sameText(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    private static void requireNonBlank(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be empty.");
        }
    }

    /**
     * 返回文本表示的数字；如果文本不是数字（例如检查分数为 "N/A"），则返回空 Optional。
     */
    private static Optional<Double> parseNumber(String text) {
        if (text == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(Double.parseDouble(text.trim()));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /**
     * 返回列表中数字的平均值。非数字文本不参与计算。
     * 如果列表中没有数字，则平均值为 0。
     */
    private static double average(List<String> values) {
        double total = 0.0;
        int count = 0;
        for (String value : values) {
            Optional<Double> number = parseNumber(value);
            if (number.isPresent()) {
                total += number.get();
                count++;
            }
        }
        if (count == 0) {
            return 0.0;
        }
        return total / count;
    }

    /**
     * 返回列表中最多餐厅提供的菜系。如果多个菜系并列最多，则按字母顺序返回它们。
     */
    private static List<String> findMostCommonCuisines(List<RestaurantSummary> restaurants) {
        // 统计每种菜系对应的餐厅数量。
        // TreeMap 按字母顺序排列菜系名称，并忽略大小写差异。
        Map<String, Integer> countByCuisine = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (RestaurantSummary restaurant : restaurants) {
            boolean hasCuisine = restaurant.cuisine != null && !restaurant.cuisine.isBlank();
            if (hasCuisine) {
                String cuisine = restaurant.cuisine.trim();
                Integer countSoFar = countByCuisine.get(cuisine);
                if (countSoFar == null) {
                    countByCuisine.put(cuisine, 1);
                } else {
                    countByCuisine.put(cuisine, countSoFar + 1);
                }
            }
        }

        int highestCount = 0;
        for (int count : countByCuisine.values()) {
            if (count > highestCount) {
                highestCount = count;
            }
        }

        List<String> mostCommonCuisines = new ArrayList<>();
        for (String cuisine : countByCuisine.keySet()) {
            if (countByCuisine.get(cuisine) == highestCount) {
                mostCommonCuisines.add(cuisine);
            }
        }
        return mostCommonCuisines;
    }

    /** A 级返回 3，B 级返回 2，C 级返回 1，其他等级（例如 Z）返回 0。 */
    private static int gradeRank(String grade) {
        if (sameText(grade, "A")) {
            return 3;
        }
        if (sameText(grade, "B")) {
            return 2;
        }
        if (sameText(grade, "C")) {
            return 1;
        }
        return 0;
    }

    /**
     * 返回邮政编码所属社区的名称；如果邮政编码不在邮政编码文件中，则返回 UNKNOWN_NEIGHBORHOOD。
     */
    private String findNeighborhood(String zip) {
        for (ZipCode zipCode : zipCodes) {
            boolean hasNeighborhoodName = zipCode.neighborhood != null && !zipCode.neighborhood.isBlank();
            if (hasNeighborhoodName && sameText(zipCode.zip, zip)) {
                return zipCode.neighborhood.trim();
            }
        }
        return UNKNOWN_NEIGHBORHOOD;
    }
}
