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

class GetTopRestaurantsByGradeAndRatingTest {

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

    // CHELSEA GREAT meets both criteria, but it is in another neighborhood.
    @Test
    void getTopRestaurantsByGradeAndRating_returnsRestaurantsThatMeetBothCriteria() {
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
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Arrays.asList(
                        zip("Harlem", "10027"),
                        zip("Chelsea", "10001"));
            }
        };
        RestaurantProcessor p = new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);

        List<RestaurantSummary> results = p.getTopRestaurantsByGradeAndRating("Harlem", 4.0, "B", 10);

        assertEquals(Arrays.asList("GREAT PLACE"), names(results));
    }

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

    // NOT INSPECTED has no inspection, so its grade is "N/A" instead of A, B, or C.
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

    // ------------------------------------------------------------------
    // Invalid arguments
    // ------------------------------------------------------------------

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
