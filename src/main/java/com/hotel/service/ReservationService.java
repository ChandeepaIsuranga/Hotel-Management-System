package com.hotel.service;

import com.hotel.model.*;
import com.hotel.util.FileHandler;
import com.hotel.util.ValidationUtil;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service and File Repository for Reservation and Booking Management.
 * Implements Repository<Reservation> demonstrating interface polymorphism.
 * 
 * Satisfies Member 3's Individual Contribution:
 * - Room Reservation Creation (Create)
 * - Reservation Lookup & Search (Read)
 * - Reservation Modification (Update)
 * - Reservation Cancellation & Deletion (Delete)
 * - Integration of Room and User modules
 * - File read/write operations on reservations.txt
 * 
 * Contributed by: Member 3 (Reservation Management & Integration)
 */
public class ReservationService implements Repository<Reservation> {

    public static final String FILE_NAME = "reservations.txt";
    private static ReservationService instance;

    private final RoomService roomService;
    private final UserService userService;

    public ReservationService() {
        this.roomService = RoomService.getInstance();
        this.userService = UserService.getInstance();
        initDefaultReservationsIfEmpty();
        DatabaseSyncService.getInstance().triggerInitialSync();
    }

    public static synchronized ReservationService getInstance() {
        if (instance == null) {
            instance = new ReservationService();
        }
        return instance;
    }

    /**
     * Seeds initial demonstration reservations if reservations.txt is empty.
     */
    private void initDefaultReservationsIfEmpty() {
        List<String> defaultReservations = Arrays.asList(
                "RES-1001|john_doe|201|2026-11-10|2026-11-14|2|CONFIRMED|133000.00|Late evening check-in requested (approx. 9:00 PM)|2026-11-01",
                "RES-1002|chamari_a|301|2026-11-15|2026-11-18|3|CONFIRMED|213750.00|Anniversary arrangement with fresh tropical orchids and Ceylon king coconut welcome|2026-11-02",
                "RES-1003|kamal_perera|101|2026-10-20|2026-10-23|1|CHECKED_OUT|55500.00|Quiet upper floor room requested|2026-10-15",
                "RES-1004|dilshan_f|202|2026-11-05|2026-11-09|2|CHECKED_IN|144400.00|Bandaranaike International Airport (CMB) shuttle transfer arranged|2026-10-28"
        );
        FileHandler.initializeDefaultDataIfEmpty(FILE_NAME, defaultReservations);
    }

    // --- CRUD Operation 1: READ (findAll, findById, search, byGuest) ---

    @Override
    public List<Reservation> findAll() {
        List<String> lines = FileHandler.readAllLines(FILE_NAME);
        List<Reservation> reservations = new ArrayList<>();
        for (String line : lines) {
            Reservation res = Reservation.fromFileString(line);
            if (res != null) {
                reservations.add(res);
            }
        }
        return reservations;
    }

    @Override
    public Reservation findById(String reservationId) {
        if (reservationId == null || reservationId.trim().isEmpty()) {
            return null;
        }
        String cleanId = reservationId.trim();
        for (Reservation r : findAll()) {
            if (cleanId.equalsIgnoreCase(r.getReservationId())) {
                return r;
            }
        }
        return null;
    }

    public List<Reservation> getReservationsByGuest(String username) {
        if (username == null) return new ArrayList<>();
        return findAll().stream()
                .filter(r -> username.equalsIgnoreCase(r.getGuestUsername()))
                .collect(Collectors.toList());
    }

    /**
     * Search reservations by keyword (guest username or room number or ID) and status filter.
     */
    public List<Reservation> searchReservations(String keyword, String statusFilter) {
        List<Reservation> all = findAll();
        return all.stream().filter(r -> {
            boolean matchesKeyword = true;
            if (keyword != null && !keyword.trim().isEmpty()) {
                String k = keyword.trim().toLowerCase();
                matchesKeyword = r.getReservationId().toLowerCase().contains(k) ||
                                 r.getGuestUsername().toLowerCase().contains(k) ||
                                 r.getRoomNumber().toLowerCase().contains(k);
            }

            boolean matchesStatus = true;
            if (statusFilter != null && !statusFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(statusFilter)) {
                matchesStatus = r.getStatus().name().equalsIgnoreCase(statusFilter.trim());
            }

            return matchesKeyword && matchesStatus;
        }).collect(Collectors.toList());
    }

    // --- CRUD Operation 2: CREATE (save / createReservation) ---

    @Override
    public boolean save(Reservation reservation) {
        if (reservation == null) return false;

        // Auto-generate reservation ID if missing
        if (reservation.getReservationId() == null || reservation.getReservationId().trim().isEmpty()) {
            reservation.setReservationId(generateNextReservationId());
        }

        // Validate check-in and check-out dates
        if (!ValidationUtil.isCheckOutAfterCheckIn(reservation.getCheckInDate(), reservation.getCheckOutDate())) {
            System.err.println("Reservation failed: Check-out must be after check-in date.");
            return false;
        }

        // Calculate final total dynamically using polymorphism if not already calculated
        if (reservation.getTotalAmount() <= 0) {
            double calculatedTotal = calculateReservationCost(
                    reservation.getRoomNumber(),
                    reservation.getGuestUsername(),
                    reservation.getCheckInDate(),
                    reservation.getCheckOutDate(),
                    reservation.getNumberOfGuests()
            );
            reservation.setTotalAmount(calculatedTotal);
        }

        boolean saved = FileHandler.appendLine(FILE_NAME, reservation.toFileString());
        if (saved) {
            // Update room availability if confirmed
            if (reservation.getStatus() == ReservationStatus.CONFIRMED || reservation.getStatus() == ReservationStatus.CHECKED_IN) {
                roomService.setRoomAvailability(reservation.getRoomNumber(), false);
            }
            // Real-time synchronization to MySQL Database (phpMyAdmin)
            DatabaseSyncService.getInstance().syncReservation(reservation);
        }
        return saved;
    }

    /**
     * Generates a guaranteed unique reservation ID (e.g. RES-1006).
     */
    public String generateNextReservationId() {
        int max = 1000;
        for (Reservation r : findAll()) {
            if (r.getReservationId() != null && r.getReservationId().toUpperCase().startsWith("RES-")) {
                try {
                    int num = Integer.parseInt(r.getReservationId().substring(4).trim());
                    if (num > max) max = num;
                } catch (NumberFormatException ignored) {}
            }
        }
        return "RES-" + (max + 1);
    }

    // --- CRUD Operation 3: UPDATE ---

    @Override
    public boolean update(Reservation updatedRes) {
        if (updatedRes == null || updatedRes.getReservationId() == null) {
            return false;
        }

        List<Reservation> all = findAll();
        boolean found = false;
        String previousRoomNumber = null;
        List<String> updatedLines = new ArrayList<>();

        for (Reservation existing : all) {
            if (existing.getReservationId().equalsIgnoreCase(updatedRes.getReservationId())) {
                previousRoomNumber = existing.getRoomNumber();
                updatedLines.add(updatedRes.toFileString());
                found = true;
            } else {
                updatedLines.add(existing.toFileString());
            }
        }

        if (found) {
            boolean success = FileHandler.writeAllLines(FILE_NAME, updatedLines);
            if (success) {
                // Free old room if reservation moved to a different room
                if (previousRoomNumber != null && !previousRoomNumber.equalsIgnoreCase(updatedRes.getRoomNumber())) {
                    roomService.setRoomAvailability(previousRoomNumber, true);
                }
                // Update room availability for current room based on status
                if (updatedRes.getStatus() == ReservationStatus.CHECKED_OUT || updatedRes.getStatus() == ReservationStatus.CANCELLED) {
                    roomService.setRoomAvailability(updatedRes.getRoomNumber(), true);
                } else if (updatedRes.getStatus() == ReservationStatus.CONFIRMED || updatedRes.getStatus() == ReservationStatus.CHECKED_IN) {
                    roomService.setRoomAvailability(updatedRes.getRoomNumber(), false);
                }
                // Real-time synchronization to MySQL Database (phpMyAdmin)
                DatabaseSyncService.getInstance().syncReservation(updatedRes);
            }
            return success;
        }
        return false;
    }

    /**
     * Updates reservation lifecycle state (e.g. CHECKED_IN, CHECKED_OUT, CANCELLED).
     */
    public boolean updateStatus(String reservationId, ReservationStatus newStatus) {
        Reservation res = findById(reservationId);
        if (res != null) {
            res.setStatus(newStatus);
            return update(res);
        }
        return false;
    }

    // --- CRUD Operation 4: DELETE (or Cancel) ---

    @Override
    public boolean delete(String reservationId) {
        if (reservationId == null || reservationId.trim().isEmpty()) {
            return false;
        }

        List<Reservation> all = findAll();
        boolean removed = false;
        List<String> retainedLines = new ArrayList<>();
        String roomToFree = null;

        for (Reservation r : all) {
            if (r.getReservationId().equalsIgnoreCase(reservationId.trim())) {
                removed = true;
                roomToFree = r.getRoomNumber();
            } else {
                retainedLines.add(r.toFileString());
            }
        }

        if (removed) {
            boolean success = FileHandler.writeAllLines(FILE_NAME, retainedLines);
            if (success && roomToFree != null) {
                roomService.setRoomAvailability(roomToFree, true);
            }
            // Real-time synchronization to MySQL Database (phpMyAdmin)
            DatabaseSyncService.getInstance().deleteReservation(reservationId);
            return success;
        }
        return false;
    }

    // --- Polymorphic Billing and Rate Calculation ---

    /**
     * Demonstrates Polymorphism across all 3 modules:
     * - Uses polymorphic Room.calculateNightlyRate(...) from Member 2
     * - Uses polymorphic GuestUser.calculateDiscountRate() from Member 1
     * - Implements Billable calculation in Member 3
     */
    public double calculateReservationCost(String roomNumber, String username, String checkIn, String checkOut, int guests) {
        Room room = roomService.findById(roomNumber);
        if (room == null) return 0.0;

        Reservation temp = new Reservation();
        temp.setCheckInDate(checkIn);
        temp.setCheckOutDate(checkOut);
        int nights = temp.calculateNights();

        // Check if peak season (e.g., Nov, Dec, Jan, July, August)
        boolean isPeak = false;
        try {
            LocalDate inDate = LocalDate.parse(checkIn);
            int month = inDate.getMonthValue();
            isPeak = (month == 11 || month == 12 || month == 1 || month == 7 || month == 8);
        } catch (Exception ignored) {}

        // 1. Polymorphic room rate calculation (Standard vs Deluxe vs Suite)
        double nightlyRate = room.calculateNightlyRate(guests, isPeak);
        double subtotal = nightlyRate * nights;

        // 2. Polymorphic loyalty discount calculation if user is a GuestUser
        double discountFraction = 0.0;
        User user = userService.findById(username);
        if (user instanceof GuestUser) {
            GuestUser guest = (GuestUser) user;
            discountFraction = guest.calculateDiscountRate();
        }

        temp.setTotalAmount(subtotal);
        return temp.calculateFinalTotal(nights, discountFraction);
    }
}
