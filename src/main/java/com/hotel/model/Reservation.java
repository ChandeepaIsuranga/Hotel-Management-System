package com.hotel.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Concrete entity representing a Hotel Room Reservation.
 * Demonstrates:
 * 1. Encapsulation (protected internal state with validated accessors).
 * 2. Polymorphic implementation of the Billable interface.
 * 3. Domain associations linking Guest User and Room.
 * 4. File-based persistence serialization and deserialization.
 * 
 * Contributed by: Member 3 (Reservation Management & Integration)
 */
public class Reservation implements Billable, Serializable {
    private static final long serialVersionUID = 1L;

    // Encapsulated attributes
    private String reservationId;
    private String guestUsername;
    private String roomNumber;
    private String checkInDate;  // Format: yyyy-MM-dd
    private String checkOutDate; // Format: yyyy-MM-dd
    private int numberOfGuests;
    private ReservationStatus status;
    private double totalAmount;
    private String specialRequests;
    private String bookingDate;

    public Reservation() {
        this.status = ReservationStatus.CONFIRMED;
        this.numberOfGuests = 1;
        this.totalAmount = 0.0;
        this.specialRequests = "None";
        this.bookingDate = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    public Reservation(String reservationId, String guestUsername, String roomNumber, 
                       String checkInDate, String checkOutDate, int numberOfGuests, 
                       ReservationStatus status, double totalAmount, String specialRequests, 
                       String bookingDate) {
        this.reservationId = reservationId;
        this.guestUsername = guestUsername;
        this.roomNumber = roomNumber;
        this.checkInDate = checkInDate;
        this.checkOutDate = checkOutDate;
        this.numberOfGuests = Math.max(1, numberOfGuests);
        this.status = (status != null) ? status : ReservationStatus.CONFIRMED;
        this.totalAmount = Math.max(0.0, totalAmount);
        this.specialRequests = (specialRequests != null && !specialRequests.trim().isEmpty()) ? specialRequests.trim() : "None";
        this.bookingDate = (bookingDate != null && !bookingDate.trim().isEmpty()) ? bookingDate : LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    // --- Date and Stay Calculations ---

    /**
     * Calculates the duration of stay in nights between check-in and check-out.
     */
    public int calculateNights() {
        try {
            if (checkInDate == null || checkOutDate == null) return 1;
            LocalDate in = LocalDate.parse(checkInDate);
            LocalDate out = LocalDate.parse(checkOutDate);
            long days = ChronoUnit.DAYS.between(in, out);
            return (days > 0) ? (int) days : 1;
        } catch (Exception e) {
            return 1; // Fallback to 1 night
        }
    }

    // --- Billable Interface Polymorphic Implementation ---

    @Override
    public double calculateFinalTotal(int nights, double discountFraction) {
        // Base amount is nights multiplied by room price
        double subtotal = this.totalAmount;
        if (discountFraction > 0.0) {
            double discountValue = subtotal * discountFraction;
            subtotal -= discountValue;
        }
        // Round to 2 decimal places
        return Math.round(subtotal * 100.0) / 100.0;
    }

    @Override
    public String getInvoiceBreakdown() {
        int nights = calculateNights();
        return String.format("Reservation [%s] - Room %s: %d night(s), %d guest(s) | Status: %s | Total: $%.2f",
                reservationId, roomNumber, nights, numberOfGuests, status.getLabel(), totalAmount);
    }

    // --- State Transition Methods ---

    public boolean canCheckIn() {
        return this.status == ReservationStatus.CONFIRMED;
    }

    public boolean canCheckOut() {
        return this.status == ReservationStatus.CHECKED_IN;
    }

    public boolean canCancel() {
        return this.status == ReservationStatus.CONFIRMED;
    }

    // --- File Storage Serialization / Deserialization ---

    /**
     * Formats reservation data into a pipe-delimited string for reservations.txt.
     * Format: reservationId|guestUsername|roomNumber|checkInDate|checkOutDate|numberOfGuests|status|totalAmount|specialRequests|bookingDate
     */
    public String toFileString() {
        return String.format("%s|%s|%s|%s|%s|%d|%s|%.2f|%s|%s",
                getReservationId() != null ? getReservationId() : "",
                getGuestUsername() != null ? getGuestUsername() : "",
                getRoomNumber() != null ? getRoomNumber() : "",
                getCheckInDate() != null ? getCheckInDate() : "",
                getCheckOutDate() != null ? getCheckOutDate() : "",
                getNumberOfGuests(),
                getStatus().name(),
                getTotalAmount(),
                getSpecialRequests() != null ? getSpecialRequests().replace("|", " ") : "None",
                getBookingDate() != null ? getBookingDate() : ""
        );
    }

    public static Reservation fromFileString(String line) {
        if (line == null || line.trim().isEmpty()) {
            return null;
        }
        String[] parts = line.split("\\|", -1);
        if (parts.length < 8) {
            return null;
        }

        try {
            String reservationId = parts[0].trim();
            String guestUsername = parts[1].trim();
            String roomNumber = parts[2].trim();
            String checkInDate = parts[3].trim();
            String checkOutDate = parts[4].trim();
            int numberOfGuests = Integer.parseInt(parts[5].trim());
            ReservationStatus status = ReservationStatus.fromString(parts[6].trim());
            double totalAmount = Double.parseDouble(parts[7].trim());
            String specialRequests = (parts.length > 8) ? parts[8].trim() : "None";
            String bookingDate = (parts.length > 9) ? parts[9].trim() : LocalDate.now().toString();

            return new Reservation(reservationId, guestUsername, roomNumber, checkInDate, checkOutDate, 
                    numberOfGuests, status, totalAmount, specialRequests, bookingDate);
        } catch (Exception e) {
            System.err.println("Error parsing reservation line: " + line + " - " + e.getMessage());
            return null;
        }
    }

    // --- Encapsulated Getters and Setters ---

    public String getReservationId() {
        return reservationId;
    }

    public void setReservationId(String reservationId) {
        this.reservationId = reservationId;
    }

    public String getGuestUsername() {
        return guestUsername;
    }

    public void setGuestUsername(String guestUsername) {
        this.guestUsername = guestUsername;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public String getCheckInDate() {
        return checkInDate;
    }

    public void setCheckInDate(String checkInDate) {
        this.checkInDate = checkInDate;
    }

    public String getCheckOutDate() {
        return checkOutDate;
    }

    public void setCheckOutDate(String checkOutDate) {
        this.checkOutDate = checkOutDate;
    }

    public int getNumberOfGuests() {
        return numberOfGuests;
    }

    public void setNumberOfGuests(int numberOfGuests) {
        this.numberOfGuests = Math.max(1, numberOfGuests);
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public void setStatus(ReservationStatus status) {
        if (status != null) {
            this.status = status;
        }
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(double totalAmount) {
        this.totalAmount = Math.max(0.0, totalAmount);
    }

    public String getSpecialRequests() {
        return specialRequests;
    }

    public void setSpecialRequests(String specialRequests) {
        this.specialRequests = specialRequests;
    }

    public String getBookingDate() {
        return bookingDate;
    }

    public void setBookingDate(String bookingDate) {
        this.bookingDate = bookingDate;
    }

    @Override
    public String toString() {
        return "Reservation #" + reservationId + " [Guest: " + guestUsername + ", Room: " + roomNumber + ", Status: " + status + "]";
    }
}
