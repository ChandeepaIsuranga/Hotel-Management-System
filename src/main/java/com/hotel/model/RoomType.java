package com.hotel.model;

/**
 * Enumeration representing available Room Types in the Hotel.
 * Contributed by: Member 2 (Room Management)
 */
public enum RoomType {
    STANDARD("Standard Room", "Affordable comfort for travelers"),
    DELUXE("Deluxe Room", "Spacious luxury with ocean views"),
    SUITE("Executive Suite", "Ultimate luxury with living area & butler service");

    private final String displayName;
    private final String description;

    RoomType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public static RoomType fromString(String text) {
        if (text == null) return STANDARD;
        for (RoomType b : RoomType.values()) {
            if (b.name().equalsIgnoreCase(text.trim()) || b.displayName.equalsIgnoreCase(text.trim())) {
                return b;
            }
        }
        return STANDARD;
    }
}
