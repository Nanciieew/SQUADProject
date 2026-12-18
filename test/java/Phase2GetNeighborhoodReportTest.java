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

    // 关于 mock（模拟对象）：
    // RestaurantProcessor 依赖数据层的三个 Reader：RatingReader、InspectionReader、ZipCodeReader。
    // 真正的 Reader 会去读 CSV 文件。测试里不读文件，而是用 mock 代替它们：
    // 每个 mock 是 Reader 的匿名子类，重写了读数据的方法
    // （readRatings()、readInspections()、readZipCodes()），直接返回测试里写好的几条数据。
    // 这样做有两个好处：
    //   1. 数据完全由测试控制，不受 CSV 文件内容的影响，所以预期结果是确定的；
    //   2. 只测 Processor 自己的逻辑，不会因为 Reader 或文件出问题而失败。
    // 构造方法里的 "unused.csv" 只是占位：Reader 的构造方法只保存文件名，
    // 而读文件的方法已经被重写，所以这个文件永远不会被打开。
    // 三个 mock 都在每个测试方法内部定义，每个测试用自己的数据，互不影响。
    // 第一个测试里对每一步都加了注释，后面的测试结构相同。

    // 下面是辅助方法，只用来创建测试数据。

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
        // mock 1：代替 RatingReader。不读 ratings.csv，直接返回下面的评分数据。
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
        // mock 2：代替 InspectionReader。不读 inspections.csv，直接返回下面的检查数据。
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
        // mock 3：代替 ZipCodeReader。不读 nyc-zip-codes.csv，直接返回下面的邮政编码数据。
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Arrays.asList(
                        zip("Harlem", "10027"),
                        zip("Chelsea", "10001"));
            }
        };
        // 把三个 mock 交给 Processor。Processor 在构造方法里调用它们的读数据方法，拿到的就是上面的数据。
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        // 调用被测方法。
        Optional<NeighborhoodReport> result = p.getNeighborhoodReport("Harlem");

        // 检查结果是否和预期一致。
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
