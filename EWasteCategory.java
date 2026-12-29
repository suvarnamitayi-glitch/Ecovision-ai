package com.ecovision.entity;

/**
 * The five supported e-waste classification categories in EcoVision AI.
 */
public enum EWasteCategory {
    MOBILE_PHONES("Mobile Phones", "mobile-phones", "phone", "#059669"),
    BATTERIES("Batteries", "batteries", "battery-charging", "#d97706"),
    COMPUTERS_LAPTOPS("Computers and Laptops", "computers-laptops", "laptop", "#0284c7"),
    CIRCUIT_BOARDS("Circuit Boards", "circuit-boards", "cpu", "#15803d"),
    ELECTRONIC_ACCESSORIES("Electronic Accessories", "electronic-accessories", "headphones", "#4f46e5");

    private final String displayName;
    private final String slug;
    private final String icon;
    private final String accentColor;

    EWasteCategory(String displayName, String slug, String icon, String accentColor) {
        this.displayName = displayName;
        this.slug = slug;
        this.icon = icon;
        this.accentColor = accentColor;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getSlug() {
        return slug;
    }

    public String getIcon() {
        return icon;
    }

    public String getAccentColor() {
        return accentColor;
    }

    public static EWasteCategory fromParam(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim();
        for (EWasteCategory c : values()) {
            if (c.name().equalsIgnoreCase(normalized)
                    || c.slug.equalsIgnoreCase(normalized)
                    || c.displayName.equalsIgnoreCase(normalized)) {
                return c;
            }
        }
        throw new IllegalArgumentException("Unknown e-waste category: " + raw);
    }
}
