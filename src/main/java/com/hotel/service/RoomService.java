package com.hotel.service;

import com.hotel.model.*;
import com.hotel.util.FileHandler;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service and File Repository for Room Management.
 * Implements Repository<Room> demonstrating interface polymorphism.
 * 
 * Satisfies Member 2's Individual Contribution:
 * - Room Creation (Create)
 * - Room Browsing & Filtering (Read)
 * - Room Modification (Update)
 * - Room Removal (Delete)
 * - File read/write operations on rooms.txt
 * 
 * Contributed by: Member 2 (Room Management Module)
 */
public class RoomService implements Repository<Room> {

    public static final String FILE_NAME = "rooms.txt";
    private static RoomService instance;

    public RoomService() {
        initDefaultRoomsIfEmpty();
    }

    public static synchronized RoomService getInstance() {
        if (instance == null) {
            instance = new RoomService();
        }
        return instance;
    }

    /**
     * Seeds initial demonstration rooms if rooms.txt is empty.
     */
    private void initDefaultRoomsIfEmpty() {
        List<String> defaultRooms = Arrays.asList(
                "101|STANDARD|18500.00|2|Queen Bed|false|false|true|Elegant standard room overlooking tranquil tropical garden courtyard in Colombo.|hasWorkDesk=true",
                "102|STANDARD|18500.00|2|Twin Beds|false|false|true|Modern twin-bed standard room ideal for business colleagues or family travelers.|hasWorkDesk=true",
                "103|STANDARD|21000.00|3|Triple Single|true|false|true|Spacious standard family room with private courtyard balcony and desk.|hasWorkDesk=true",
                "201|DELUXE|35000.00|2|King Bed|true|true|true|Luxury oceanfront deluxe room with panoramic Indian Ocean balcony and mini-bar.|miniBar=true;breakfast=true",
                "202|DELUXE|38000.00|3|King + Daybed|true|true|false|Premium sunset ocean-view deluxe room with marble ensuite bathroom and complimentary buffet breakfast.|miniBar=true;breakfast=true",
                "203|DELUXE|32000.00|2|King Bed|true|false|true|Deluxe tropical garden and pool view retreat with custom Ceylon tea station.|miniBar=true;breakfast=true",
                "301|SUITE|75000.00|4|Presidential King|true|true|true|Grand Presidential Suite featuring master bedroom, living lounge, heated private jacuzzi and 24/7 dedicated butler service.|sqft=1100;jacuzzi=true;butler=true",
                "302|SUITE|65000.00|4|King + Queen Sofa|true|true|true|Executive Penthouse Suite with oceanfront sun terrace, private dining area, and personal butler.|sqft=900;jacuzzi=true;butler=true"
        );
        FileHandler.initializeDefaultDataIfEmpty(FILE_NAME, defaultRooms);
    }

    // --- CRUD Operation 1: READ (findAll, findById, searchRooms, getAvailableRooms) ---

    @Override
    public List<Room> findAll() {
        List<String> lines = FileHandler.readAllLines(FILE_NAME);
        List<Room> rooms = new ArrayList<>();
        for (String line : lines) {
            Room room = Room.fromFileString(line);
            if (room != null) {
                rooms.add(room);
            }
        }
        return rooms;
    }

    @Override
    public Room findById(String roomNumber) {
        if (roomNumber == null || roomNumber.trim().isEmpty()) {
            return null;
        }
        String cleanNum = roomNumber.trim();
        for (Room r : findAll()) {
            if (cleanNum.equalsIgnoreCase(r.getRoomNumber())) {
                return r;
            }
        }
        return null;
    }

    public List<Room> getAvailableRooms() {
        return findAll().stream().filter(Room::isAvailable).collect(Collectors.toList());
    }

    /**
     * Advanced multi-criteria search and filter for rooms.
     */
    public List<Room> searchRooms(String type, Boolean availableOnly, Double maxPrice, String keyword) {
        List<Room> all = findAll();
        return all.stream().filter(r -> {
            boolean matchesType = true;
            if (type != null && !type.trim().isEmpty() && !"ALL".equalsIgnoreCase(type)) {
                matchesType = r.getRoomType().name().equalsIgnoreCase(type.trim());
            }

            boolean matchesAvail = true;
            if (availableOnly != null && availableOnly) {
                matchesAvail = r.isAvailable();
            }

            boolean matchesPrice = true;
            if (maxPrice != null && maxPrice > 0) {
                matchesPrice = r.getBasePricePerNight() <= maxPrice;
            }

            boolean matchesKeyword = true;
            if (keyword != null && !keyword.trim().isEmpty()) {
                String k = keyword.trim().toLowerCase();
                matchesKeyword = r.getRoomNumber().toLowerCase().contains(k) ||
                                 (r.getDescription() != null && r.getDescription().toLowerCase().contains(k)) ||
                                 (r.getBedType() != null && r.getBedType().toLowerCase().contains(k));
            }

            return matchesType && matchesAvail && matchesPrice && matchesKeyword;
        }).collect(Collectors.toList());
    }

    // --- CRUD Operation 2: CREATE (save / addRoom) ---

    @Override
    public boolean save(Room room) {
        if (room == null || room.getRoomNumber() == null || room.getRoomNumber().trim().isEmpty()) {
            return false;
        }

        // Check duplicate room number
        if (findById(room.getRoomNumber()) != null) {
            System.err.println("Room creation failed: Room #" + room.getRoomNumber() + " already exists.");
            return false;
        }

        boolean saved = FileHandler.appendLine(FILE_NAME, room.toFileString());
        if (saved) {
            DatabaseSyncService.getInstance().syncRoom(room);
        }
        return saved;
    }

    // --- CRUD Operation 3: UPDATE ---

    @Override
    public boolean update(Room updatedRoom) {
        if (updatedRoom == null || updatedRoom.getRoomNumber() == null) {
            return false;
        }

        List<Room> allRooms = findAll();
        boolean found = false;
        List<String> updatedLines = new ArrayList<>();

        for (Room existing : allRooms) {
            if (existing.getRoomNumber().equalsIgnoreCase(updatedRoom.getRoomNumber())) {
                updatedLines.add(updatedRoom.toFileString());
                found = true;
            } else {
                updatedLines.add(existing.toFileString());
            }
        }

        if (found) {
            boolean success = FileHandler.writeAllLines(FILE_NAME, updatedLines);
            if (success) {
                DatabaseSyncService.getInstance().syncRoom(updatedRoom);
            }
            return success;
        }
        return false;
    }

    /**
     * Updates only the availability flag of a room (used when a reservation is confirmed or checked out).
     */
    public boolean setRoomAvailability(String roomNumber, boolean isAvailable) {
        Room room = findById(roomNumber);
        if (room != null) {
            room.setAvailable(isAvailable);
            return update(room);
        }
        return false;
    }

    // --- CRUD Operation 4: DELETE ---

    @Override
    public boolean delete(String roomNumber) {
        if (roomNumber == null || roomNumber.trim().isEmpty()) {
            return false;
        }

        List<Room> allRooms = findAll();
        boolean removed = false;
        List<String> retainedLines = new ArrayList<>();

        for (Room r : allRooms) {
            if (r.getRoomNumber().equalsIgnoreCase(roomNumber.trim())) {
                removed = true;
            } else {
                retainedLines.add(r.toFileString());
            }
        }

        if (removed) {
            boolean success = FileHandler.writeAllLines(FILE_NAME, retainedLines);
            if (success) {
                DatabaseSyncService.getInstance().deleteRoom(roomNumber);
            }
            return success;
        }
        return false;
    }
}
