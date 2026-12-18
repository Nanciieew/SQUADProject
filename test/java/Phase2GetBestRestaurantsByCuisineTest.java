import restaurant.common.Inspection;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class Phase2GetBestRestaurantsByCuisineTest {

    // 辅助方法：只用来创建测试数据。三个 Reader 的 mock 在每个测试方法里用匿名类定义。

    // 创建一条评分数据：餐厅名、邮政编码、菜系、评分、价格档位
    private static Rating rating(String name, String zip, String cuisine,
                                 String rating, String price) {
        return new Rating(name, zip, cuisine, rating, price);
    }

    // 创建一条检查数据：餐厅名、街道、检查分数、检查等级，其余字段用固定值
    private static Inspection inspection(String name, String street, String score, String grade) {
        return new Inspection(name, "MANHATTAN", street, "10027", "some violation", "Y",
                score, grade, "2025-01-01");
    }

    // 创建一条邮政编码数据：社区名和邮政编码，行政区固定为 Manhattan
    private static ZipCode zip(String neighborhood, String zip) {
        return new ZipCode("Manhattan", neighborhood, zip);
    }

    // 按原来的顺序取出列表里每家餐厅的名字
    private static List<String> names(List<RestaurantSummary> restaurants) {
        List<String> names = new ArrayList<>();
        for (RestaurantSummary restaurant : restaurants) {
            names.add(restaurant.restaurant);
        }
        return names;
    }

    // 查询结果

    // 每个菜系返回评分最高的那家餐厅
    // CHELSEA PIZZA 的评分是所有餐厅里最高的，但它在另一个社区。
    @Test
    void getBestRestaurantsByCuisine_returnsHighestRatedRestaurantOfEachCuisine() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("A PIZZA", "10027", "Pizza", "3.9", "2"),
                        rating("B PIZZA", "10027", "Pizza", "4.5", "2"),
                        rating("A THAI", "10027", "Thai", "4.1", "2"),
                        rating("B THAI", "10027", "Thai", "3.0", "2"),
                        rating("CHELSEA PIZZA", "10001", "Pizza", "5.0", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.emptyList();
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Arrays.asList(
                        zip("Harlem", "10027"),
                        zip("Chelsea", "10001"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getBestRestaurantsByCuisine("Harlem");

        assertEquals(Arrays.asList("B PIZZA", "A THAI"), names(results));
    }

    // 同一菜系有多家餐厅并列最高分时，全部返回
    @Test
    void getBestRestaurantsByCuisine_tieForHighestRating_returnsAllTiedRestaurants() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("PIZZA B", "10027", "Pizza", "4.5", "2"),
                        rating("PIZZA A", "10027", "Pizza", "4.5", "2"),
                        rating("PIZZA C", "10027", "Pizza", "4.0", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.emptyList();
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getBestRestaurantsByCuisine("Harlem");

        assertEquals(Arrays.asList("PIZZA A", "PIZZA B"), names(results));
    }

    // 结果先按菜系、再按餐厅名的字母顺序排列
    @Test
    void getBestRestaurantsByCuisine_orderedByCuisineThenRestaurantName() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("ZED", "10027", "American", "4.0", "2"),
                        rating("ABE", "10027", "Thai", "4.0", "2"),
                        rating("MOE", "10027", "American", "4.0", "2"),
                        rating("BOB", "10027", "Chinese", "3.0", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.emptyList();
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getBestRestaurantsByCuisine("Harlem");

        // American：MOE 和 ZED 并列；然后是 Chinese：BOB；最后是 Thai：ABE
        assertEquals(Arrays.asList("MOE", "ZED", "BOB", "ABE"), names(results));
    }

    // 只是大小写不同的菜系名算作同一个菜系
    @Test
    void getBestRestaurantsByCuisine_sameCuisineInDifferentCase_isOneCuisine() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("LOWER CASE", "10027", "pizza", "4.8", "2"),
                        rating("UPPER CASE", "10027", "PIZZA", "4.2", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.emptyList();
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getBestRestaurantsByCuisine("Harlem");

        assertEquals(Arrays.asList("LOWER CASE"), names(results));
    }

    // 评分不是数字的餐厅不参与比较
    @Test
    void getBestRestaurantsByCuisine_nonNumericRating_isSkipped() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("JUICE BAR", "10027", "Juice", "Smoothies", "2"),
                        rating("GOOD PIZZA", "10027", "Pizza", "4.5", "2"),
                        rating("BROKEN PIZZA", "10027", "Pizza", "abc", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.emptyList();
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getBestRestaurantsByCuisine("Harlem");

        assertEquals(Arrays.asList("GOOD PIZZA"), names(results));
    }

    // 评分为 null 的餐厅不参与比较
    @Test
    void getBestRestaurantsByCuisine_nullRating_isSkipped() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("NO RATING", "10027", "Pizza", null, "2"),
                        rating("GOOD PIZZA", "10027", "Pizza", "4.5", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.emptyList();
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getBestRestaurantsByCuisine("Harlem");

        assertEquals(Arrays.asList("GOOD PIZZA"), names(results));
    }

    // 没有菜系的餐厅不参与比较
    @Test
    void getBestRestaurantsByCuisine_restaurantWithoutCuisine_isSkipped() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("BLANK CUISINE", "10027", "  ", "5.0", "2"),
                        rating("NULL CUISINE", "10027", null, "5.0", "2"),
                        rating("GOOD PIZZA", "10027", "Pizza", "4.5", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.emptyList();
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getBestRestaurantsByCuisine("Harlem");

        assertEquals(Arrays.asList("GOOD PIZZA"), names(results));
    }

    // 社区名不区分大小写，首尾空格也不影响结果
    @Test
    void getBestRestaurantsByCuisine_ignoresCaseAndWhitespace() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Collections.singletonList(rating("GOOD PIZZA", "10027", "Pizza", "4.5", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.emptyList();
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getBestRestaurantsByCuisine("  hARLEM ");

        assertEquals(Arrays.asList("GOOD PIZZA"), names(results));
    }

    // 社区不存在时，返回空列表
    @Test
    void getBestRestaurantsByCuisine_unknownNeighborhood_returnsEmptyList() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Collections.singletonList(rating("GOOD PIZZA", "10027", "Pizza", "4.5", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.emptyList();
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getBestRestaurantsByCuisine("Nowhere");

        assertTrue(results.isEmpty());
    }

    // 无效参数

    // 社区名为 null 时，抛出 IllegalArgumentException
    @Test
    void getBestRestaurantsByCuisine_nullNeighborhood_throwsIllegalArgumentException() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Collections.emptyList();
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.emptyList();
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.emptyList();
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        assertThrows(IllegalArgumentException.class, () -> p.getBestRestaurantsByCuisine(null));
    }

    // 社区名为空白时，抛出 IllegalArgumentException
    @Test
    void getBestRestaurantsByCuisine_blankNeighborhood_throwsIllegalArgumentException() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Collections.emptyList();
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.emptyList();
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.emptyList();
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        assertThrows(IllegalArgumentException.class, () -> p.getBestRestaurantsByCuisine("   "));
    }
}
