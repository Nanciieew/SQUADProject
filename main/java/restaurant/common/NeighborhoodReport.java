package restaurant.common;

import java.util.List;

// 社区报告的数据：一个社区内餐厅的统计结果，由 Processor 生成，交给 UI 显示。
// 字段都是 public final：对象创建后内容不能再修改，UI 只能读取。写法和 RestaurantSummary 一致。
public class NeighborhoodReport {
    public final int restaurantCount;             // 餐厅数
    public final double averageRating;            // 平均评分
    public final double averageInspectionScore;   // 平均检查分数
    public final double averagePriceLevel;        // 平均价格档位
    public final List<String> mostCommonCuisines; // 最常见的菜系；并列最多时有多个，所以用 List

    public NeighborhoodReport(int restaurantCount, double averageRating,
                              double averageInspectionScore, double averagePriceLevel,
                              List<String> mostCommonCuisines) {
        this.restaurantCount = restaurantCount;
        this.averageRating = averageRating;
        this.averageInspectionScore = averageInspectionScore;
        this.averagePriceLevel = averagePriceLevel;
        this.mostCommonCuisines = mostCommonCuisines;
    }

    // 生成五行文字的报告，平均值保留两位小数。
    @Override
    public String toString() {
        return "Number of restaurants: " + restaurantCount
                + "\nAverage review rating: " + String.format("%.2f", averageRating)
                + "\nAverage inspection score: " + String.format("%.2f", averageInspectionScore)
                + "\nAverage price level: " + String.format("%.2f", averagePriceLevel)
                + "\nMost common cuisine: " + String.join(", ", mostCommonCuisines);
    }
}
