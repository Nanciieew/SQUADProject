package restaurant.common;

import java.util.List;

/** What the UI receives for the neighborhood report: statistics about the restaurants in one neighborhood. */
public class NeighborhoodReport {
    public final int restaurantCount;
    public final double averageRating;
    public final double averageInspectionScore;
    public final double averagePriceLevel;
    public final List<String> mostCommonCuisines; // more than one cuisine if there is a tie

    public NeighborhoodReport(int restaurantCount, double averageRating,
                              double averageInspectionScore, double averagePriceLevel,
                              List<String> mostCommonCuisines) {
        this.restaurantCount = restaurantCount;
        this.averageRating = averageRating;
        this.averageInspectionScore = averageInspectionScore;
        this.averagePriceLevel = averagePriceLevel;
        this.mostCommonCuisines = mostCommonCuisines;
    }

    @Override
    public String toString() {
        return "Number of restaurants: " + restaurantCount
                + "\nAverage review rating: " + String.format("%.2f", averageRating)
                + "\nAverage inspection score: " + String.format("%.2f", averageInspectionScore)
                + "\nAverage price level: " + String.format("%.2f", averagePriceLevel)
                + "\nMost common cuisine: " + String.join(", ", mostCommonCuisines);
    }
}
