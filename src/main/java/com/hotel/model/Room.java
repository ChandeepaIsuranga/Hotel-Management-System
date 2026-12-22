package com.hotel.model;

import java.io.Serializable;
import java.util.List;

/**
 * Abstract base class representing a Hotel Room.
 * Demonstrates:
 * 1. Abstraction (defines standard contract for all room variants).
 * 2. Encapsulation (protected and private attributes with validation).
 * 3. Polymorphism (abstract pricing and amenity methods overridden by subclasses).
 * 4. File-based persistence serialization and deserialization.
 * 
 * Contributed by: Member 2 (Room Management Module)
 */
public abstract class Room implements Serializable {
    private static final long serialVersionUID = 1L;

    // Encapsulated attributes
    private String roomNumber;
    private RoomType roomType;
    private double basePricePerNight;
    private int maxOccupancy;
    private String bedType;
    private boolean hasBalcony;
    private boolean hasOceanView;
    private boolean isAvailable;
    private String description;

    public Room() {
        this.roomType = RoomType.STANDARD;
        this.basePricePerNight = 50.0;
        this.maxOccupancy = 2;
        this.bedType = "Queen Bed";
        this.isAvailable = true;
        this.description = "Standard hotel room";
    }

    public Room(String roomNumber, RoomType roomType, double basePricePerNight, 
                int maxOccupancy, String bedType, boolean hasBalcony, 
                boolean hasOceanView, boolean isAvailable, String description) {
        this.roomNumber = roomNumber;
        this.roomType = (roomType != null) ? roomType : RoomType.STANDARD;
        this.basePricePerNight = Math.max(10.0, basePricePerNight);
        this.maxOccupancy = Math.max(1, maxOccupancy);
        this.bedType = (bedType != null) ? bedType : "Queen Bed";
        this.hasBalcony = hasBalcony;
        this.hasOceanView = hasOceanView;
        this.isAvailable = isAvailable;
        this.description = (description != null) ? description : "";
    }

    // --- Abstract Polymorphic Methods ---

    /**
     * Polymorphic rate calculator: each room type calculates its actual nightly rate
     * based on guest count and seasonal peaks with specialized business rules.
     */
    public abstract double calculateNightlyRate(int guestCount, boolean isPeakSeason);

    /**
     * Polymorphic amenities provider: each room type returns its specialized amenities.
     */
    public abstract List<String> getIncludedAmenities();

    /**
     * Returns a visual badge color class for UI display (e.g. badge-primary, badge-gold).
     */
    public abstract String getCategoryBadgeColor();

    // --- File Storage Serialization / Deserialization ---

    /**
     * Formats room data into a pipe-delimited string for rooms.txt.
     * Format: roomNumber|roomType|basePricePerNight|maxOccupancy|bedType|hasBalcony|hasOceanView|isAvailable|description|extraData
     */
    public String toFileString() {
        return String.format("%s|%s|%.2f|%d|%s|%b|%b|%b|%s|%s",
                getRoomNumber() != null ? getRoomNumber() : "",
                getRoomType().name(),
                getBasePricePerNight(),
                getMaxOccupancy(),
                getBedType() != null ? getBedType() : "Queen Bed",
                isHasBalcony(),
                isHasOceanView(),
                isAvailable(),
                getDescription() != null ? getDescription().replace("|", " ") : "",
                getExtraDataString()
        );
    }

    /**
     * Template method hook for subclasses to serialize extra specialized fields.
     */
    protected abstract String getExtraDataString();

    /**
     * Factory method to deserialize a pipe-delimited text line into an appropriate Room instance.
     * Demonstrates polymorphic instantiation based on RoomType!
     */
    public static Room fromFileString(String line) {
        if (line == null || line.trim().isEmpty()) {
            return null;
        }
        String[] parts = line.split("\\|", -1);
        if (parts.length < 9) {
            return null;
        }

        try {
            String roomNumber = parts[0].trim();
            RoomType roomType = RoomType.fromString(parts[1].trim());
            double basePrice = Double.parseDouble(parts[2].trim());
            int maxOccupancy = Integer.parseInt(parts[3].trim());
            String bedType = parts[4].trim();
            boolean hasBalcony = Boolean.parseBoolean(parts[5].trim());
            boolean hasOceanView = Boolean.parseBoolean(parts[6].trim());
            boolean isAvailable = Boolean.parseBoolean(parts[7].trim());
            String description = parts[8].trim();
            String extraData = (parts.length > 9) ? parts[9].trim() : "";

            switch (roomType) {
                case SUITE:
                    return SuiteRoom.parseExtraData(roomNumber, basePrice, maxOccupancy, bedType, hasBalcony, hasOceanView, isAvailable, description, extraData);
                case DELUXE:
                    return DeluxeRoom.parseExtraData(roomNumber, basePrice, maxOccupancy, bedType, hasBalcony, hasOceanView, isAvailable, description, extraData);
                case STANDARD:
                default:
                    return StandardRoom.parseExtraData(roomNumber, basePrice, maxOccupancy, bedType, hasBalcony, hasOceanView, isAvailable, description, extraData);
            }
        } catch (Exception e) {
            System.err.println("Error parsing room line: " + line + " - " + e.getMessage());
            return null;
        }
    }

    // --- Encapsulated Getters and Setters ---

    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        if (roomNumber != null && !roomNumber.trim().isEmpty()) {
            this.roomNumber = roomNumber.trim();
        }
    }

    public RoomType getRoomType() {
        return roomType;
    }

    public void setRoomType(RoomType roomType) {
        if (roomType != null) {
            this.roomType = roomType;
        }
    }

    public double getBasePricePerNight() {
        return basePricePerNight;
    }

    public void setBasePricePerNight(double basePricePerNight) {
        this.basePricePerNight = Math.max(10.0, basePricePerNight);
    }

    public int getMaxOccupancy() {
        return maxOccupancy;
    }

    public void setMaxOccupancy(int maxOccupancy) {
        this.maxOccupancy = Math.max(1, maxOccupancy);
    }

    public String getBedType() {
        return bedType;
    }

    public void setBedType(String bedType) {
        this.bedType = bedType;
    }

    public boolean isHasBalcony() {
        return hasBalcony;
    }

    public void setHasBalcony(boolean hasBalcony) {
        this.hasBalcony = hasBalcony;
    }

    public boolean isHasOceanView() {
        return hasOceanView;
    }

    public void setHasOceanView(boolean hasOceanView) {
        this.hasOceanView = hasOceanView;
    }

    public boolean isAvailable() {
        return isAvailable;
    }

    public void setAvailable(boolean available) {
        isAvailable = available;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public String toString() {
        return "Room #" + roomNumber + " [" + roomType + "] - $" + basePricePerNight + "/night (Available: " + isAvailable + ")";
    }
}
