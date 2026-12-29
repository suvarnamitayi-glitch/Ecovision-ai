package com.ecovision.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Full API response returned after classifying an image or inspecting a history record.
 */
public class ClassificationResponseDto {
    private Long id;
    private String originalFilename;
    private String contentType;
    private Long fileSizeBytes;
    private Integer imageWidth;
    private Integer imageHeight;

    private String predictedCategory;
    private String categoryDisplayName;
    private String categorySlug;
    private String categoryIcon;
    private String accentColor;

    private Double confidenceScore;
    private String confidenceLevel;
    private String inferenceEngine;
    private Boolean demoMode;
    private String topImagenetLabel;
    private Double topImagenetConfidence;
    private String decisionBasis;

    private List<CategoryScoreDto> categoryScores;
    private List<ModelPredictionDto> topModelPredictions;
    private Map<String, Object> visualFeatures;

    private String thumbnailBase64;
    private String cvPreviewBase64;
    private Long processingTimeMs;
    private LocalDateTime createdAt;

    private RecyclingGuideDto recyclingGuide;

    public static class CategoryScoreDto {
        private String category;
        private String displayName;
        private Double score;
        private String accentColor;

        public CategoryScoreDto() {}
        public CategoryScoreDto(String category, String displayName, Double score, String accentColor) {
            this.category = category;
            this.displayName = displayName;
            this.score = score;
            this.accentColor = accentColor;
        }
        public String getCategory() { return category; }
        public String getDisplayName() { return displayName; }
        public Double getScore() { return score; }
        public String getAccentColor() { return accentColor; }
    }

    public static class ModelPredictionDto {
        private int classIndex;
        private String label;
        private double probability;
        private String mappedCategory;

        public ModelPredictionDto() {}
        public ModelPredictionDto(int classIndex, String label, double probability, String mappedCategory) {
            this.classIndex = classIndex;
            this.label = label;
            this.probability = probability;
            this.mappedCategory = mappedCategory;
        }
        public int getClassIndex() { return classIndex; }
        public String getLabel() { return label; }
        public double getProbability() { return probability; }
        public String getMappedCategory() { return mappedCategory; }
    }

    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }

    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }

    public Long getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(Long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }

    public Integer getImageWidth() { return imageWidth; }
    public void setImageWidth(Integer imageWidth) { this.imageWidth = imageWidth; }

    public Integer getImageHeight() { return imageHeight; }
    public void setImageHeight(Integer imageHeight) { this.imageHeight = imageHeight; }

    public String getPredictedCategory() { return predictedCategory; }
    public void setPredictedCategory(String predictedCategory) { this.predictedCategory = predictedCategory; }

    public String getCategoryDisplayName() { return categoryDisplayName; }
    public void setCategoryDisplayName(String categoryDisplayName) { this.categoryDisplayName = categoryDisplayName; }

    public String getCategorySlug() { return categorySlug; }
    public void setCategorySlug(String categorySlug) { this.categorySlug = categorySlug; }

    public String getCategoryIcon() { return categoryIcon; }
    public void setCategoryIcon(String categoryIcon) { this.categoryIcon = categoryIcon; }

    public String getAccentColor() { return accentColor; }
    public void setAccentColor(String accentColor) { this.accentColor = accentColor; }

    public Double getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(Double confidenceScore) { this.confidenceScore = confidenceScore; }

    public String getConfidenceLevel() { return confidenceLevel; }
    public void setConfidenceLevel(String confidenceLevel) { this.confidenceLevel = confidenceLevel; }

    public String getInferenceEngine() { return inferenceEngine; }
    public void setInferenceEngine(String inferenceEngine) { this.inferenceEngine = inferenceEngine; }

    public Boolean getDemoMode() { return demoMode; }
    public void setDemoMode(Boolean demoMode) { this.demoMode = demoMode; }

    public String getTopImagenetLabel() { return topImagenetLabel; }
    public void setTopImagenetLabel(String topImagenetLabel) { this.topImagenetLabel = topImagenetLabel; }

    public Double getTopImagenetConfidence() { return topImagenetConfidence; }
    public void setTopImagenetConfidence(Double topImagenetConfidence) { this.topImagenetConfidence = topImagenetConfidence; }

    public String getDecisionBasis() { return decisionBasis; }
    public void setDecisionBasis(String decisionBasis) { this.decisionBasis = decisionBasis; }

    public List<CategoryScoreDto> getCategoryScores() { return categoryScores; }
    public void setCategoryScores(List<CategoryScoreDto> categoryScores) { this.categoryScores = categoryScores; }

    public List<ModelPredictionDto> getTopModelPredictions() { return topModelPredictions; }
    public void setTopModelPredictions(List<ModelPredictionDto> topModelPredictions) { this.topModelPredictions = topModelPredictions; }

    public Map<String, Object> getVisualFeatures() { return visualFeatures; }
    public void setVisualFeatures(Map<String, Object> visualFeatures) { this.visualFeatures = visualFeatures; }

    public String getThumbnailBase64() { return thumbnailBase64; }
    public void setThumbnailBase64(String thumbnailBase64) { this.thumbnailBase64 = thumbnailBase64; }

    public String getCvPreviewBase64() { return cvPreviewBase64; }
    public void setCvPreviewBase64(String cvPreviewBase64) { this.cvPreviewBase64 = cvPreviewBase64; }

    public Long getProcessingTimeMs() { return processingTimeMs; }
    public void setProcessingTimeMs(Long processingTimeMs) { this.processingTimeMs = processingTimeMs; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public RecyclingGuideDto getRecyclingGuide() { return recyclingGuide; }
    public void setRecyclingGuide(RecyclingGuideDto recyclingGuide) { this.recyclingGuide = recyclingGuide; }
}
