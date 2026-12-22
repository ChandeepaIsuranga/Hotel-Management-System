package com.hotel.service;

import com.hotel.model.GuestUser;
import com.hotel.model.Reservation;
import com.hotel.model.ReservationStatus;
import com.hotel.model.Room;
import com.hotel.model.RoomType;
import com.hotel.model.User;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service that integrates data and telemetry from all three member modules.
 * Prepares system-wide dashboard analytics.
 * 
 * Contributed by: Member 3 (System Integration)
 */
public class DashboardStatsService {

    private final UserService userService;
    private final RoomService roomService;
    private final ReservationService reservationService;

    public DashboardStatsService() {
        this.userService = UserService.getInstance();
        this.roomService = RoomService.getInstance();
        this.reservationService = ReservationService.getInstance();
    }

    public Map<String, Object> getSystemMetrics() {
        Map<String, Object> stats = new HashMap<>();

        // User metrics (Member 1)
        List<User> users = userService.findAll();
        long totalUsers = users.size();
        long activeUsers = users.stream().filter(User::isActive).count();
        long guestCount = users.stream().filter(u -> "GUEST".equalsIgnoreCase(u.getRole())).count();
        long staffCount = users.stream().filter(User::isStaff).count();

        // Room metrics (Member 2)
        List<Room> rooms = roomService.findAll();
        long totalRooms = rooms.size();
        long availableRooms = rooms.stream().filter(Room::isAvailable).count();
        long occupiedRooms = totalRooms - availableRooms;
        double occupancyRate = (totalRooms > 0) ? ((double) occupiedRooms / totalRooms) * 100.0 : 0.0;

        // Reservation metrics (Member 3)
        List<Reservation> reservations = reservationService.findAll();
        long totalReservations = reservations.size();
        long confirmedReservations = reservations.stream().filter(r -> r.getStatus() == ReservationStatus.CONFIRMED).count();
        long activeCheckedIn = reservations.stream().filter(r -> r.getStatus() == ReservationStatus.CHECKED_IN).count();
        long completedReservations = reservations.stream().filter(r -> r.getStatus() == ReservationStatus.CHECKED_OUT).count();
        long cancelledReservations = reservations.stream().filter(r -> r.getStatus() == ReservationStatus.CANCELLED).count();

        double totalRevenue = reservations.stream()
                .filter(r -> r.getStatus() != ReservationStatus.CANCELLED)
                .mapToDouble(Reservation::getTotalAmount)
                .sum();

        stats.put("totalUsers", totalUsers);
        stats.put("activeUsers", activeUsers);
        stats.put("guestCount", guestCount);
        stats.put("staffCount", staffCount);

        stats.put("totalRooms", totalRooms);
        stats.put("availableRooms", availableRooms);
        stats.put("occupiedRooms", occupiedRooms);
        stats.put("occupancyRate", Math.round(occupancyRate * 10.0) / 10.0);

        stats.put("totalReservations", totalReservations);
        stats.put("confirmedReservations", confirmedReservations);
        stats.put("activeCheckedIn", activeCheckedIn);
        stats.put("completedReservations", completedReservations);
        stats.put("cancelledReservations", cancelledReservations);
        stats.put("totalRevenue", Math.round(totalRevenue * 100.0) / 100.0);

        stats.put("standardRooms", rooms.stream().filter(r -> r.getRoomType() == RoomType.STANDARD).count());
        stats.put("deluxeRooms", rooms.stream().filter(r -> r.getRoomType() == RoomType.DELUXE).count());
        stats.put("suiteRooms", rooms.stream().filter(r -> r.getRoomType() == RoomType.SUITE).count());

        return stats;
    }

    /**
     * Generates personalized analytics specific to a logged-in guest user.
     */
    public Map<String, Object> getGuestMetrics(User user) {
        Map<String, Object> stats = new HashMap<>();
        String username = (user != null) ? user.getUsername() : "";

        List<Reservation> myReservations = reservationService.getReservationsByGuest(username);
        long myTotalBookings = myReservations.size();
        long myActiveStays = myReservations.stream()
                .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.CHECKED_IN)
                .count();
        long myCompletedStays = myReservations.stream()
                .filter(r -> r.getStatus() == ReservationStatus.CHECKED_OUT)
                .count();
        double myTotalSpent = myReservations.stream()
                .filter(r -> r.getStatus() != ReservationStatus.CANCELLED)
                .mapToDouble(Reservation::getTotalAmount)
                .sum();

        List<Room> rooms = roomService.findAll();
        long availableRooms = rooms.stream().filter(Room::isAvailable).count();

        String loyaltyTier = (user instanceof GuestUser) ? ((GuestUser) user).getLoyaltyTier() : "MEMBER";
        long discountPercent = (user instanceof GuestUser) ? Math.round(((GuestUser) user).calculateDiscountRate() * 100) : 0;
        int loyaltyPoints = (user != null) ? user.getLoyaltyPoints() : 0;

        stats.put("myTotalBookings", myTotalBookings);
        stats.put("myActiveStays", myActiveStays);
        stats.put("myCompletedStays", myCompletedStays);
        stats.put("myTotalSpent", Math.round(myTotalSpent * 100.0) / 100.0);
        stats.put("availableRooms", availableRooms);
        stats.put("totalRooms", rooms.size());
        stats.put("loyaltyTier", loyaltyTier);
        stats.put("discountPercent", discountPercent);
        stats.put("loyaltyPoints", loyaltyPoints);

        return stats;
    }
}
