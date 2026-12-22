package com.hotel.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Concrete implementation of Room representing a Deluxe Room.
 * Demonstrates:
 * 1. Inheritance (extends Room).
 * 2. Polymorphic pricing and amenity calculation.
 * 3. Encapsulation of deluxe-specific attributes.
 * 
 * Contributed by: Member 2 (Room Management)
 */
public class DeluxeRoom extends Room {
    private static final long serialVersionUID = 1L;

    private boolean hasMiniBar;
    private boolean complimentaryBreakfast;

    public DeluxeRoom() {
        super();
        setRoomType(RoomType.DELUXE);
        this.hasMiniBar = true;
        this.complimentaryBreakfast = true;
    }

    public DeluxeRoom(String roomNumber, double basePricePerNight, int maxOccupancy, 
                      String bedType, boolean hasBalcony, boolean hasOceanView, 
                      boolean isAvailable, String description, 
                      boolean hasMiniBar, boolean complimentaryBreakfast) {
        super(roomNumber, RoomType.DELUXE, basePricePerNight, maxOccupancy, bedType, hasBalcony, hasOceanView, isAvailable, description);
        this.hasMiniBar = hasMiniBar;
        this.complimentaryBreakfast = complimentaryBreakfast;
    }

    // --- Polymorphic Method Implementations ---

    @Override
    public double calculateNightlyRate(int guestCount, boolean isPeakSeason) {
        double rate = getBasePricePerNight();
        // Deluxe rooms have a 1.25 peak season multiplier (25% surcharge)
        if (isPeakSeason) {
            rate *= 1.25;
        }
        // Ocean view surcharge (LKR 3,500)
        if (isHasOceanView()) {
            rate += 3500.0;
        }
        // Extra guest fee if guestCount exceeds 2 (LKR 3,500 per extra guest)
        if (guestCount > 2) {
            rate += (guestCount - 2) * 3500.0;
        }
        return Math.round(rate * 100.0) / 100.0;
    }

    @Override
    public List<String> getIncludedAmenities() {
        List<String> amenities = new ArrayList<>(Arrays.asList(
                "High-Speed Premium Wi-Fi (100 Mbps)",
                "Smart 55-inch 4K UHD TV with Netflix & Cable",
                "Luxury Plush Bathrobes & Slippers",
                "Espresso Coffee Machine & Premium Tea Selection",
                "Marble Bathroom with Deep Soaking Tub & Rain Shower",
                "Electronic Safety Deposit Box"
        ));
        if (hasMiniBar) {
            amenities.add("Stocked Gourmet Mini-Bar (Beverages & Snacks)");
        }
        if (complimentaryBreakfast) {
            amenities.add("Daily International Buffet Breakfast for 2");
        }
        if (isHasOceanView()) {
            amenities.add("Panoramic Ocean Facing Private Balcony");
        }
        return amenities;
    }

    @Override
    public String getCategoryBadgeColor() {
        return "bg-primary"; // Bootstrap primary badge color
    }

    @Override
    protected String getExtraDataString() {
        return "miniBar=" + hasMiniBar + ";breakfast=" + complimentaryBreakfast;
    }

    public static DeluxeRoom parseExtraData(String roomNumber, double basePrice, int maxOccupancy, 
                                           String bedType, boolean hasBalcony, boolean hasOceanView, 
                                           boolean isAvailable, String description, String extraData) {
        boolean miniBar = true;
        boolean breakfast = true;
        if (extraData != null) {
            if (extraData.contains("miniBar=false")) miniBar = false;
            if (extraData.contains("breakfast=false")) breakfast = false;
        }
        return new DeluxeRoom(roomNumber, basePrice, maxOccupancy, bedType, hasBalcony, hasOceanView, isAvailable, description, miniBar, breakfast);
    }

    public boolean isHasMiniBar() {
        return hasMiniBar;
    }

    public void setHasMiniBar(boolean hasMiniBar) {
        this.hasMiniBar = hasMiniBar;
    }

    public boolean isComplimentaryBreakfast() {
        return complimentaryBreakfast;
    }

    public void setComplimentaryBreakfast(boolean complimentaryBreakfast) {
        this.complimentaryBreakfast = complimentaryBreakfast;
    }
}
