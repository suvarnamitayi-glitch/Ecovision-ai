package com.ecovision.dto;

import java.util.List;

/**
 * Structured recycling and environmental safety recommendation for an e-waste category.
 */
public class RecyclingGuideDto {
    private String category;
    private String displayName;
    private String slug;
    private String icon;
    private String accentColor;
    private String summary;
    private String hazardLevel;
    private String hazardBadgeClass;
    private List<String> hazardousSubstances;
    private List<String> recoverableMaterials;
    private List<String> preparationSteps;
    private List<String> disposalMethods;
    private String authorizedChannel;
    private String environmentalImpact;
    private String co2SavedEstimateKg;

    public RecyclingGuideDto() {}

    public RecyclingGuideDto(
            String category, String displayName, String slug, String icon, String accentColor,
            String summary, String hazardLevel, String hazardBadgeClass,
            List<String> hazardousSubstances, List<String> recoverableMaterials,
            List<String> preparationSteps, List<String> disposalMethods,
            String authorizedChannel, String environmentalImpact, String co2SavedEstimateKg) {
        this.category = category;
        this.displayName = displayName;
        this.slug = slug;
        this.icon = icon;
        this.accentColor = accentColor;
        this.summary = summary;
        this.hazardLevel = hazardLevel;
        this.hazardBadgeClass = hazardBadgeClass;
        this.hazardousSubstances = hazardousSubstances;
        this.recoverableMaterials = recoverableMaterials;
        this.preparationSteps = preparationSteps;
        this.disposalMethods = disposalMethods;
        this.authorizedChannel = authorizedChannel;
        this.environmentalImpact = environmentalImpact;
        this.co2SavedEstimateKg = co2SavedEstimateKg;
    }

    public String getCategory() { return category; }
    public String getDisplayName() { return displayName; }
    public String getSlug() { return slug; }
    public String getIcon() { return icon; }
    public String getAccentColor() { return accentColor; }
    public String getSummary() { return summary; }
    public String getHazardLevel() { return hazardLevel; }
    public String getHazardBadgeClass() { return hazardBadgeClass; }
    public List<String> getHazardousSubstances() { return hazardousSubstances; }
    public List<String> getRecoverableMaterials() { return recoverableMaterials; }
    public List<String> getPreparationSteps() { return preparationSteps; }
    public List<String> getDisposalMethods() { return disposalMethods; }
    public String getAuthorizedChannel() { return authorizedChannel; }
    public String getEnvironmentalImpact() { return environmentalImpact; }
    public String getCo2SavedEstimateKg() { return co2SavedEstimateKg; }
}
