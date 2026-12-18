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

class Phase2GetTopRestaurantsByGradeAndRatingTest {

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

    // 按原来的顺序取出列表里每家餐厅的名字
    private static List<String> names(List<RestaurantSummary> restaurants) {
        List<String> names = new ArrayList<>();
        for (RestaurantSummary restaurant : restaurants) {
            names.add(restaurant.restaurant);
        }
        return names;
    }

    // 查询结果

    // 只返回评分和检查等级都达到要求的餐厅
    // CHELSEA GREAT 两个条件都满足，但它在另一个社区。
    @Test
    void getTopRestaurantsByGradeAndRating_returnsRestaurantsThatMeetBothCriteria() {
        // mock 1：代替 RatingReader。不读 ratings.csv，直接返回下面的评分数据。
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("GREAT PLACE", "10027", "Pizza", "4.8", "2"),
                        rating("LOW RATING", "10027", "Pizza", "3.0", "2"),
                        rating("LOW GRADE", "10027", "Pizza", "4.9", "2"),
                        rating("CHELSEA GREAT", "10001", "Pizza", "5.0", "2"));
            }
        };
        // mock 2：代替 InspectionReader。不读 inspections.csv，直接返回下面的检查数据。
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Arrays.asList(
                        inspection("GREAT PLACE", "BROADWAY", "9", "A"),
                        inspection("LOW RATING", "BROADWAY", "9", "A"),
                        inspection("LOW GRADE", "BROADWAY", "35", "C"),
                        inspection("CHELSEA GREAT", "7TH AVE", "9", "A"));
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
        List<RestaurantSummary> results = p.getTopRestaurantsByGradeAndRating("Harlem", 4.0, "B", 10);

        // 检查结果是否和预期一致。
        assertEquals(Arrays.asList("GREAT PLACE"), names(results));
    }

    // 评分正好等于最低评分的餐厅也符合条件
    @Test
    void getTopRestaurantsByGradeAndRating_ratingEqualToMinimum_isIncluded() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Collections.singletonList(rating("EXACT", "10027", "Pizza", "3.7", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.singletonList(inspection("EXACT", "BROADWAY", "9", "A"));
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getTopRestaurantsByGradeAndRating("Harlem", 3.7, "A", 10);

        assertEquals(Arrays.asList("EXACT"), names(results));
    }

    // 最低等级为 A 时，只返回等级 A 的餐厅
    @Test
    void getTopRestaurantsByGradeAndRating_minimumGradeA_returnsOnlyGradeA() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("GRADE A", "10027", "Pizza", "4.5", "2"),
                        rating("GRADE B", "10027", "Pizza", "4.5", "2"),
                        rating("GRADE C", "10027", "Pizza", "4.5", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Arrays.asList(
                        inspection("GRADE A", "BROADWAY", "9", "A"),
                        inspection("GRADE B", "BROADWAY", "20", "B"),
                        inspection("GRADE C", "BROADWAY", "35", "C"));
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getTopRestaurantsByGradeAndRating("Harlem", 4.0, "A", 10);

        assertEquals(Arrays.asList("GRADE A"), names(results));
    }

    // 最低等级为 B 时，返回等级 A 和 B 的餐厅
    @Test
    void getTopRestaurantsByGradeAndRating_minimumGradeB_returnsGradesAAndB() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("GRADE A", "10027", "Pizza", "4.5", "2"),
                        rating("GRADE B", "10027", "Pizza", "4.5", "2"),
                        rating("GRADE C", "10027", "Pizza", "4.5", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Arrays.asList(
                        inspection("GRADE A", "BROADWAY", "9", "A"),
                        inspection("GRADE B", "BROADWAY", "20", "B"),
                        inspection("GRADE C", "BROADWAY", "35", "C"));
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getTopRestaurantsByGradeAndRating("Harlem", 4.0, "B", 10);

        assertEquals(Arrays.asList("GRADE A", "GRADE B"), names(results));
    }

    // 最低等级为 C 时，返回等级 A、B、C 的餐厅
    @Test
    void getTopRestaurantsByGradeAndRating_minimumGradeC_returnsGradesABAndC() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("GRADE A", "10027", "Pizza", "4.5", "2"),
                        rating("GRADE B", "10027", "Pizza", "4.5", "2"),
                        rating("GRADE C", "10027", "Pizza", "4.5", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Arrays.asList(
                        inspection("GRADE A", "BROADWAY", "9", "A"),
                        inspection("GRADE B", "BROADWAY", "20", "B"),
                        inspection("GRADE C", "BROADWAY", "35", "C"));
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getTopRestaurantsByGradeAndRating("Harlem", 4.0, "C", 10);

        assertEquals(Arrays.asList("GRADE A", "GRADE B", "GRADE C"), names(results));
    }

    // 最低等级可以用小写字母
    @Test
    void getTopRestaurantsByGradeAndRating_lowerCaseGrade_isAccepted() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("GRADE A", "10027", "Pizza", "4.5", "2"),
                        rating("GRADE B", "10027", "Pizza", "4.5", "2"),
                        rating("GRADE C", "10027", "Pizza", "4.5", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Arrays.asList(
                        inspection("GRADE A", "BROADWAY", "9", "A"),
                        inspection("GRADE B", "BROADWAY", "20", "B"),
                        inspection("GRADE C", "BROADWAY", "35", "C"));
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getTopRestaurantsByGradeAndRating("Harlem", 4.0, "b", 10);

        assertEquals(Arrays.asList("GRADE A", "GRADE B"), names(results));
    }

    // 等级为 Z 的餐厅不出现在结果里
    @Test
    void getTopRestaurantsByGradeAndRating_gradeZ_isIgnored() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("GRADED", "10027", "Pizza", "4.5", "2"),
                        rating("PENDING", "10027", "Pizza", "5.0", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Arrays.asList(
                        inspection("GRADED", "BROADWAY", "9", "A"),
                        inspection("PENDING", "BROADWAY", "17", "Z"));
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getTopRestaurantsByGradeAndRating("Harlem", 0.0, "C", 10);

        assertEquals(Arrays.asList("GRADED"), names(results));
    }

    // 没有检查记录的餐厅不出现在结果里
    // NOT INSPECTED 没有检查记录，所以它的等级是 "N/A"，不是 A、B、C。
    @Test
    void getTopRestaurantsByGradeAndRating_restaurantWithoutInspection_isIgnored() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("GRADED", "10027", "Pizza", "4.5", "2"),
                        rating("NOT INSPECTED", "10027", "Pizza", "5.0", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.singletonList(inspection("GRADED", "BROADWAY", "9", "A"));
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getTopRestaurantsByGradeAndRating("Harlem", 0.0, "C", 10);

        assertEquals(Arrays.asList("GRADED"), names(results));
    }

    // 评分不是数字的餐厅不出现在结果里
    @Test
    void getTopRestaurantsByGradeAndRating_nonNumericRating_isSkipped() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("GRADED", "10027", "Pizza", "4.5", "2"),
                        rating("JUICE BAR", "10027", "Juice", "Smoothies", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Arrays.asList(
                        inspection("GRADED", "BROADWAY", "9", "A"),
                        inspection("JUICE BAR", "BROADWAY", "9", "A"));
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getTopRestaurantsByGradeAndRating("Harlem", 0.0, "C", 10);

        assertEquals(Arrays.asList("GRADED"), names(results));
    }

    // 评分为 null 的餐厅不出现在结果里
    @Test
    void getTopRestaurantsByGradeAndRating_nullRating_isSkipped() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("GRADED", "10027", "Pizza", "4.5", "2"),
                        rating("NO RATING", "10027", "Pizza", null, "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Arrays.asList(
                        inspection("GRADED", "BROADWAY", "9", "A"),
                        inspection("NO RATING", "BROADWAY", "9", "A"));
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getTopRestaurantsByGradeAndRating("Harlem", 0.0, "C", 10);

        assertEquals(Arrays.asList("GRADED"), names(results));
    }

    // 符合条件的餐厅多于指定数量时，只返回指定数量
    @Test
    void getTopRestaurantsByGradeAndRating_moreMatchesThanMaximumCount_returnsOnlyMaximumCount() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("ALPHA", "10027", "Pizza", "4.5", "2"),
                        rating("BRAVO", "10027", "Pizza", "4.5", "2"),
                        rating("CHARLIE", "10027", "Pizza", "4.5", "2"),
                        rating("DELTA", "10027", "Pizza", "4.5", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Arrays.asList(
                        inspection("ALPHA", "BROADWAY", "9", "A"),
                        inspection("BRAVO", "BROADWAY", "9", "A"),
                        inspection("CHARLIE", "BROADWAY", "9", "A"),
                        inspection("DELTA", "BROADWAY", "9", "A"));
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getTopRestaurantsByGradeAndRating("Harlem", 4.0, "A", 2);

        assertEquals(2, results.size());
        assertEquals(Arrays.asList("ALPHA", "BRAVO"), names(results));
    }

    // 符合条件的餐厅少于指定数量时，全部返回
    @Test
    void getTopRestaurantsByGradeAndRating_fewerMatchesThanMaximumCount_returnsAllMatches() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("GRADE A", "10027", "Pizza", "4.5", "2"),
                        rating("GRADE B", "10027", "Pizza", "4.5", "2"),
                        rating("GRADE C", "10027", "Pizza", "4.5", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Arrays.asList(
                        inspection("GRADE A", "BROADWAY", "9", "A"),
                        inspection("GRADE B", "BROADWAY", "20", "B"),
                        inspection("GRADE C", "BROADWAY", "35", "C"));
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getTopRestaurantsByGradeAndRating("Harlem", 4.0, "B", 10);

        assertEquals(2, results.size());
    }

    // 没有餐厅符合条件时，返回空列表
    @Test
    void getTopRestaurantsByGradeAndRating_noRestaurantQualifies_returnsEmptyList() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("GRADE A", "10027", "Pizza", "4.5", "2"),
                        rating("GRADE B", "10027", "Pizza", "4.5", "2"),
                        rating("GRADE C", "10027", "Pizza", "4.5", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Arrays.asList(
                        inspection("GRADE A", "BROADWAY", "9", "A"),
                        inspection("GRADE B", "BROADWAY", "20", "B"),
                        inspection("GRADE C", "BROADWAY", "35", "C"));
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getTopRestaurantsByGradeAndRating("Harlem", 5.0, "C", 10);

        assertTrue(results.isEmpty());
    }

    // 社区名和最低等级不区分大小写，首尾空格也不影响结果
    @Test
    void getTopRestaurantsByGradeAndRating_ignoresCaseAndWhitespace() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Collections.singletonList(rating("GRADED", "10027", "Pizza", "4.5", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.singletonList(inspection("GRADED", "BROADWAY", "9", "A"));
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getTopRestaurantsByGradeAndRating("  hARLEM ", 4.0, " a ", 10);

        assertEquals(Arrays.asList("GRADED"), names(results));
    }

    // 社区不存在时，返回空列表
    @Test
    void getTopRestaurantsByGradeAndRating_unknownNeighborhood_returnsEmptyList() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Collections.singletonList(rating("GRADED", "10027", "Pizza", "4.5", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.singletonList(inspection("GRADED", "BROADWAY", "9", "A"));
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Collections.singletonList(zip("Harlem", "10027"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getTopRestaurantsByGradeAndRating("Nowhere", 0.0, "C", 10);

        assertTrue(results.isEmpty());
    }

    // 无效参数

    // 社区名为 null 时，抛出 IllegalArgumentException
    @Test
    void getTopRestaurantsByGradeAndRating_nullNeighborhood_throwsIllegalArgumentException() {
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

        assertThrows(IllegalArgumentException.class, () -> p.getTopRestaurantsByGradeAndRating(null, 4.0, "A", 5));
    }

    // 社区名为空白时，抛出 IllegalArgumentException
    @Test
    void getTopRestaurantsByGradeAndRating_blankNeighborhood_throwsIllegalArgumentException() {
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

        assertThrows(IllegalArgumentException.class, () -> p.getTopRestaurantsByGradeAndRating("   ", 4.0, "A", 5));
    }

    // 最低评分小于 0 时，抛出 IllegalArgumentException
    @Test
    void getTopRestaurantsByGradeAndRating_ratingBelowZero_throwsIllegalArgumentException() {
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

        assertThrows(IllegalArgumentException.class, () -> p.getTopRestaurantsByGradeAndRating("Harlem", -0.1, "A", 5));
    }

    // 最低评分大于 5 时，抛出 IllegalArgumentException
    @Test
    void getTopRestaurantsByGradeAndRating_ratingAboveFive_throwsIllegalArgumentException() {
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

        assertThrows(IllegalArgumentException.class, () -> p.getTopRestaurantsByGradeAndRating("Harlem", 5.1, "A", 5));
    }

    // 最低评分是 NaN 时，抛出 IllegalArgumentException
    @Test
    void getTopRestaurantsByGradeAndRating_ratingNotANumber_throwsIllegalArgumentException() {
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

        assertThrows(IllegalArgumentException.class, () -> p.getTopRestaurantsByGradeAndRating("Harlem", Double.NaN, "A", 5));
    }

    // 最低等级为 null 时，抛出 IllegalArgumentException
    @Test
    void getTopRestaurantsByGradeAndRating_nullGrade_throwsIllegalArgumentException() {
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

        assertThrows(IllegalArgumentException.class, () -> p.getTopRestaurantsByGradeAndRating("Harlem", 4.0, null, 5));
    }

    // 最低等级不是 A、B、C 时，抛出 IllegalArgumentException
    @Test
    void getTopRestaurantsByGradeAndRating_gradeOtherThanABOrC_throwsIllegalArgumentException() {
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

        assertThrows(IllegalArgumentException.class, () -> p.getTopRestaurantsByGradeAndRating("Harlem", 4.0, "Z", 5));
    }

    // 数量为 0 时，抛出 IllegalArgumentException
    @Test
    void getTopRestaurantsByGradeAndRating_zeroMaximumCount_throwsIllegalArgumentException() {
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

        assertThrows(IllegalArgumentException.class, () -> p.getTopRestaurantsByGradeAndRating("Harlem", 4.0, "A", 0));
    }

    // 数量为负数时，抛出 IllegalArgumentException
    @Test
    void getTopRestaurantsByGradeAndRating_negativeMaximumCount_throwsIllegalArgumentException() {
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

        assertThrows(IllegalArgumentException.class, () -> p.getTopRestaurantsByGradeAndRating("Harlem", 4.0, "A", -1));
    }
}
