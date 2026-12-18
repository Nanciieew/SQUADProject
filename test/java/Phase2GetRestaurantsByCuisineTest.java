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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class Phase2GetRestaurantsByCuisineTest {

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

    // 指定菜系的餐厅按社区分组返回
    @Test
    void getRestaurantsByCuisine_groupsRestaurantsByNeighborhood() {
        // mock 1：代替 RatingReader。不读 ratings.csv，直接返回下面的评分数据。
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("HARLEM PIZZA", "10027", "Pizza", "4.5", "2"),
                        rating("CHELSEA PIZZA", "10001", "Pizza", "4.0", "1"),
                        rating("HARLEM THAI", "10027", "Thai", "4.2", "2"));
            }
        };
        // mock 2：代替 InspectionReader。不读 inspections.csv，直接返回下面的检查数据。
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.singletonList(inspection("HARLEM PIZZA", "BROADWAY", "9", "A"));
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
        Map<String, List<RestaurantSummary>> results = p.getRestaurantsByCuisine("Pizza");

        // 检查结果是否和预期一致。
        assertEquals(2, results.size());
        assertEquals(Arrays.asList("CHELSEA PIZZA"), names(results.get("Chelsea")));
        assertEquals(Arrays.asList("HARLEM PIZZA"), names(results.get("Harlem")));
        assertEquals("BROADWAY", results.get("Harlem").get(0).street);       // 来自检查数据
        assertEquals("A", results.get("Harlem").get(0).inspectionGrade);
    }

    // 社区按字母顺序排列
    @Test
    void getRestaurantsByCuisine_neighborhoodsAreInAlphabeticalOrder() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("ONE", "10001", "Pizza", "4.0", "2"),
                        rating("TWO", "10002", "Pizza", "4.0", "2"),
                        rating("THREE", "10003", "Pizza", "4.0", "2"));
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
                        zip("Zoo Park", "10001"),
                        zip("astoria", "10002"),
                        zip("Midtown", "10003"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        Map<String, List<RestaurantSummary>> results = p.getRestaurantsByCuisine("Pizza");

        assertEquals(Arrays.asList("astoria", "Midtown", "Zoo Park"), new ArrayList<>(results.keySet()));
    }

    // 每个社区内的餐厅按餐厅名的字母顺序排列
    @Test
    void getRestaurantsByCuisine_restaurantsInNeighborhoodAreInAlphabeticalOrder() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("ZEBRA PIZZA", "10027", "Pizza", "4.0", "2"),
                        rating("apple pizza", "10027", "Pizza", "4.0", "2"),
                        rating("MANGO PIZZA", "10027", "Pizza", "4.0", "2"));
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

        Map<String, List<RestaurantSummary>> results = p.getRestaurantsByCuisine("Pizza");

        assertEquals(Arrays.asList("apple pizza", "MANGO PIZZA", "ZEBRA PIZZA"), names(results.get("Harlem")));
    }

    // 菜系不区分大小写，首尾空格也不影响结果
    @Test
    void getRestaurantsByCuisine_ignoresCaseAndWhitespace() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Collections.singletonList(rating("HARLEM PIZZA", "10027", "Pizza", "4.5", "2"));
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

        Map<String, List<RestaurantSummary>> results = p.getRestaurantsByCuisine("  pIZZA ");

        assertEquals(Arrays.asList("HARLEM PIZZA"), names(results.get("Harlem")));
    }

    // 只是大小写不同的社区名合并为一组
    @Test
    void getRestaurantsByCuisine_sameNeighborhoodInDifferentCase_isOneGroup() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("FIRST PIZZA", "10027", "Pizza", "4.0", "2"),
                        rating("SECOND PIZZA", "10030", "Pizza", "4.0", "2"));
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
                        zip("HARLEM", "10030"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        Map<String, List<RestaurantSummary>> results = p.getRestaurantsByCuisine("Pizza");

        assertEquals(1, results.size());
        assertEquals(Arrays.asList("FIRST PIZZA", "SECOND PIZZA"), names(results.get("Harlem")));
    }

    // 邮政编码不属于任何社区的餐厅归入 Unknown neighborhood
    @Test
    void getRestaurantsByCuisine_zipCodeNotInAnyNeighborhood_isListedUnderUnknownNeighborhood() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("HARLEM PIZZA", "10027", "Pizza", "4.5", "2"),
                        rating("AIRPORT PIZZA", "11430", "Pizza", "4.0", "2"));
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

        Map<String, List<RestaurantSummary>> results = p.getRestaurantsByCuisine("Pizza");

        assertEquals(Arrays.asList("Harlem", RestaurantProcessor.UNKNOWN_NEIGHBORHOOD),
                new ArrayList<>(results.keySet()));
        assertEquals(Arrays.asList("AIRPORT PIZZA"),
                names(results.get(RestaurantProcessor.UNKNOWN_NEIGHBORHOOD)));
    }

    // 邮政编码为 null 的餐厅归入 Unknown neighborhood
    @Test
    void getRestaurantsByCuisine_nullZipCode_isListedUnderUnknownNeighborhood() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Collections.singletonList(rating("NO ZIP PIZZA", null, "Pizza", "4.0", "2"));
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

        Map<String, List<RestaurantSummary>> results = p.getRestaurantsByCuisine("Pizza");

        assertEquals(Arrays.asList("NO ZIP PIZZA"),
                names(results.get(RestaurantProcessor.UNKNOWN_NEIGHBORHOOD)));
    }

    // 邮政编码文件里没有社区名称的行会被忽略
    // 10027 的前两行没有社区名称，因此使用第三行。
    // 10030 仅有的一行没有社区名称，因此该邮政编码仍归为未知社区。
    @Test
    void getRestaurantsByCuisine_zipCodeRowWithoutNeighborhoodName_isIgnored() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("HARLEM PIZZA", "10027", "Pizza", "4.5", "2"),
                        rating("OTHER PIZZA", "10030", "Pizza", "4.0", "2"));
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
                        zip(null, "10027"),
                        zip("  ", "10027"),
                        zip("Harlem", "10027"),
                        zip("  ", "10030"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        Map<String, List<RestaurantSummary>> results = p.getRestaurantsByCuisine("Pizza");

        assertEquals(Arrays.asList("HARLEM PIZZA"), names(results.get("Harlem")));
        assertEquals(Arrays.asList("OTHER PIZZA"),
                names(results.get(RestaurantProcessor.UNKNOWN_NEIGHBORHOOD)));
    }

    // 没有餐厅属于这个菜系时，返回空的 Map
    @Test
    void getRestaurantsByCuisine_noRestaurantWithCuisine_returnsEmptyMap() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Collections.singletonList(rating("HARLEM PIZZA", "10027", "Pizza", "4.5", "2"));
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

        Map<String, List<RestaurantSummary>> results = p.getRestaurantsByCuisine("Sushi");

        assertTrue(results.isEmpty());
    }

    // 无效参数

    // 菜系为 null 时，抛出 IllegalArgumentException
    @Test
    void getRestaurantsByCuisine_nullCuisine_throwsIllegalArgumentException() {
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

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByCuisine(null));
    }

    // 菜系为空白时，抛出 IllegalArgumentException
    @Test
    void getRestaurantsByCuisine_blankCuisine_throwsIllegalArgumentException() {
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

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByCuisine("   "));
    }
}
