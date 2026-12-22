package com.hotel.model;

/**
 * Enumeration representing the lifecycle state of a Hotel Room Reservation.
 * Contributed by: Member 3 (Reservation Management & Integration)
 */
public enum ReservationStatus {
    CONFIRMED("Confirmed", "bg-primary"),
    CHECKED_IN("Checked In", "bg-success"),
    CHECKED_OUT("Checked Out", "bg-secondary"),
    CANCELLED("Cancelled", "bg-danger");

    private final String label;
    private final String badgeClass;

    ReservationStatus(String label, String badgeClass) {
        this.label = label;
        this.badgeClass = badgeClass;
    }

    public String getLabel() {
        return label;
    }

    public String getBadgeClass() {
        return badgeClass;
    }

    public static ReservationStatus fromString(String text) {
        if (text == null) return CONFIRMED;
        for (ReservationStatus status : ReservationStatus.values()) {
            if (status.name().equalsIgnoreCase(text.trim()) || status.label.equalsIgnoreCase(text.trim())) {
                return status;
            }
        }
        return CONFIRMED;
    }
}
