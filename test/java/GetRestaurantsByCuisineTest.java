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

class GetRestaurantsByCuisineTest {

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

    /** Returns the restaurant names, in the same order as the given list. */
    private static List<String> names(List<RestaurantSummary> restaurants) {
        List<String> names = new ArrayList<>();
        for (RestaurantSummary restaurant : restaurants) {
            names.add(restaurant.restaurant);
        }
        return names;
    }

    // ------------------------------------------------------------------
    // Results
    // ------------------------------------------------------------------

    @Test
    void getRestaurantsByCuisine_groupsRestaurantsByNeighborhood() {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return Arrays.asList(
                        rating("HARLEM PIZZA", "10027", "Pizza", "4.5", "2"),
                        rating("CHELSEA PIZZA", "10001", "Pizza", "4.0", "1"),
                        rating("HARLEM THAI", "10027", "Thai", "4.2", "2"));
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.singletonList(inspection("HARLEM PIZZA", "BROADWAY", "9", "A"));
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

        Map<String, List<RestaurantSummary>> results = p.getRestaurantsByCuisine("Pizza");

        assertEquals(2, results.size());
        assertEquals(Arrays.asList("CHELSEA PIZZA"), names(results.get("Chelsea")));
        assertEquals(Arrays.asList("HARLEM PIZZA"), names(results.get("Harlem")));
        assertEquals("BROADWAY", results.get("Harlem").get(0).street);       // from the inspection data
        assertEquals("A", results.get("Harlem").get(0).inspectionGrade);
    }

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

    // The first two rows for 10027 have no neighborhood name, so the third row is used.
    // The only row for 10030 has no neighborhood name, so that ZIP code stays unknown.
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

    // ------------------------------------------------------------------
    // Invalid arguments
    // ------------------------------------------------------------------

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
