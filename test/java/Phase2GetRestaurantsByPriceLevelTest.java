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

class Phase2GetRestaurantsByPriceLevelTest {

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

    // 只返回价格档位不高于指定档位的餐厅
    // CHELSEA CHEAP 的价格符合条件，但它在另一个社区。
    @Test
    void getRestaurantsByPriceLevel_returnsRestaurantsAtOrBelowPriceLevel() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("CHEAP", "10027", "Pizza", "4.0", "1"),
                        rating("MODERATE", "10027", "Pizza", "4.0", "2"),
                        rating("PRICEY", "10027", "Pizza", "4.0", "3"),
                        rating("LUXURY", "10027", "Pizza", "4.0", "4"),
                        rating("CHELSEA CHEAP", "10001", "Pizza", "4.0", "1"));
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

        List<RestaurantSummary> results = p.getRestaurantsByPriceLevel("Harlem", 2);

        assertEquals(Arrays.asList("MODERATE", "CHEAP"), names(results));
    }

    // 结果按价格档位从高到低排列，同一档位内按餐厅名排列
    @Test
    void getRestaurantsByPriceLevel_sortedByPriceLevelDescendingThenByRestaurantName() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("B TWO", "10027", "Pizza", "4.0", "2"),
                        rating("A ONE", "10027", "Pizza", "4.0", "1"),
                        rating("A TWO", "10027", "Pizza", "4.0", "2"),
                        rating("C THREE", "10027", "Pizza", "4.0", "3"),
                        rating("B ONE", "10027", "Pizza", "4.0", "1"));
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

        List<RestaurantSummary> results = p.getRestaurantsByPriceLevel("Harlem", 3);

        assertEquals(Arrays.asList("C THREE", "A TWO", "B TWO", "A ONE", "B ONE"), names(results));
    }

    // 指定最高档位 4 时，返回社区里的全部餐厅
    @Test
    void getRestaurantsByPriceLevel_highestPriceLevel_returnsAllRestaurants() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("CHEAP", "10027", "Pizza", "4.0", "1"),
                        rating("MODERATE", "10027", "Pizza", "4.0", "2"),
                        rating("PRICEY", "10027", "Pizza", "4.0", "3"),
                        rating("LUXURY", "10027", "Pizza", "4.0", "4"));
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

        List<RestaurantSummary> results = p.getRestaurantsByPriceLevel("Harlem", 4);

        assertEquals(Arrays.asList("LUXURY", "PRICEY", "MODERATE", "CHEAP"), names(results));
    }

    // 指定最低档位 1 时，只返回档位为 1 的餐厅
    @Test
    void getRestaurantsByPriceLevel_lowestPriceLevel_returnsOnlyRestaurantsAtLevelOne() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("CHEAP", "10027", "Pizza", "4.0", "1"),
                        rating("MODERATE", "10027", "Pizza", "4.0", "2"),
                        rating("PRICEY", "10027", "Pizza", "4.0", "3"),
                        rating("LUXURY", "10027", "Pizza", "4.0", "4"));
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

        List<RestaurantSummary> results = p.getRestaurantsByPriceLevel("Harlem", 1);

        assertEquals(Arrays.asList("CHEAP"), names(results));
    }

    // 价格档位不是数字的餐厅不出现在结果里
    @Test
    void getRestaurantsByPriceLevel_nonNumericPriceLevel_isSkipped() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("JUICE BAR", "10027", "Juice", "4.0", "Fruit Salads"),
                        rating("DOLLAR SIGNS", "10027", "Pizza", "4.0", "$$"),
                        rating("GOOD", "10027", "Pizza", "4.0", "2"));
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

        List<RestaurantSummary> results = p.getRestaurantsByPriceLevel("Harlem", 4);

        assertEquals(Arrays.asList("GOOD"), names(results));
    }

    // 价格档位为 null 的餐厅不出现在结果里
    @Test
    void getRestaurantsByPriceLevel_nullPriceLevel_isSkipped() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("NO PRICE", "10027", "Pizza", "4.0", null),
                        rating("GOOD", "10027", "Pizza", "4.0", "2"));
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

        List<RestaurantSummary> results = p.getRestaurantsByPriceLevel("Harlem", 4);

        assertEquals(Arrays.asList("GOOD"), names(results));
    }

    // 没有餐厅的价格档位符合条件时，返回空列表
    @Test
    void getRestaurantsByPriceLevel_noRestaurantAtOrBelowPriceLevel_returnsEmptyList() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("PRICEY", "10027", "Pizza", "4.0", "3"),
                        rating("LUXURY", "10027", "Pizza", "4.0", "4"));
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

        List<RestaurantSummary> results = p.getRestaurantsByPriceLevel("Harlem", 2);

        assertTrue(results.isEmpty());
    }

    // 社区名不区分大小写，首尾空格也不影响结果
    @Test
    void getRestaurantsByPriceLevel_ignoresCaseAndWhitespace() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Collections.singletonList(rating("GOOD", "10027", "Pizza", "4.0", "2"));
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

        List<RestaurantSummary> results = p.getRestaurantsByPriceLevel("  hARLEM ", 2);

        assertEquals(Arrays.asList("GOOD"), names(results));
    }

    // 社区不存在时，返回空列表
    @Test
    void getRestaurantsByPriceLevel_unknownNeighborhood_returnsEmptyList() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Collections.singletonList(rating("GOOD", "10027", "Pizza", "4.0", "2"));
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

        List<RestaurantSummary> results = p.getRestaurantsByPriceLevel("Nowhere", 4);

        assertTrue(results.isEmpty());
    }

    // 无效参数

    // 社区名为 null 时，抛出 IllegalArgumentException
    @Test
    void getRestaurantsByPriceLevel_nullNeighborhood_throwsIllegalArgumentException() {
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

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByPriceLevel(null, 2));
    }

    // 社区名为空白时，抛出 IllegalArgumentException
    @Test
    void getRestaurantsByPriceLevel_blankNeighborhood_throwsIllegalArgumentException() {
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

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByPriceLevel("   ", 2));
    }

    // 价格档位小于 1 时，抛出 IllegalArgumentException
    @Test
    void getRestaurantsByPriceLevel_priceLevelBelowOne_throwsIllegalArgumentException() {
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

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByPriceLevel("Harlem", 0));
    }

    // 价格档位大于 4 时，抛出 IllegalArgumentException
    @Test
    void getRestaurantsByPriceLevel_priceLevelAboveFour_throwsIllegalArgumentException() {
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

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByPriceLevel("Harlem", 5));
    }
}
