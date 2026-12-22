package com.hotel.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Concrete implementation of Room representing a Standard Room.
 * Demonstrates:
 * 1. Inheritance (extends Room).
 * 2. Polymorphic implementation of pricing, amenities, and UI badge.
 * 
 * Contributed by: Member 2 (Room Management)
 */
public class StandardRoom extends Room {
    private static final long serialVersionUID = 1L;

    private boolean hasWorkDesk;

    public StandardRoom() {
        super();
        setRoomType(RoomType.STANDARD);
        this.hasWorkDesk = true;
    }

    public StandardRoom(String roomNumber, double basePricePerNight, int maxOccupancy, 
                        String bedType, boolean hasBalcony, boolean hasOceanView, 
                        boolean isAvailable, String description, boolean hasWorkDesk) {
        super(roomNumber, RoomType.STANDARD, basePricePerNight, maxOccupancy, bedType, hasBalcony, hasOceanView, isAvailable, description);
        this.hasWorkDesk = hasWorkDesk;
    }

    // --- Polymorphic Method Implementations ---

    @Override
    public double calculateNightlyRate(int guestCount, boolean isPeakSeason) {
        double rate = getBasePricePerNight();
        // Standard rooms have a modest peak season multiplier of 1.10 (10% surcharge)
        if (isPeakSeason) {
            rate *= 1.10;
        }
        // Extra guest fee if guestCount exceeds 2 (LKR 2,500 per extra guest)
        if (guestCount > 2) {
            rate += (guestCount - 2) * 2500.0;
        }
        return Math.round(rate * 100.0) / 100.0;
    }

    @Override
    public List<String> getIncludedAmenities() {
        List<String> amenities = new ArrayList<>(Arrays.asList(
                "High-Speed Wi-Fi",
                "Individual Air Conditioning",
                "43-inch Flat Screen LED TV",
                "Complimentary Bottled Water",
                "Electric Kettle & Tea/Coffee Maker",
                "Ensuite Bathroom with Rain Shower"
        ));
        if (hasWorkDesk) {
            amenities.add("Dedicated Work Desk & Ergonomic Chair");
        }
        return amenities;
    }

    @Override
    public String getCategoryBadgeColor() {
        return "bg-secondary"; // Bootstrap secondary badge color
    }

    @Override
    protected String getExtraDataString() {
        return "hasWorkDesk=" + hasWorkDesk;
    }

    public static StandardRoom parseExtraData(String roomNumber, double basePrice, int maxOccupancy, 
                                             String bedType, boolean hasBalcony, boolean hasOceanView, 
                                             boolean isAvailable, String description, String extraData) {
        boolean workDesk = true;
        if (extraData != null && extraData.contains("hasWorkDesk=false")) {
            workDesk = false;
        }
        return new StandardRoom(roomNumber, basePrice, maxOccupancy, bedType, hasBalcony, hasOceanView, isAvailable, description, workDesk);
    }

    public boolean isHasWorkDesk() {
        return hasWorkDesk;
    }

    public void setHasWorkDesk(boolean hasWorkDesk) {
        this.hasWorkDesk = hasWorkDesk;
    }
}
