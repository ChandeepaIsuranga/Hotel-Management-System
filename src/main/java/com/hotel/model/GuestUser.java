package com.hotel.model;

/**
 * Specialized subclass representing a Hotel Guest.
 * Demonstrates:
 * 1. Multi-level Inheritance (Person -> User -> GuestUser).
 * 2. Polymorphic behavior in role description and contact summary.
 * 3. Business logic polymorphism (dynamic discount calculation based on loyalty tier).
 * 
 * Contributed by: Member 1 (User Management)
 */
public class GuestUser extends User {
    private static final long serialVersionUID = 1L;

    private String identityDocNumber; // Passport / National ID
    private String loyaltyTier;       // SILVER, GOLD, PLATINUM

    public GuestUser() {
        super();
        setRole("GUEST");
        this.identityDocNumber = "PENDING-ID";
        this.loyaltyTier = "SILVER";
    }

    public GuestUser(String id, String username, String password, String fullName, 
                     String email, String phoneNumber, String address, 
                     String status, int loyaltyPoints, String identityDocNumber) {
        super(id, username, password, fullName, email, phoneNumber, address, "GUEST", status, loyaltyPoints, identityDocNumber);
        this.identityDocNumber = (identityDocNumber != null && !identityDocNumber.trim().isEmpty()) ? identityDocNumber.trim() : "PENDING-ID";
        this.loyaltyTier = calculateLoyaltyTier(loyaltyPoints);
    }

    // --- Dynamic Tier Calculation ---

    public static String calculateLoyaltyTier(int points) {
        if (points >= 500) {
            return "PLATINUM";
        } else if (points >= 200) {
            return "GOLD";
        } else {
            return "SILVER";
        }
    }

    /**
     * Calculates the guest's membership discount percentage.
     * Demonstrates Polymorphic behavior used in Member 3's Reservation calculation!
     * 
     * @return Discount fraction (e.g., 0.15 for 15%)
     */
    public double calculateDiscountRate() {
        switch (getLoyaltyTier().toUpperCase()) {
            case "PLATINUM":
                return 0.15; // 15% discount
            case "GOLD":
                return 0.10; // 10% discount
            case "SILVER":
            default:
                return 0.05; // 5% discount
        }
    }

    // --- Polymorphic Overrides ---

    @Override
    public String getRoleTitle() {
        return "Hotel Guest [" + getLoyaltyTier() + " Member - " + getLoyaltyPoints() + " pts]";
    }

    @Override
    public String getContactSummary() {
        return "[GUEST - " + getLoyaltyTier() + "] " + getFullName() + " | ID/Passport: " + identityDocNumber + " | Email: " + getEmail();
    }

    // --- Encapsulated Getters and Setters ---

    public String getIdentityDocNumber() {
        return identityDocNumber;
    }

    public void setIdentityDocNumber(String identityDocNumber) {
        this.identityDocNumber = (identityDocNumber != null && !identityDocNumber.trim().isEmpty()) ? identityDocNumber.trim() : "PENDING-ID";
        super.setExtraData(this.identityDocNumber);
    }

    @Override
    public void setExtraData(String extraData) {
        super.setExtraData(extraData);
        this.identityDocNumber = (extraData != null && !extraData.trim().isEmpty()) ? extraData.trim() : "PENDING-ID";
    }

    public String getLoyaltyTier() {
        if (loyaltyTier == null) {
            loyaltyTier = calculateLoyaltyTier(getLoyaltyPoints());
        }
        return loyaltyTier;
    }

    public void setLoyaltyTier(String loyaltyTier) {
        this.loyaltyTier = loyaltyTier;
    }

    @Override
    public void setLoyaltyPoints(int loyaltyPoints) {
        super.setLoyaltyPoints(loyaltyPoints);
        this.loyaltyTier = calculateLoyaltyTier(getLoyaltyPoints());
    }

    @Override
    public void addLoyaltyPoints(int points) {
        super.addLoyaltyPoints(points);
        this.loyaltyTier = calculateLoyaltyTier(getLoyaltyPoints());
    }
}
