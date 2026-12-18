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

    // 邮政编码不在邮政编码文件里的餐厅，归到这个名称下
    public static final String UNKNOWN_NEIGHBORHOOD = "Unknown neighborhood";

    // 价格档位和评分的合法范围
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


    // 功能 1：返回指定社区里属于指定菜系的餐厅，按餐厅名的字母顺序排列。没有时返回空列表。
    // 社区名或菜系为 null 或空白时，抛出 IllegalArgumentException。
    // 做法：先用 getRestaurantsInNeighborhood() 取出这个社区的全部餐厅，再逐个筛选菜系。
    public List<RestaurantSummary> getRestaurantsByNeighborhoodAndCuisine(String neighborhood, String cuisine) {
        requireNonBlank(neighborhood, "Neighborhood");
        requireNonBlank(cuisine, "Cuisine");

        // 数据结构：用 ArrayList 存结果，因为 ArrayList 保持元素加入的顺序。
        // getRestaurantsInNeighborhood() 返回的餐厅已经按字母顺序排好，
        // 所以按原顺序筛选出来的结果也是字母顺序，不用再排序。
        // sameText() 比较时忽略大小写和首尾空格，所以输入 "pizza" 也能匹配 "Pizza"。
        List<RestaurantSummary> results = new ArrayList<>();
        for (RestaurantSummary restaurant : getRestaurantsInNeighborhood(neighborhood)) {
            if (sameText(restaurant.cuisine, cuisine)) {
                results.add(restaurant);
            }
        }
        return results;
    }


    // 功能 2：对社区里的每个菜系，返回评分最高的餐厅；并列最高时全部返回。
    // 结果先按菜系、再按餐厅名排列。社区里没有餐厅时返回空列表。
    // 社区名为 null 或空白时，抛出 IllegalArgumentException。
    // 做法分两步：先算出每个菜系的最高评分，再把达到最高评分的餐厅挑出来。
    public List<RestaurantSummary> getBestRestaurantsByCuisine(String neighborhood) {
        requireNonBlank(neighborhood, "Neighborhood");

        List<RestaurantSummary> restaurants = getRestaurantsInNeighborhood(neighborhood);

        // 第 1 步：找出每个菜系的最高评分。
        // 数据结构：用 树Map 记录“菜系 -> 这个菜系目前的最高评分”。
        // 选 树Map 而不是 哈希Map，有两个原因：
        //   1. 树Map 的键是排好序的，第 2 步按菜系输出时不用另外排序；
        //   2. 传入 String.CASE_INSENSITIVE_ORDER 后，键的比较忽略大小写，
        //      "Pizza" 和 "pizza" 会被当成同一个菜系。
        // 没有菜系的餐厅、评分不是数字的餐厅会被跳过，不参与比较。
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

        // 第 2 步：按菜系的字母顺序（也就是 树Map 的键的顺序）逐个处理，
        // 把评分等于该菜系最高评分的餐厅都加入结果，所以并列最高的餐厅都会保留。
        // restaurants 列表已经按餐厅名排好，所以同一菜系内的餐厅也是按餐厅名排列的。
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


    // 功能 3：返回社区的报告，包括餐厅数、平均评分、平均检查分数、平均价格档位和最常见的菜系。
    // 社区里没有餐厅时返回空的 Optional。
    // 社区名为 null 或空白时，抛出 IllegalArgumentException。
    public Optional<NeighborhoodReport> getNeighborhoodReport(String neighborhood) {
        requireNonBlank(neighborhood, "Neighborhood");

        List<RestaurantSummary> restaurants = getRestaurantsInNeighborhood(neighborhood);
        // 没有餐厅时返回空的 Optional，而不是 null。
        // 调用的一方（UI）必须先用 isPresent() 判断，然后自己决定显示什么。
        if (restaurants.isEmpty()) {
            return Optional.empty();
        }

        // 把评分、检查分数、价格档位各自收集到一个列表里。
        // 这些值在 RestaurantSummary 里是文本（String），可能不是数字，
        // 例如没有检查记录时检查分数是 "N/A"。不是数字的值由 average() 负责跳过。
        List<String> ratingValues = new ArrayList<>();
        List<String> inspectionScoreValues = new ArrayList<>();
        List<String> priceLevelValues = new ArrayList<>();
        for (RestaurantSummary restaurant : restaurants) {
            ratingValues.add(restaurant.rating);
            inspectionScoreValues.add(restaurant.inspectionScore);
            priceLevelValues.add(restaurant.priceLevel);
        }

        // 把五项结果装进一个 NeighborhoodReport 对象，一次返回给 UI。
        NeighborhoodReport report = new NeighborhoodReport(
                restaurants.size(),
                average(ratingValues),
                average(inspectionScoreValues),
                average(priceLevelValues),
                findMostCommonCuisines(restaurants));
        return Optional.of(report);
    }


    // 功能 4：返回社区里价格档位不高于指定档位的餐厅，档位高的排在前面。没有时返回空列表。
    // 社区名为 null 或空白、或者价格档位不在 1 到 4 之间时，抛出 IllegalArgumentException。
    public List<RestaurantSummary> getRestaurantsByPriceLevel(String neighborhood, int maximumPriceLevel) {
        requireNonBlank(neighborhood, "Neighborhood");
        // 防御式检查：价格档位只能是 1 到 4，否则抛出异常。
        if (maximumPriceLevel < LOWEST_PRICE_LEVEL || maximumPriceLevel > HIGHEST_PRICE_LEVEL) {
            throw new IllegalArgumentException("Price level must be between "
                    + LOWEST_PRICE_LEVEL + " and " + HIGHEST_PRICE_LEVEL + ".");
        }

        List<RestaurantSummary> restaurants = getRestaurantsInNeighborhood(neighborhood);

        // 从指定的最高档位开始，逐档往下到最低档位，所以结果按价格档位从高到低排列。
        // 同一档位内的餐厅保持字母顺序，因为 restaurants 列表本来就是这个顺序。
        // 这里没有调用排序方法：最多只有 4 个档位，每个档位把列表扫一遍更直接，
        // 也不会打乱原来的字母顺序。
        // 价格档位不是数字的餐厅（parseNumber() 返回空的 Optional）不会被加入结果。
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


    // 功能 5：返回社区里最多 maximumCount 家餐厅，要求评分不低于 minimumRating，
    // 并且检查等级不低于 minimumGrade（A 高于 B，B 高于 C）。其他等级（例如 Z）的餐厅不考虑。
    // 没有符合条件的餐厅时返回空列表。
    // 社区名为 null 或空白、评分不在 0 到 5 之间、等级不是 A、B、C、
    // 或者 maximumCount 不是正数时，抛出 IllegalArgumentException。
    public List<RestaurantSummary> getTopRestaurantsByGradeAndRating(String neighborhood, double minimumRating,
                                                                     String minimumGrade, int maximumCount) {
        requireNonBlank(neighborhood, "Neighborhood");
        // 防御式检查：下面依次检查评分、等级、数量，不合法就抛出异常。
        // minimumRating 是 NaN 时，两个比较都是 false，所以 NaN 也会被拒绝。
        boolean ratingIsInRange = minimumRating >= LOWEST_RATING && minimumRating <= HIGHEST_RATING;
        if (!ratingIsInRange) {
            throw new IllegalArgumentException("Review rating must be between "
                    + LOWEST_RATING + " and " + HIGHEST_RATING + ".");
        }
        // gradeRank() 对 A、B、C 以外的等级（包括 null）返回 0。
        int minimumGradeRank = gradeRank(minimumGrade);
        if (minimumGradeRank == 0) {
            throw new IllegalArgumentException("Inspection grade must be A, B, or C.");
        }
        if (maximumCount <= 0) {
            throw new IllegalArgumentException("Number of restaurants must be positive.");
        }

        // 按餐厅名的字母顺序逐个检查，两个条件都满足就加入结果。
        // 结果够 maximumCount 家时用 break 停止，所以返回的是字母顺序里最靠前的那几家。
        List<RestaurantSummary> results = new ArrayList<>();
        for (RestaurantSummary restaurant : getRestaurantsInNeighborhood(neighborhood)) {
            if (results.size() == maximumCount) {
                break;
            }
            Optional<Double> rating = parseNumber(restaurant.rating);
            boolean ratingIsHighEnough = rating.isPresent() && rating.get() >= minimumRating;
            // 等级不是 A、B、C（例如 Z）时排名为 0，所以永远不符合条件。
            boolean gradeIsHighEnough = gradeRank(restaurant.inspectionGrade) >= minimumGradeRank;
            if (ratingIsHighEnough && gradeIsHighEnough) {
                results.add(restaurant);
            }
        }
        return results;
    }


    // 功能 6：返回所有提供指定菜系的餐厅，并按社区分组。
    // 社区按字母顺序排列，每个社区内的餐厅也按字母顺序排列。若餐厅的邮政编码不在邮政编码文件中，
    // 则将其归入 UNKNOWN_NEIGHBORHOOD。如果没有餐厅提供该菜系，则返回空映射。
    // 菜系为 null 或空白时，抛出 IllegalArgumentException。
    public Map<String, List<RestaurantSummary>> getRestaurantsByCuisine(String cuisine) {
        requireNonBlank(cuisine, "Cuisine");

        // 数据结构：用 Map 把餐厅按社区分组。键是社区名，值是这个社区里的餐厅列表。
        // 树Map 按字母顺序排列社区名称，并忽略大小写差异。
        // 所以 UI 按键的顺序输出时，社区已经是字母顺序，不用另外排序。
        Map<String, List<RestaurantSummary>> restaurantsByNeighborhood =
                new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (Rating rating : ratings) {
            if (sameText(rating.cuisine, cuisine)) {
                String neighborhood = findNeighborhood(rating.zip);
                List<RestaurantSummary> restaurantsInNeighborhood = restaurantsByNeighborhood.get(neighborhood);
                // 这个社区第一次出现时，先为它建一个空列表放进 Map。
                if (restaurantsInNeighborhood == null) {
                    restaurantsInNeighborhood = new ArrayList<>();
                    restaurantsByNeighborhood.put(neighborhood, restaurantsInNeighborhood);
                }
                restaurantsInNeighborhood.add(buildSummary(rating));
            }
        }

        // 每个社区内的餐厅按餐厅名的字母顺序排列，比较时忽略大小写。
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

    // 返回文本表示的数字；如果文本不是数字（例如检查分数为 "N/A"），则返回空 Optional。
    // 用 Optional 表示“可能没有数字”：调用的一方必须先用 isPresent() 判断，不会误用无效的值。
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

    // 返回列表中数字的平均值。非数字文本不参与计算。
    // 如果列表中没有数字，则平均值为 0。
    // 做法：total 累加数字，count 记录有几个数字，最后相除。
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

    // 返回列表中最多餐厅提供的菜系。如果多个菜系并列最多，则按字母顺序返回它们。
    private static List<String> findMostCommonCuisines(List<RestaurantSummary> restaurants) {
        // 统计每种菜系对应的餐厅数量。
        // 数据结构：用 树Map 记录“菜系 -> 餐厅数量”。
        // 树Map 按字母顺序排列菜系名称，并忽略大小写差异。
        // 所以并列最多的菜系取出来时已经是字母顺序。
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

        // 找出最大的餐厅数量。
        int highestCount = 0;
        for (int count : countByCuisine.values()) {
            if (count > highestCount) {
                highestCount = count;
            }
        }

        // 把数量等于最大值的菜系都取出来；并列时就有多个。
        List<String> mostCommonCuisines = new ArrayList<>();
        for (String cuisine : countByCuisine.keySet()) {
            if (countByCuisine.get(cuisine) == highestCount) {
                mostCommonCuisines.add(cuisine);
            }
        }
        return mostCommonCuisines;
    }

    // A 级返回 3，B 级返回 2，C 级返回 1，其他等级（例如 Z）返回 0。
    // 把等级换成数字后，“等级不低于某个等级”就可以用 >= 来比较。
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

    // 返回邮政编码所属社区的名称；如果邮政编码不在邮政编码文件中，则返回 UNKNOWN_NEIGHBORHOOD。
    // 做法：逐条查看邮政编码数据，邮政编码相同并且这一条有社区名称时，返回它的社区名称。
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
