package com.ecovision.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Persistent record of an uploaded e-waste image classification stored in MySQL.
 */
@Entity
@Table(name = "classification_records", indexes = {
        @Index(name = "idx_predicted_category", columnList = "predicted_category"),
        @Index(name = "idx_created_at", columnList = "created_at")
})
public class ClassificationRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "content_type", length = 100)
    private String contentType;

    @Column(name = "file_size_bytes")
    private Long fileSizeBytes;

    @Column(name = "image_width")
    private Integer imageWidth;

    @Column(name = "image_height")
    private Integer imageHeight;

    @Enumerated(EnumType.STRING)
    @Column(name = "predicted_category", nullable = false, length = 40)
    private EWasteCategory predictedCategory;

    @Column(name = "category_display_name", nullable = false, length = 80)
    private String categoryDisplayName;

    @Column(name = "confidence_score", nullable = false)
    private Double confidenceScore;

    @Column(name = "confidence_level", length = 32)
    private String confidenceLevel;

    @Column(name = "inference_engine", nullable = false, length = 140)
    private String inferenceEngine;

    @Column(name = "demo_mode", nullable = false)
    private Boolean demoMode = false;

    @Column(name = "top_imagenet_label", length = 140)
    private String topImagenetLabel;

    @Column(name = "top_imagenet_confidence")
    private Double topImagenetConfidence;

    @Column(name = "decision_basis", length = 500)
    private String decisionBasis;

    @Lob
    @Column(name = "all_scores_json", columnDefinition = "TEXT")
    private String allScoresJson;

    @Lob
    @Column(name = "top_predictions_json", columnDefinition = "TEXT")
    private String topPredictionsJson;

    @Lob
    @Column(name = "visual_features_json", columnDefinition = "TEXT")
    private String visualFeaturesJson;

    @Lob
    @Column(name = "thumbnail_base64", columnDefinition = "LONGTEXT")
    private String thumbnailBase64;

    @Lob
    @Column(name = "cv_preview_base64", columnDefinition = "LONGTEXT")
    private String cvPreviewBase64;

    @Column(name = "processing_time_ms")
    private Long processingTimeMs;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    // Getters and Setters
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

    public EWasteCategory getPredictedCategory() { return predictedCategory; }
    public void setPredictedCategory(EWasteCategory predictedCategory) { this.predictedCategory = predictedCategory; }

    public String getCategoryDisplayName() { return categoryDisplayName; }
    public void setCategoryDisplayName(String categoryDisplayName) { this.categoryDisplayName = categoryDisplayName; }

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

    public String getAllScoresJson() { return allScoresJson; }
    public void setAllScoresJson(String allScoresJson) { this.allScoresJson = allScoresJson; }

    public String getTopPredictionsJson() { return topPredictionsJson; }
    public void setTopPredictionsJson(String topPredictionsJson) { this.topPredictionsJson = topPredictionsJson; }

    public String getVisualFeaturesJson() { return visualFeaturesJson; }
    public void setVisualFeaturesJson(String visualFeaturesJson) { this.visualFeaturesJson = visualFeaturesJson; }

    public String getThumbnailBase64() { return thumbnailBase64; }
    public void setThumbnailBase64(String thumbnailBase64) { this.thumbnailBase64 = thumbnailBase64; }

    public String getCvPreviewBase64() { return cvPreviewBase64; }
    public void setCvPreviewBase64(String cvPreviewBase64) { this.cvPreviewBase64 = cvPreviewBase64; }

    public Long getProcessingTimeMs() { return processingTimeMs; }
    public void setProcessingTimeMs(Long processingTimeMs) { this.processingTimeMs = processingTimeMs; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
