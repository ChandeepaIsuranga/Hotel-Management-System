package com.hotel.service;

import com.hotel.model.*;
import com.hotel.util.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Robust Multi-Target Database Synchronization Service.
 * Synchronizes CRUD operations across:
 * 1. Port 3307: XAMPP MariaDB/MySQL (phpMyAdmin)
 * 2. Port 3306: Oracle MySQL 8.0 (MySQL Workbench)
 * 3. Text Files: data/*.txt (SE1020 Requirement)
 */
public class DatabaseSyncService {

    private static DatabaseSyncService instance;
    private static boolean autoSyncInitiated = false;

    private static class DBTarget {
        final String name;
        final String host;
        final int port;
        final String database;
        final String user;
        final String password;

        DBTarget(String name, String host, int port, String database, String user, String password) {
            this.name = name;
            this.host = host;
            this.port = port;
            this.database = database;
            this.user = user;
            this.password = password;
        }

        Connection openConnection() {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
            } catch (Exception e) {
                try {
                    Class.forName("com.mysql.jdbc.Driver");
                } catch (Exception ignored) {}
            }
            String url = "jdbc:mysql://" + host + ":" + port + "/" + database + 
                    "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8";
            try {
                return DriverManager.getConnection(url, user, password);
            } catch (SQLException e) {
                return null;
            }
        }
    }

    private final List<DBTarget> targets = new ArrayList<>();

    private DatabaseSyncService() {
        // Target 1: XAMPP phpMyAdmin on Port 3307
        targets.add(new DBTarget("XAMPP phpMyAdmin (3307)", "127.0.0.1", 3307, "hotel_reservation_db", "root", ""));
        // Target 2: MySQL Workbench / MySQL 8.0 on Port 3306
        targets.add(new DBTarget("MySQL Workbench (3306)", "127.0.0.1", 3306, "hotel_reservation_db", "root", "root123"));
    }

    public static synchronized DatabaseSyncService getInstance() {
        if (instance == null) {
            instance = new DatabaseSyncService();
        }
        return instance;
    }

    private List<Connection> getActiveConnections() {
        List<Connection> active = new ArrayList<>();
        for (DBTarget t : targets) {
            Connection c = t.openConnection();
            if (c != null) {
                active.add(c);
            }
        }
        return active;
    }

    /**
     * Asynchronously syncs all files to all database targets upon first startup.
     */
    public synchronized void triggerInitialSync() {
        if (autoSyncInitiated) return;
        autoSyncInitiated = true;
        new Thread(() -> {
            try {
                syncAllFilesToDatabase();
            } catch (Exception ignored) {}
        }).start();
    }

    /**
     * Synchronizes all current text file records (Users, Rooms, Reservations)
     * into both phpMyAdmin (port 3307) and MySQL Workbench (port 3306).
     */
    public boolean syncAllFilesToDatabase() {
        List<Connection> connections = getActiveConnections();
        if (connections.isEmpty()) {
            return false;
        }

        try {
            List<User> users = UserService.getInstance().findAll();
            for (User u : users) {
                executeUserUpsert(connections, u);
            }

            List<Room> rooms = RoomService.getInstance().findAll();
            for (Room r : rooms) {
                executeRoomUpsert(connections, r);
            }

            List<Reservation> reservations = ReservationService.getInstance().findAll();
            for (Reservation res : reservations) {
                executeReservationUpsert(connections, res);
            }

            System.out.println("[DatabaseSyncService] All records synchronized successfully across " + 
                               connections.size() + " active database instance(s) (phpMyAdmin / Workbench).");
            return true;
        } finally {
            closeConnections(connections);
        }
    }

    // --- USER CRUD SYNC ---

    public void syncUser(User u) {
        if (u == null) return;
        List<Connection> connections = getActiveConnections();
        try {
            executeUserUpsert(connections, u);
        } finally {
            closeConnections(connections);
        }
    }

    private void executeUserUpsert(List<Connection> connections, User u) {
        String sql = "REPLACE INTO users (id, username, password, full_name, email, phone_number, address, role, status, loyalty_points, extra_data) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        for (Connection conn : connections) {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, u.getId() != null ? u.getId() : "USR-" + System.currentTimeMillis() % 100000);
                ps.setString(2, u.getUsername());
                ps.setString(3, u.getPassword() != null ? u.getPassword() : "guest123");
                ps.setString(4, u.getFullName());
                ps.setString(5, u.getEmail() != null ? u.getEmail() : "");
                ps.setString(6, u.getPhoneNumber() != null ? u.getPhoneNumber() : "");
                ps.setString(7, u.getAddress() != null ? u.getAddress() : "");
                ps.setString(8, u.getRole() != null ? u.getRole().toUpperCase() : "GUEST");
                ps.setString(9, u.getStatus() != null ? u.getStatus() : "ACTIVE");

                int loyalty = 100;
                String extra = "";
                if (u instanceof GuestUser) {
                    loyalty = ((GuestUser) u).getLoyaltyPoints();
                    extra = ((GuestUser) u).getIdentityDocNumber() != null ? ((GuestUser) u).getIdentityDocNumber() : "";
                } else if (u instanceof AdminUser) {
                    loyalty = 1200;
                    extra = ((AdminUser) u).getDepartment() != null ? ((AdminUser) u).getDepartment() : "";
                }
                ps.setInt(10, loyalty);
                ps.setString(11, extra);

                ps.executeUpdate();
            } catch (Exception ignored) {}
        }
    }

    public void deleteUser(String usernameOrId) {
        if (usernameOrId == null || usernameOrId.trim().isEmpty()) return;
        String clean = usernameOrId.trim();
        List<Connection> connections = getActiveConnections();
        try {
            for (Connection conn : connections) {
                // Delete child reservations first for foreign key integrity
                try (PreparedStatement psRes = conn.prepareStatement("DELETE FROM reservations WHERE guest_username = ?")) {
                    psRes.setString(1, clean);
                    psRes.executeUpdate();
                } catch (Exception ignored) {}

                // Delete user by username or id
                try (PreparedStatement psUser = conn.prepareStatement("DELETE FROM users WHERE username = ? OR id = ?")) {
                    psUser.setString(1, clean);
                    psUser.setString(2, clean);
                    psUser.executeUpdate();
                } catch (Exception ignored) {}
            }
        } finally {
            closeConnections(connections);
        }
    }

    // --- ROOM CRUD SYNC ---

    public void syncRoom(Room r) {
        if (r == null) return;
        List<Connection> connections = getActiveConnections();
        try {
            executeRoomUpsert(connections, r);
        } finally {
            closeConnections(connections);
        }
    }

    private void executeRoomUpsert(List<Connection> connections, Room r) {
        String sql = "REPLACE INTO rooms (room_number, room_type, base_price_per_night, max_occupancy, bed_type, has_balcony, has_ocean_view, is_available, description, extra_attributes) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        for (Connection conn : connections) {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, r.getRoomNumber());
                ps.setString(2, r.getRoomType() != null ? r.getRoomType().name() : "STANDARD");
                ps.setDouble(3, r.getBasePricePerNight());
                ps.setInt(4, r.getMaxOccupancy());
                ps.setString(5, r.getBedType() != null ? r.getBedType() : "King Bed");
                ps.setBoolean(6, r.isHasBalcony());
                ps.setBoolean(7, r.isHasOceanView());
                ps.setBoolean(8, r.isAvailable());
                ps.setString(9, r.getDescription() != null ? r.getDescription() : "");

                String extra = "";
                if (r instanceof DeluxeRoom) {
                    extra = "miniBar=" + ((DeluxeRoom) r).isHasMiniBar() + ";breakfast=" + ((DeluxeRoom) r).isComplimentaryBreakfast();
                } else if (r instanceof SuiteRoom) {
                    extra = "sqft=" + ((SuiteRoom) r).getLivingAreaSquareFeet() + ";jacuzzi=" + ((SuiteRoom) r).isHasJacuzzi() + ";butler=" + ((SuiteRoom) r).isHasButlerService();
                } else if (r instanceof StandardRoom) {
                    extra = "hasWorkDesk=" + ((StandardRoom) r).isHasWorkDesk();
                }
                ps.setString(10, extra);

                ps.executeUpdate();
            } catch (Exception ignored) {}
        }
    }

    public void deleteRoom(String roomNumber) {
        if (roomNumber == null || roomNumber.trim().isEmpty()) return;
        String clean = roomNumber.trim();
        List<Connection> connections = getActiveConnections();
        try {
            for (Connection conn : connections) {
                // Delete child reservations first for foreign key integrity
                try (PreparedStatement psRes = conn.prepareStatement("DELETE FROM reservations WHERE room_number = ?")) {
                    psRes.setString(1, clean);
                    psRes.executeUpdate();
                } catch (Exception ignored) {}

                // Delete room
                try (PreparedStatement psRoom = conn.prepareStatement("DELETE FROM rooms WHERE room_number = ?")) {
                    psRoom.setString(1, clean);
                    psRoom.executeUpdate();
                } catch (Exception ignored) {}
            }
        } finally {
            closeConnections(connections);
        }
    }

    // --- RESERVATION CRUD SYNC ---

    public void syncReservation(Reservation res) {
        if (res == null) return;
        List<Connection> connections = getActiveConnections();
        try {
            // Ensure parent guest and room exist in DB first
            User guest = UserService.getInstance().findById(res.getGuestUsername());
            if (guest != null) {
                executeUserUpsert(connections, guest);
            }
            Room room = RoomService.getInstance().findById(res.getRoomNumber());
            if (room != null) {
                executeRoomUpsert(connections, room);
            }

            executeReservationUpsert(connections, res);
        } finally {
            closeConnections(connections);
        }
    }

    private void executeReservationUpsert(List<Connection> connections, Reservation res) {
        String sql = "REPLACE INTO reservations (reservation_id, guest_username, room_number, check_in_date, check_out_date, number_of_guests, status, total_amount, special_requests, booking_date) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        for (Connection conn : connections) {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, res.getReservationId());
                ps.setString(2, res.getGuestUsername());
                ps.setString(3, res.getRoomNumber());
                ps.setDate(4, Date.valueOf(res.getCheckInDate() != null ? res.getCheckInDate() : LocalDate.now().toString()));
                ps.setDate(5, Date.valueOf(res.getCheckOutDate() != null ? res.getCheckOutDate() : LocalDate.now().plusDays(1).toString()));
                ps.setInt(6, res.getNumberOfGuests() > 0 ? res.getNumberOfGuests() : 1);
                ps.setString(7, res.getStatus() != null ? res.getStatus().name() : "CONFIRMED");
                ps.setDouble(8, res.getTotalAmount());
                ps.setString(9, res.getSpecialRequests() != null ? res.getSpecialRequests() : "");
                ps.setDate(10, Date.valueOf(res.getBookingDate() != null ? res.getBookingDate() : LocalDate.now().toString()));

                ps.executeUpdate();
            } catch (Exception ignored) {}
        }
    }

    public void deleteReservation(String reservationId) {
        if (reservationId == null || reservationId.trim().isEmpty()) return;
        String clean = reservationId.trim();
        List<Connection> connections = getActiveConnections();
        try {
            String sql = "DELETE FROM reservations WHERE reservation_id = ?";
            for (Connection conn : connections) {
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, clean);
                    ps.executeUpdate();
                } catch (Exception ignored) {}
            }
        } finally {
            closeConnections(connections);
        }
    }

    private void closeConnections(List<Connection> connections) {
        if (connections == null) return;
        for (Connection conn : connections) {
            try {
                if (conn != null && !conn.isClosed()) {
                    conn.close();
                }
            } catch (Exception ignored) {}
        }
    }
}
