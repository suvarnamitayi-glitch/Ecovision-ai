package com.ecovision.dto;

import java.util.List;
import java.util.Map;

/**
 * Dashboard statistics response summarizing historical classifications and AI engine status.
 */
public class StatsResponseDto {
    private long totalClassified;
    private double averageConfidence;
    private double averageProcessingTimeMs;
    private int supportedCategories;
    private double estimatedCo2SavedKg;
    private String topCategory;
    private String inferenceEngine;
    private boolean modelLoaded;
    private boolean demoMode;
    private String opencvVersion;
    private Map<String, Long> categoryCounts;
    private List<CategoryBreakdownItem> categoryBreakdown;
    private List<ClassificationResponseDto> recentItems;

    public static class CategoryBreakdownItem {
        private String category;
        private String displayName;
        private String accentColor;
        private String icon;
        private long count;
        private double percentage;

        public CategoryBreakdownItem(String category, String displayName, String accentColor, String icon, long count, double percentage) {
            this.category = category;
            this.displayName = displayName;
            this.accentColor = accentColor;
            this.icon = icon;
            this.count = count;
            this.percentage = percentage;
        }
        public String getCategory() { return category; }
        public String getDisplayName() { return displayName; }
        public String getAccentColor() { return accentColor; }
        public String getIcon() { return icon; }
        public long getCount() { return count; }
        public double getPercentage() { return percentage; }
    }

    public long getTotalClassified() { return totalClassified; }
    public void setTotalClassified(long totalClassified) { this.totalClassified = totalClassified; }

    public double getAverageConfidence() { return averageConfidence; }
    public void setAverageConfidence(double averageConfidence) { this.averageConfidence = averageConfidence; }

    public double getAverageProcessingTimeMs() { return averageProcessingTimeMs; }
    public void setAverageProcessingTimeMs(double averageProcessingTimeMs) { this.averageProcessingTimeMs = averageProcessingTimeMs; }

    public int getSupportedCategories() { return supportedCategories; }
    public void setSupportedCategories(int supportedCategories) { this.supportedCategories = supportedCategories; }

    public double getEstimatedCo2SavedKg() { return estimatedCo2SavedKg; }
    public void setEstimatedCo2SavedKg(double estimatedCo2SavedKg) { this.estimatedCo2SavedKg = estimatedCo2SavedKg; }

    public String getTopCategory() { return topCategory; }
    public void setTopCategory(String topCategory) { this.topCategory = topCategory; }

    public String getInferenceEngine() { return inferenceEngine; }
    public void setInferenceEngine(String inferenceEngine) { this.inferenceEngine = inferenceEngine; }

    public boolean isModelLoaded() { return modelLoaded; }
    public void setModelLoaded(boolean modelLoaded) { this.modelLoaded = modelLoaded; }

    public boolean isDemoMode() { return demoMode; }
    public void setDemoMode(boolean demoMode) { this.demoMode = demoMode; }

    public String getOpencvVersion() { return opencvVersion; }
    public void setOpencvVersion(String opencvVersion) { this.opencvVersion = opencvVersion; }

    public Map<String, Long> getCategoryCounts() { return categoryCounts; }
    public void setCategoryCounts(Map<String, Long> categoryCounts) { this.categoryCounts = categoryCounts; }

    public List<CategoryBreakdownItem> getCategoryBreakdown() { return categoryBreakdown; }
    public void setCategoryBreakdown(List<CategoryBreakdownItem> categoryBreakdown) { this.categoryBreakdown = categoryBreakdown; }

    public List<ClassificationResponseDto> getRecentItems() { return recentItems; }
    public void setRecentItems(List<ClassificationResponseDto> recentItems) { this.recentItems = recentItems; }
}
