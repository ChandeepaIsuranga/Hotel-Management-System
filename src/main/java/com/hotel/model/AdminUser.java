package com.hotel.model;

/**
 * Specialized subclass representing an Administrator user in the Hotel System.
 * Demonstrates:
 * 1. Multi-level Inheritance (Person -> User -> AdminUser).
 * 2. Polymorphism (overrides getRoleTitle() and getContactSummary()).
 * 3. Encapsulation of administrative attributes (department, administrative permissions).
 * 
 * Contributed by: Member 1 (User Management)
 */
public class AdminUser extends User {
    private static final long serialVersionUID = 1L;

    private String department;
    private int accessLevel; // 1: Supervisor, 2: Manager, 3: General Manager/System Admin

    public AdminUser() {
        super();
        setRole("ADMIN");
        this.department = "Executive Management";
        this.accessLevel = 3;
    }

    public AdminUser(String id, String username, String password, String fullName, 
                     String email, String phoneNumber, String address, 
                     String status, int loyaltyPoints, String department) {
        super(id, username, password, fullName, email, phoneNumber, address, "ADMIN", status, loyaltyPoints, department);
        this.department = (department != null && !department.trim().isEmpty()) ? department.trim() : "Executive Management";
        this.accessLevel = 3;
    }

    // --- Polymorphic Overrides ---

    @Override
    public String getRoleTitle() {
        return "System Administrator [Dept: " + department + " - Level " + accessLevel + "]";
    }

    @Override
    public String getContactSummary() {
        return "[ADMIN] " + getFullName() + " (" + department + ") - Official Email: " + getEmail();
    }

    // --- Specific Admin Capabilities ---

    public boolean canManageRooms() {
        return accessLevel >= 2;
    }

    public boolean canManageUsers() {
        return accessLevel >= 3;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = (department != null && !department.trim().isEmpty()) ? department.trim() : "Executive Management";
        super.setExtraData(this.department);
    }

    @Override
    public void setExtraData(String extraData) {
        super.setExtraData(extraData);
        this.department = (extraData != null && !extraData.trim().isEmpty()) ? extraData.trim() : "Executive Management";
    }

    public int getAccessLevel() {
        return accessLevel;
    }

    public void setAccessLevel(int accessLevel) {
        this.accessLevel = Math.max(1, Math.min(3, accessLevel));
    }
}
