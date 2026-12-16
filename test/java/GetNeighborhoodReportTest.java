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

class GetNeighborhoodReportTest {

    // ------------------------------------------------------------------
    // Data helpers (these only build model objects; the reader mocks are
    // defined as anonymous classes inside each test method)
    // ------------------------------------------------------------------

    private static Rating rating(String name, String zip, String cuisine,
                                 String rating, String price) {
        return new Rating(name, zip, cuisine, rating, price);
    }

    private static Inspection inspection(String name, String street, String score, String grade) {
        return new Inspection(name, "MANHATTAN", street, "10027", "some violation", "Y",
                score, grade, "2025-01-01");
    }

    private static ZipCode zip(String neighborhood, String zip) {
        return new ZipCode("Manhattan", neighborhood, zip);
    }

    // ------------------------------------------------------------------
    // Results
    // ------------------------------------------------------------------

    // CHELSEA PLACE is in another neighborhood, so it must not change the report.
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

    // B has a rating and a price level that are not numbers, and it has no inspection,
    // so its inspection score is "N/A". B is still counted as a restaurant.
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

    // ------------------------------------------------------------------
    // Invalid arguments
    // ------------------------------------------------------------------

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
