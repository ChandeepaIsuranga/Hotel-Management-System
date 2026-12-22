package com.hotel.util;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/**
 * Validation Utility providing consistent validation routines across all modules.
 * Demonstrates defensive programming and data integrity enforcement.
 * 
 * Contributed by: Member 1 (User Management) & Member 3 (Integration)
 */
public class ValidationUtil {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[+0-9\\-\\s()]{7,25}$");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{3,20}$");

    public static boolean isValidUsername(String username) {
        return username != null && USERNAME_PATTERN.matcher(username.trim()).matches();
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static boolean isValidPhoneNumber(String phone) {
        return phone != null && PHONE_PATTERN.matcher(phone.trim()).matches();
    }

    public static boolean isValidRoomNumber(String roomNumber) {
        return roomNumber != null && !roomNumber.trim().isEmpty() && roomNumber.trim().length() <= 10;
    }

    public static boolean isValidPrice(double price) {
        return price >= 100.0 && price <= 5000000.0;
    }

    public static boolean isValidOccupancy(int occupancy) {
        return occupancy >= 1 && occupancy <= 10;
    }

    public static boolean isValidDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return false;
        }
        try {
            LocalDate.parse(dateStr.trim());
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    /**
     * Verifies that check-out date is strictly after check-in date.
     */
    public static boolean isCheckOutAfterCheckIn(String checkInDate, String checkOutDate) {
        if (!isValidDate(checkInDate) || !isValidDate(checkOutDate)) {
            return false;
        }
        try {
            LocalDate in = LocalDate.parse(checkInDate.trim());
            LocalDate out = LocalDate.parse(checkOutDate.trim());
            return out.isAfter(in);
        } catch (Exception e) {
            return false;
        }
    }
}
