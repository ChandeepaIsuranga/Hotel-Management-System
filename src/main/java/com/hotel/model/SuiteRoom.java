package com.hotel.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Concrete implementation of Room representing an Executive Suite Room.
 * Demonstrates:
 * 1. Inheritance (extends Room).
 * 2. Polymorphic pricing and luxury amenities.
 * 3. Encapsulation of executive suite attributes.
 * 
 * Contributed by: Member 2 (Room Management)
 */
public class SuiteRoom extends Room {
    private static final long serialVersionUID = 1L;

    private int livingAreaSquareFeet;
    private boolean hasJacuzzi;
    private boolean hasButlerService;

    public SuiteRoom() {
        super();
        setRoomType(RoomType.SUITE);
        this.livingAreaSquareFeet = 850;
        this.hasJacuzzi = true;
        this.hasButlerService = true;
    }

    public SuiteRoom(String roomNumber, double basePricePerNight, int maxOccupancy, 
                     String bedType, boolean hasBalcony, boolean hasOceanView, 
                     boolean isAvailable, String description, 
                     int livingAreaSquareFeet, boolean hasJacuzzi, boolean hasButlerService) {
        super(roomNumber, RoomType.SUITE, basePricePerNight, maxOccupancy, bedType, hasBalcony, hasOceanView, isAvailable, description);
        this.livingAreaSquareFeet = Math.max(400, livingAreaSquareFeet);
        this.hasJacuzzi = hasJacuzzi;
        this.hasButlerService = hasButlerService;
    }

    // --- Polymorphic Method Implementations ---

    @Override
    public double calculateNightlyRate(int guestCount, boolean isPeakSeason) {
        double rate = getBasePricePerNight();
        // Executive Suites have a 1.40 peak season multiplier (40% luxury surcharge)
        if (isPeakSeason) {
            rate *= 1.40;
        }
        // Butler service charge (LKR 7,500)
        if (hasButlerService) {
            rate += 7500.0;
        }
        // Jacuzzi premium (LKR 5,000)
        if (hasJacuzzi) {
            rate += 5000.0;
        }
        // Extra guest fee if guestCount exceeds 2 (LKR 5,000 per extra guest)
        if (guestCount > 2) {
            rate += (guestCount - 2) * 5000.0;
        }
        return Math.round(rate * 100.0) / 100.0;
    }

    @Override
    public List<String> getIncludedAmenities() {
        List<String> amenities = new ArrayList<>(Arrays.asList(
                "Ultra High-Speed Gigabit Wi-Fi",
                "Two 65-inch 4K OLED Smart TVs (Living room & Bedroom)",
                "Separate Grand Living Room & Dining Area (" + livingAreaSquareFeet + " sq ft)",
                "Full Designer Bar & Nespresso Master Machine",
                "Hermès Luxury Bath Amenities & Silk Bathrobes",
                "Complimentary Airport Limousine Transfer",
                "VIP Lounge Access with Free Evening Cocktails",
                "Daily Gourmet In-Suite Breakfast"
        ));
        if (hasJacuzzi) {
            amenities.add("Private Ocean-View Heated Jacuzzi Whirlpool");
        }
        if (hasButlerService) {
            amenities.add("24/7 Dedicated Personal Butler Service");
        }
        if (isHasBalcony()) {
            amenities.add("Expansive Private Oceanfront Terrace with Sun Loungers");
        }
        return amenities;
    }

    @Override
    public String getCategoryBadgeColor() {
        return "bg-warning text-dark"; // Bootstrap gold/warning badge
    }

    @Override
    protected String getExtraDataString() {
        return "sqft=" + livingAreaSquareFeet + ";jacuzzi=" + hasJacuzzi + ";butler=" + hasButlerService;
    }

    public static SuiteRoom parseExtraData(String roomNumber, double basePrice, int maxOccupancy, 
                                          String bedType, boolean hasBalcony, boolean hasOceanView, 
                                          boolean isAvailable, String description, String extraData) {
        int sqft = 850;
        boolean jacuzzi = true;
        boolean butler = true;
        if (extraData != null) {
            String[] tokens = extraData.split(";");
            for (String token : tokens) {
                if (token.startsWith("sqft=")) {
                    try { sqft = Integer.parseInt(token.substring(5)); } catch (Exception ignored) {}
                } else if (token.equals("jacuzzi=false")) {
                    jacuzzi = false;
                } else if (token.equals("butler=false")) {
                    butler = false;
                }
            }
        }
        return new SuiteRoom(roomNumber, basePrice, maxOccupancy, bedType, hasBalcony, hasOceanView, isAvailable, description, sqft, jacuzzi, butler);
    }

    public int getLivingAreaSquareFeet() {
        return livingAreaSquareFeet;
    }

    public void setLivingAreaSquareFeet(int livingAreaSquareFeet) {
        this.livingAreaSquareFeet = Math.max(400, livingAreaSquareFeet);
    }

    public boolean isHasJacuzzi() {
        return hasJacuzzi;
    }

    public void setHasJacuzzi(boolean hasJacuzzi) {
        this.hasJacuzzi = hasJacuzzi;
    }

    public boolean isHasButlerService() {
        return hasButlerService;
    }

    public void setHasButlerService(boolean hasButlerService) {
        this.hasButlerService = hasButlerService;
    }
}
