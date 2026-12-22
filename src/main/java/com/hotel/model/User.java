package com.hotel.model;

/**
 * Concrete User class representing a system user account in the Hotel System.
 * Demonstrates:
 * 1. Inheritance (extends Person to inherit basic profile attributes).
 * 2. Encapsulation (private authentication and account fields with validation).
 * 3. Polymorphism (overrides abstract methods of Person).
 * 4. File Persistence formatting (toFileString and fromFileString).
 * 
 * Contributed by: Member 1 (User Management)
 */
public class User extends Person {
    private static final long serialVersionUID = 1L;

    // Additional encapsulated user attributes
    private String username;
    private String password;
    private String role;   // ADMIN, STAFF, GUEST
    private String status; // ACTIVE, INACTIVE
    private int loyaltyPoints;
    private String extraData; // For subclass specific data (e.g. department or identity doc)

    public User() {
        super();
        this.role = "GUEST";
        this.status = "ACTIVE";
        this.loyaltyPoints = 0;
        this.extraData = "Standard";
    }

    public User(String id, String username, String password, String fullName, 
                String email, String phoneNumber, String address, 
                String role, String status, int loyaltyPoints, String extraData) {
        super(id, fullName, email, phoneNumber, address);
        this.username = username;
        this.password = password;
        this.role = (role != null) ? role.toUpperCase() : "GUEST";
        this.status = (status != null) ? status.toUpperCase() : "ACTIVE";
        this.loyaltyPoints = Math.max(0, loyaltyPoints);
        this.extraData = (extraData != null) ? extraData : "Standard";
    }

    // --- Polymorphic Method Overrides ---

    @Override
    public String getRoleTitle() {
        return "User Role: " + this.role + " (" + this.status + ")";
    }

    @Override
    public String getContactSummary() {
        return getFullName() + " [" + username + "] - " + getEmail() + " | Tel: " + getPhoneNumber();
    }

    // --- File Storage Serialization / Deserialization ---

    /**
     * Serializes this user object into a pipe-delimited text line for file persistence.
     * Format: id|username|password|fullName|email|phoneNumber|address|role|status|loyaltyPoints|extraData
     */
    public String toFileString() {
        return String.format("%s|%s|%s|%s|%s|%s|%s|%s|%s|%d|%s",
                getId() != null ? getId().replace("|", " ") : "",
                getUsername() != null ? getUsername().replace("|", " ") : "",
                getPassword() != null ? getPassword().replace("|", " ") : "",
                getFullName() != null ? getFullName().replace("|", " ") : "",
                getEmail() != null ? getEmail().replace("|", " ") : "",
                getPhoneNumber() != null ? getPhoneNumber().replace("|", " ") : "",
                getAddress() != null ? getAddress().replace("|", " ") : "",
                getRole() != null ? getRole() : "GUEST",
                getStatus() != null ? getStatus() : "ACTIVE",
                getLoyaltyPoints(),
                getExtraData() != null ? getExtraData().replace("|", " ") : "Standard"
        );
    }

    /**
     * Factory method to deserialize a pipe-delimited text line into an appropriate User instance.
     * Demonstrates polymorphic instantiation based on stored role!
     */
    public static User fromFileString(String line) {
        if (line == null || line.trim().isEmpty()) {
            return null;
        }
        String[] parts = line.split("\\|", -1);
        if (parts.length < 9) {
            return null; // Invalid line format
        }

        String id = parts[0].trim();
        String username = parts[1].trim();
        String password = parts[2].trim();
        String fullName = parts[3].trim();
        String email = parts[4].trim();
        String phoneNumber = parts[5].trim();
        String address = parts[6].trim();
        String role = parts[7].trim().toUpperCase();
        String status = parts[8].trim().toUpperCase();
        int loyaltyPoints = 0;
        try {
            if (parts.length > 9 && !parts[9].trim().isEmpty()) {
                loyaltyPoints = Integer.parseInt(parts[9].trim());
            }
        } catch (NumberFormatException ignored) {}

        String extraData = (parts.length > 10) ? parts[10].trim() : "Standard";

        // Polymorphic instantiation based on role
        if ("ADMIN".equalsIgnoreCase(role)) {
            return new AdminUser(id, username, password, fullName, email, phoneNumber, address, status, loyaltyPoints, extraData);
        } else if ("GUEST".equalsIgnoreCase(role)) {
            return new GuestUser(id, username, password, fullName, email, phoneNumber, address, status, loyaltyPoints, extraData);
        } else {
            return new User(id, username, password, fullName, email, phoneNumber, address, role, status, loyaltyPoints, extraData);
        }
    }

    // --- Encapsulated Getters and Setters ---

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        if (username != null && !username.trim().isEmpty()) {
            this.username = username.trim();
        }
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        if (password != null && !password.trim().isEmpty()) {
            this.password = password;
        }
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        if (role != null) {
            this.role = role.trim().toUpperCase();
        }
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        if (status != null) {
            this.status = status.trim().toUpperCase();
        }
    }

    public int getLoyaltyPoints() {
        return loyaltyPoints;
    }

    public void setLoyaltyPoints(int loyaltyPoints) {
        this.loyaltyPoints = Math.max(0, loyaltyPoints);
    }

    public void addLoyaltyPoints(int points) {
        if (points > 0) {
            this.loyaltyPoints += points;
        }
    }

    public String getExtraData() {
        return extraData;
    }

    public void setExtraData(String extraData) {
        this.extraData = extraData;
    }

    public boolean isActive() {
        return "ACTIVE".equalsIgnoreCase(this.status);
    }

    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(this.role);
    }

    public boolean isStaff() {
        return "STAFF".equalsIgnoreCase(this.role) || "ADMIN".equalsIgnoreCase(this.role);
    }

    @Override
    public String toString() {
        return "User [username=" + username + ", role=" + role + ", name=" + getFullName() + ", status=" + status + "]";
    }
}
