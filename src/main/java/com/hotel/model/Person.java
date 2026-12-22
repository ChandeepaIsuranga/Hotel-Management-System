package com.hotel.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Abstract base class representing a generic Person in the Hotel System.
 * Demonstrates:
 * 1. Abstraction (cannot be instantiated directly; provides template for subclasses).
 * 2. Encapsulation (all attributes are private with controlled accessors and mutators).
 * 
 * Contributed by: Member 1 (User Management)
 */
public abstract class Person implements Serializable {
    private static final long serialVersionUID = 1L;

    // Encapsulated private attributes
    private String id;
    private String fullName;
    private String email;
    private String phoneNumber;
    private String address;
    private String createdAt;

    /**
     * Default constructor initializing timestamp.
     */
    public Person() {
        this.createdAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * Parameterized constructor.
     * 
     * @param id Unique identifier
     * @param fullName Full legal name
     * @param email Contact email address
     * @param phoneNumber Contact telephone number
     * @param address Residential or business address
     */
    public Person(String id, String fullName, String email, String phoneNumber, String address) {
        this();
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.address = address;
    }

    // --- Abstract Methods demonstrating Polymorphism in subclasses ---
    
    /**
     * Polymorphic method to get the display title of the person's role.
     * Subclasses (User, AdminUser, GuestUser) override this with custom logic.
     * 
     * @return Formatted role title string
     */
    public abstract String getRoleTitle();

    /**
     * Polymorphic method to get a summarized contact string.
     * 
     * @return Formatted contact summary
     */
    public abstract String getContactSummary();

    // --- Encapsulated Getters and Setters with Validation ---

    public String getId() {
        return id;
    }

    public void setId(String id) {
        if (id != null && !id.trim().isEmpty()) {
            this.id = id.trim();
        }
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        if (fullName != null && !fullName.trim().isEmpty()) {
            this.fullName = fullName.trim();
        }
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email != null && email.contains("@")) {
            this.email = email.trim();
        } else {
            this.email = email;
        }
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = (phoneNumber != null) ? phoneNumber.trim() : "";
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = (address != null) ? address.trim() : "";
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "Person [id=" + id + ", fullName=" + fullName + ", email=" + email + ", phone=" + phoneNumber + "]";
    }
}
