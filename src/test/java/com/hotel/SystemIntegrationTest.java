package com.hotel;

import com.hotel.model.*;
import com.hotel.service.*;
import com.hotel.util.FileHandler;
import com.hotel.util.ValidationUtil;

import java.util.List;
import java.util.Map;

/**
 * Automated System Integration and Verification Test Suite.
 * Programmatically exercises and asserts:
 * 1. File read/write operations and file data persistence.
 * 2. Member 1 User CRUD operations (Create, Read, Update, Delete).
 * 3. Member 2 Room CRUD operations (Create, Read, Update, Delete).
 * 4. Member 3 Reservation CRUD operations (Create, Read, Update, Delete).
 * 5. Object-Oriented Principles: Encapsulation, Inheritance, Polymorphism.
 * 6. Cross-module integration and dashboard metric aggregation.
 * 
 * Contributed by: Member 3 (System Integration & Verification)
 */
public class SystemIntegrationTest {

    private static int testsPassed = 0;
    private static int testsTotal = 0;

    public static void main(String[] args) {
        System.out.println("===============================================================================");
        System.out.println("  SE1020 - HOTEL ROOM RESERVATION SYSTEM: COMPREHENSIVE VERIFICATION SUITE");
        System.out.println("===============================================================================");
        System.out.printf("%-10s | %-25s | %-30s | %-6s%n", "TEST ID", "MODULE / FEATURE", "SCENARIO", "STATUS");
        System.out.println("-------------------------------------------------------------------------------");

        testValidationUtils();
        testFileHandler();
        testMember1UserManagement();
        testMember2RoomManagement();
        testMember3ReservationManagement();
        testObjectOrientedPrinciples();
        testSystemIntegrationAndMetrics();

        System.out.println("===============================================================================");
        System.out.println("  VERIFICATION SUMMARY: " + testsPassed + " / " + testsTotal + " TESTS PASSED");
        if (testsPassed == testsTotal) {
            System.out.println("  RESULT: >>> ALL TESTS PASSED SUCCESSFULLY! 100% COMPLIANT WITH SPEC <<<");
        } else {
            System.err.println("  RESULT: >>> SOME TESTS FAILED! <<<");
        }
        System.out.println("===============================================================================");

        if (testsPassed != testsTotal) {
            System.exit(1);
        }
    }

    private static void assertTest(String testId, String module, String scenario, boolean condition) {
        testsTotal++;
        if (condition) {
            testsPassed++;
            System.out.printf("%-10s | %-25s | %-30s | [PASS]%n", testId, module, scenario);
        } else {
            System.err.printf("%-10s | %-25s | %-30s | [FAIL]%n", testId, module, scenario);
        }
    }

    // --- 1. Validation Tests ---
    private static void testValidationUtils() {
        assertTest("TC-VAL-01", "Validation Utility", "Valid email regex check", 
                ValidationUtil.isValidEmail("john.doe@hotel.com") && !ValidationUtil.isValidEmail("invalid-email"));

        assertTest("TC-VAL-02", "Validation Utility", "Username format check", 
                ValidationUtil.isValidUsername("guest_user1") && !ValidationUtil.isValidUsername("ab"));

        assertTest("TC-VAL-03", "Validation Utility", "Check-out after check-in date", 
                ValidationUtil.isCheckOutAfterCheckIn("2026-11-10", "2026-11-15") && 
                !ValidationUtil.isCheckOutAfterCheckIn("2026-11-15", "2026-11-10"));
    }

    // --- 2. File Handling Tests ---
    private static void testFileHandler() {
        String testFile = "test_persistence.txt";
        FileHandler.appendLine(testFile, "LINE_1|SAMPLE_DATA");
        List<String> readLines = FileHandler.readAllLines(testFile);
        boolean readSuccess = !readLines.isEmpty() && readLines.get(readLines.size() - 1).contains("SAMPLE_DATA");
        assertTest("TC-FILE-01", "File Handling", "File read & append write", readSuccess);

        // Cleanup test file
        FileHandler.writeAllLines(testFile, java.util.Collections.emptyList());
    }

    // --- 3. Member 1 User Management Tests ---
    private static void testMember1UserManagement() {
        UserService userService = UserService.getInstance();

        // Read initial
        List<User> initialUsers = userService.findAll();
        assertTest("TC-U-01", "M1: User Management", "Read all users from file", !initialUsers.isEmpty());

        // Create new user
        String testUser = "testguest_" + (System.currentTimeMillis() % 1000);
        GuestUser newGuest = new GuestUser("USR-999", testUser, "secretPass1", "Alice Wonder", 
                "alice@wonder.com", "+94-770001122", "Colombo", "ACTIVE", 350, "PASSPORT-ALICE-123");
        boolean created = userService.save(newGuest);
        assertTest("TC-U-02", "M1: User Management", "Create/Register new Guest user", created);

        // Read specific user
        User foundUser = userService.findById(testUser);
        assertTest("TC-U-03", "M1: User Management", "Read/Find user by username", 
                foundUser != null && "Alice Wonder".equals(foundUser.getFullName()));

        // Update user
        foundUser.setFullName("Alice Wonderland Updated");
        foundUser.setAddress("Kandy Royal Road");
        boolean updated = userService.update(foundUser);
        User verifiedUpdate = userService.findById(testUser);
        assertTest("TC-U-04", "M1: User Management", "Update user profile details", 
                updated && verifiedUpdate != null && "Alice Wonderland Updated".equals(verifiedUpdate.getFullName()));

        // Delete user
        boolean deleted = userService.delete(testUser);
        User verifiedDeleted = userService.findById(testUser);
        assertTest("TC-U-05", "M1: User Management", "Delete user from storage", 
                deleted && verifiedDeleted == null);

        // Search users
        List<User> searchResults = userService.searchUsers("admin", "ADMIN");
        assertTest("TC-U-06", "M1: User Management", "Search users by query and role", 
                !searchResults.isEmpty() && "admin".equalsIgnoreCase(searchResults.get(0).getUsername()));
    }

    // --- 4. Member 2 Room Management Tests ---
    private static void testMember2RoomManagement() {
        RoomService roomService = RoomService.getInstance();

        // Read all rooms
        List<Room> initialRooms = roomService.findAll();
        assertTest("TC-R-01", "M2: Room Management", "Read all rooms from file", !initialRooms.isEmpty());

        // Create new room (SuiteRoom)
        String testRoomNum = "999";
        SuiteRoom testSuite = new SuiteRoom(testRoomNum, 350.0, 4, "Presidential King", 
                true, true, true, "Spectacular test penthouse suite", 1200, true, true);
        boolean roomCreated = roomService.save(testSuite);
        assertTest("TC-R-02", "M2: Room Management", "Create new Suite Room", roomCreated);

        // Find room by number
        Room foundRoom = roomService.findById(testRoomNum);
        assertTest("TC-R-03", "M2: Room Management", "Find room by room number", 
                foundRoom != null && foundRoom.getBasePricePerNight() == 350.0);

        // Update room details
        foundRoom.setBasePricePerNight(380.0);
        foundRoom.setDescription("Updated luxury description");
        boolean roomUpdated = roomService.update(foundRoom);
        Room verifiedRoom = roomService.findById(testRoomNum);
        assertTest("TC-R-04", "M2: Room Management", "Update room price and details", 
                roomUpdated && verifiedRoom != null && verifiedRoom.getBasePricePerNight() == 380.0);

        // Delete room
        boolean roomDeleted = roomService.delete(testRoomNum);
        Room verifiedDeletedRoom = roomService.findById(testRoomNum);
        assertTest("TC-R-05", "M2: Room Management", "Delete room from inventory", 
                roomDeleted && verifiedDeletedRoom == null);

        // Search rooms filter
        List<Room> deluxeRooms = roomService.searchRooms("DELUXE", null, null, null);
        assertTest("TC-R-06", "M2: Room Management", "Filter rooms by RoomType", 
                !deluxeRooms.isEmpty() && deluxeRooms.get(0).getRoomType() == RoomType.DELUXE);
    }

    // --- 5. Member 3 Reservation Management Tests ---
    private static void testMember3ReservationManagement() {
        ReservationService resService = ReservationService.getInstance();
        RoomService roomService = RoomService.getInstance();

        // Read all reservations
        List<Reservation> initialRes = resService.findAll();
        assertTest("TC-RES-01", "M3: Reservations", "Read all bookings from file", !initialRes.isEmpty());

        // Create new reservation
        String testResId = "RES-9999";
        Reservation newRes = new Reservation(testResId, "john_doe", "102", "2026-12-01", "2026-12-05", 
                2, ReservationStatus.CONFIRMED, 340.0, "Quiet room requested", "2026-11-07");
        boolean resCreated = resService.save(newRes);
        assertTest("TC-RES-02", "M3: Reservations", "Create new booking", resCreated);

        // Verify room availability was updated automatically
        Room room102 = roomService.findById("102");
        assertTest("TC-RES-03", "M3: Reservations", "Auto-lock room on booking", 
                room102 != null && !room102.isAvailable());

        // Find reservation
        Reservation foundRes = resService.findById(testResId);
        assertTest("TC-RES-04", "M3: Reservations", "Find reservation by ID", 
                foundRes != null && "john_doe".equals(foundRes.getGuestUsername()));

        // Update reservation status to CHECKED_IN
        boolean statusUpdated = resService.updateStatus(testResId, ReservationStatus.CHECKED_IN);
        Reservation verifiedRes = resService.findById(testResId);
        assertTest("TC-RES-05", "M3: Reservations", "Update booking status (Check-In)", 
                statusUpdated && verifiedRes.getStatus() == ReservationStatus.CHECKED_IN);

        // Delete/Cancel reservation and verify room unlocked
        boolean resDeleted = resService.delete(testResId);
        Room room102After = roomService.findById("102");
        assertTest("TC-RES-06", "M3: Reservations", "Delete booking & unlock room", 
                resDeleted && room102After != null && room102After.isAvailable());
    }

    // --- 6. Object-Oriented Principles Tests ---
    private static void testObjectOrientedPrinciples() {
        // A. Encapsulation: getters/setters protect state
        User u = new User();
        u.setLoyaltyPoints(-50); // should not be negative
        assertTest("TC-OOP-01", "Encapsulation", "Encapsulation: bounds checking", u.getLoyaltyPoints() >= 0);

        // B. Inheritance: Person -> User -> GuestUser / AdminUser
        AdminUser admin = new AdminUser("1", "admin1", "pass", "Admin", "a@h.com", "+94", "Colombo", "ACTIVE", 100, "HQ");
        assertTest("TC-OOP-02", "Inheritance", "Multi-level User inheritance", 
                (admin instanceof User) && (admin instanceof Person));

        StandardRoom std = new StandardRoom("101", 100.0, 2, "Queen", false, false, true, "Std", true);
        DeluxeRoom del = new DeluxeRoom("201", 100.0, 2, "King", true, true, true, "Del", true, true);
        SuiteRoom sui = new SuiteRoom("301", 100.0, 2, "King", true, true, true, "Sui", 900, true, true);
        assertTest("TC-OOP-03", "Inheritance", "Room hierarchy inheritance", 
                (std instanceof Room) && (del instanceof Room) && (sui instanceof Room));

        // C. Polymorphism: calculateNightlyRate produces different rates for Standard vs Deluxe vs Suite
        double stdPeakRate = std.calculateNightlyRate(2, true);
        double delPeakRate = del.calculateNightlyRate(2, true);
        double suiPeakRate = sui.calculateNightlyRate(2, true);
        boolean polymorphicRates = (stdPeakRate != delPeakRate) && (delPeakRate != suiPeakRate);
        assertTest("TC-OOP-04", "Polymorphism", "Polymorphic rate calculation", polymorphicRates);

        // D. Polymorphism: getRoleTitle() overrides in User subclasses
        GuestUser guest = new GuestUser("2", "guest1", "pass", "Guest", "g@h.com", "+94", "Kandy", "ACTIVE", 300, "DOC1");
        boolean polymorphicRole = admin.getRoleTitle().contains("Administrator") && guest.getRoleTitle().contains("Guest");
        assertTest("TC-OOP-05", "Polymorphism", "Polymorphic getRoleTitle override", polymorphicRole);

        // E. Interface Polymorphism: Billable
        Reservation billableRes = new Reservation();
        billableRes.setTotalAmount(500.0);
        double discountedTotal = billableRes.calculateFinalTotal(2, 0.10); // 10% off
        assertTest("TC-OOP-06", "Polymorphism", "Billable interface implementation", discountedTotal == 450.0);
    }

    // --- 7. System Integration & Dashboard Metrics ---
    private static void testSystemIntegrationAndMetrics() {
        DashboardStatsService statsService = new DashboardStatsService();
        Map<String, Object> metrics = statsService.getSystemMetrics();

        boolean metricsValid = metrics.containsKey("totalUsers") &&
                               metrics.containsKey("totalRooms") &&
                               metrics.containsKey("totalReservations") &&
                               metrics.containsKey("totalRevenue") &&
                               metrics.containsKey("occupancyRate");
        assertTest("TC-INT-01", "System Integration", "Dashboard metrics aggregation", metricsValid);
    }
}
