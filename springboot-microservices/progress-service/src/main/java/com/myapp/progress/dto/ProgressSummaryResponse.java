package com.myapp.progress.dto;

import com.myapp.progress.entity.Category;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProgressSummaryResponse {

    private int totalTechnologies;
    private int completedCount;
    private int inProgressCount;
    private int notStartedCount;
    private double overallProgressPercentage;
    private Map<Category, CategorySummary> categorySummary;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CategorySummary {
        private int total;
        private int completed;
        private int inProgress;
        private double averageProgress;
    }
}
