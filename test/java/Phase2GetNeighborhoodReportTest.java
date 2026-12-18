import restaurant.common.Inspection;
import restaurant.common.NeighborhoodReport;
import restaurant.common.Rating;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class Phase2GetNeighborhoodReportTest {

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

    // 查询结果

    // 报告包含餐厅数、三个平均值和最常见的菜系
    // CHELSEA PLACE 在另一个社区，不应影响报告。
    @Test
    void getNeighborhoodReport_returnsCountAveragesAndMostCommonCuisine() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("A", "10027", "Pizza", "4.0", "1"),
                        rating("B", "10027", "Pizza", "3.0", "2"),
                        rating("C", "10027", "Thai", "5.0", "3"),
                        rating("CHELSEA PLACE", "10001", "Thai", "1.0", "4"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Arrays.asList(
                        inspection("A", "BROADWAY", "10", "A"),
                        inspection("B", "BROADWAY", "20", "B"),
                        inspection("C", "BROADWAY", "30", "A"),
                        inspection("CHELSEA PLACE", "7TH AVE", "99", "C"));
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

        Optional<NeighborhoodReport> result = p.getNeighborhoodReport("Harlem");

        assertTrue(result.isPresent());
        NeighborhoodReport report = result.get();
        assertEquals(3, report.restaurantCount);
        assertEquals(4.0, report.averageRating, 0.0001);            // (4.0 + 3.0 + 5.0) / 3
        assertEquals(20.0, report.averageInspectionScore, 0.0001);  // (10 + 20 + 30) / 3
        assertEquals(2.0, report.averagePriceLevel, 0.0001);        // (1 + 2 + 3) / 3
        assertEquals(Arrays.asList("Pizza"), report.mostCommonCuisines);
    }

    // 最常见的菜系并列时，全部返回，并按字母顺序排列
    @Test
    void getNeighborhoodReport_tieForMostCommonCuisine_returnsAllTiedCuisinesInAlphabeticalOrder() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("A", "10027", "Thai", "4.0", "2"),
                        rating("B", "10027", "Pizza", "4.0", "2"),
                        rating("C", "10027", "Thai", "4.0", "2"),
                        rating("D", "10027", "Pizza", "4.0", "2"),
                        rating("E", "10027", "American", "4.0", "2"));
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

        NeighborhoodReport report = p.getNeighborhoodReport("Harlem").get();

        assertEquals(Arrays.asList("Pizza", "Thai"), report.mostCommonCuisines);
    }

    // 只是大小写不同的菜系名按同一个菜系统计
    @Test
    void getNeighborhoodReport_sameCuisineInDifferentCase_isCountedAsOneCuisine() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("A", "10027", "pizza", "4.0", "2"),
                        rating("B", "10027", "PIZZA", "4.0", "2"),
                        rating("C", "10027", "Thai", "4.0", "2"));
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

        NeighborhoodReport report = p.getNeighborhoodReport("Harlem").get();

        assertEquals(1, report.mostCommonCuisines.size());
        assertTrue(report.mostCommonCuisines.get(0).equalsIgnoreCase("pizza"));
    }

    // 不是数字的值不计入平均值
    // B 的评分和价格档位不是数字，也没有检查记录，所以检查分数是 "N/A"。
    // B 仍然计入餐厅数。
    @Test
    void getNeighborhoodReport_valuesThatAreNotNumbers_areLeftOutOfAverages() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("A", "10027", "Pizza", "4.0", "2"),
                        rating("B", "10027", "Juice", "Smoothies", "Fruit Salads"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.singletonList(inspection("A", "BROADWAY", "10", "A"));
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        NeighborhoodReport report = p.getNeighborhoodReport("Harlem").get();

        assertEquals(2, report.restaurantCount);
        assertEquals(4.0, report.averageRating, 0.0001);
        assertEquals(10.0, report.averageInspectionScore, 0.0001);
        assertEquals(2.0, report.averagePriceLevel, 0.0001);
    }

    // 为 null 的值不计入平均值
    @Test
    void getNeighborhoodReport_nullValues_areLeftOutOfAverages() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("A", "10027", "Pizza", "4.0", "2"),
                        rating("B", "10027", "Pizza", null, null));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.singletonList(inspection("A", "BROADWAY", "10", "A"));
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        NeighborhoodReport report = p.getNeighborhoodReport("Harlem").get();

        assertEquals(2, report.restaurantCount);
        assertEquals(4.0, report.averageRating, 0.0001);
        assertEquals(10.0, report.averageInspectionScore, 0.0001);
        assertEquals(2.0, report.averagePriceLevel, 0.0001);
    }

    // 一个有效数字都没有时，平均值为 0
    @Test
    void getNeighborhoodReport_noValidNumbers_averagesAreZero() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Collections.singletonList(rating("A", "10027", "Pizza", "unknown", "unknown"));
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

        NeighborhoodReport report = p.getNeighborhoodReport("Harlem").get();

        assertEquals(1, report.restaurantCount);
        assertEquals(0.0, report.averageRating, 0.0001);
        assertEquals(0.0, report.averageInspectionScore, 0.0001);
        assertEquals(0.0, report.averagePriceLevel, 0.0001);
    }

    // 没有菜系的餐厅不计入菜系统计
    @Test
    void getNeighborhoodReport_restaurantWithoutCuisine_isNotCountedAsCuisine() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("A", "10027", "  ", "4.0", "2"),
                        rating("B", "10027", null, "4.0", "2"),
                        rating("C", "10027", "Thai", "4.0", "2"));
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

        NeighborhoodReport report = p.getNeighborhoodReport("Harlem").get();

        assertEquals(3, report.restaurantCount);
        assertEquals(Arrays.asList("Thai"), report.mostCommonCuisines);
    }

    // 社区名不区分大小写，首尾空格也不影响结果
    @Test
    void getNeighborhoodReport_ignoresCaseAndWhitespace() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Collections.singletonList(rating("A", "10027", "Pizza", "4.0", "2"));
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

        Optional<NeighborhoodReport> result = p.getNeighborhoodReport("  hARLEM ");

        assertTrue(result.isPresent());
        assertEquals(1, result.get().restaurantCount);
    }

    // 社区不存在时，返回空的 Optional
    @Test
    void getNeighborhoodReport_unknownNeighborhood_returnsEmptyOptional() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Collections.singletonList(rating("A", "10027", "Pizza", "4.0", "2"));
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

        Optional<NeighborhoodReport> result = p.getNeighborhoodReport("Nowhere");

        assertFalse(result.isPresent());
    }

    // 无效参数

    // 社区名为 null 时，抛出 IllegalArgumentException
    @Test
    void getNeighborhoodReport_nullNeighborhood_throwsIllegalArgumentException() {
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

        assertThrows(IllegalArgumentException.class, () -> p.getNeighborhoodReport(null));
    }

    // 社区名为空白时，抛出 IllegalArgumentException
    @Test
    void getNeighborhoodReport_blankNeighborhood_throwsIllegalArgumentException() {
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

        assertThrows(IllegalArgumentException.class, () -> p.getNeighborhoodReport("   "));
    }
}
