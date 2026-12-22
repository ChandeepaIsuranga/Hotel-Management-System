package com.hotel.service;

import com.hotel.model.AdminUser;
import com.hotel.model.GuestUser;
import com.hotel.model.User;
import com.hotel.util.FileHandler;
import com.hotel.util.ValidationUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service and File Repository for User Management.
 * Implements Repository<User> demonstrating interface polymorphism.
 * 
 * Satisfies Member 1's Individual Contribution:
 * - Register a new user (Create)
 * - Search user (Read)
 * - Update available user details (Update)
 * - Delete a user (Delete)
 * - File read/write operations on users.txt
 * 
 * Contributed by: Member 1 (User Management)
 */
public class UserService implements Repository<User> {

    public static final String FILE_NAME = "users.txt";
    private static UserService instance;

    public UserService() {
        initDefaultUsersIfEmpty();
    }

    public static synchronized UserService getInstance() {
        if (instance == null) {
            instance = new UserService();
        }
        return instance;
    }

    /**
     * Seeds initial demonstration users if users.txt is empty.
     */
    private void initDefaultUsersIfEmpty() {
        List<String> defaultUsers = Arrays.asList(
                "USR-101|admin|admin123|Nihal Jayasinghe|nihal.manager@grandhorizon.com|+94-771234567|Colombo 03, Sri Lanka|ADMIN|ACTIVE|1200|Executive Management",
                "USR-102|staff_frontdesk|staff123|Nimal Silva|nimal.s@grandhorizon.com|+94-772345678|Galle Road, Colombo 03|STAFF|ACTIVE|500|Front Desk Operations",
                "USR-103|john_doe|guest123|Kasun Perera|kasun.perera@email.com|+94-773456789|42 Peradeniya Road, Kandy|GUEST|ACTIVE|450|PASSPORT-LK-N7891234",
                "USR-104|dilshan_f|guest123|Dilshan Fernando|dilshan.f@email.com|+94-774567890|18 Beach Road, Mount Lavinia|GUEST|ACTIVE|850|NIC-198811409211",
                "USR-105|chamari_a|guest123|Chamari Atapattu|chamari.a@email.com|+94-775678901|56 Flower Road, Kurunegala|GUEST|ACTIVE|900|NIC-199055801234",
                "USR-106|anura_b|guest123|Anura Bandara|anura.b@email.com|+94-776789012|24 Lake Road, Nuwara Eliya|GUEST|ACTIVE|120|NIC-198533107890",
                "USR-107|sanduni_w|guest123|Sanduni Wickramasinghe|sanduni.w@email.com|+94-777890123|15 Kandy Road, Malabe|GUEST|ACTIVE|320|NIC-199577203456",
                "USR-108|kamal_perera|guest123|Kamal Perera|kamal.p@email.com|+94-778901234|78 Beach Road, Negombo|GUEST|ACTIVE|80|NIC-199245601V"
        );
        FileHandler.initializeDefaultDataIfEmpty(FILE_NAME, defaultUsers);
    }

    // --- CRUD Operation 1: READ (findAll, findById, searchUsers) ---

    @Override
    public List<User> findAll() {
        List<String> lines = FileHandler.readAllLines(FILE_NAME);
        List<User> users = new ArrayList<>();
        for (String line : lines) {
            User user = User.fromFileString(line);
            if (user != null) {
                users.add(user);
            }
        }
        return users;
    }

    @Override
    public User findById(String usernameOrId) {
        if (usernameOrId == null || usernameOrId.trim().isEmpty()) {
            return null;
        }
        String query = usernameOrId.trim();
        List<User> all = findAll();
        for (User u : all) {
            if (query.equalsIgnoreCase(u.getUsername()) || query.equalsIgnoreCase(u.getId())) {
                return u;
            }
        }
        return null;
    }

    /**
     * Search users by name, username, email, or role filter.
     */
    public List<User> searchUsers(String keyword, String roleFilter) {
        List<User> all = findAll();
        return all.stream().filter(u -> {
            boolean matchesKeyword = true;
            if (keyword != null && !keyword.trim().isEmpty()) {
                String k = keyword.trim().toLowerCase();
                matchesKeyword = (u.getUsername() != null && u.getUsername().toLowerCase().contains(k)) ||
                                 (u.getFullName() != null && u.getFullName().toLowerCase().contains(k)) ||
                                 (u.getEmail() != null && u.getEmail().toLowerCase().contains(k)) ||
                                 (u.getPhoneNumber() != null && u.getPhoneNumber().toLowerCase().contains(k));
            }
            boolean matchesRole = true;
            if (roleFilter != null && !roleFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(roleFilter)) {
                matchesRole = roleFilter.equalsIgnoreCase(u.getRole());
            }
            return matchesKeyword && matchesRole;
        }).collect(Collectors.toList());
    }

    // --- CRUD Operation 2: CREATE (save / register) ---

    @Override
    public boolean save(User user) {
        if (user == null || user.getUsername() == null || user.getUsername().trim().isEmpty()) {
            return false;
        }

        // Validate unique username
        if (findById(user.getUsername()) != null) {
            System.err.println("User registration failed: Username '" + user.getUsername() + "' already exists.");
            return false;
        }

        // Assign unique ID if not present
        if (user.getId() == null || user.getId().trim().isEmpty()) {
            user.setId(generateNextUserId());
        }

        boolean saved = FileHandler.appendLine(FILE_NAME, user.toFileString());
        if (saved) {
            DatabaseSyncService.getInstance().syncUser(user);
        }
        return saved;
    }

    /**
     * Generates a guaranteed unique user ID (e.g. USR-109).
     */
    public String generateNextUserId() {
        int max = 100;
        for (User u : findAll()) {
            if (u.getId() != null && u.getId().toUpperCase().startsWith("USR-")) {
                try {
                    int num = Integer.parseInt(u.getId().substring(4).trim());
                    if (num > max) max = num;
                } catch (NumberFormatException ignored) {}
            }
        }
        return "USR-" + (max + 1);
    }

    /**
     * Finds a user by email address (case-insensitive).
     */
    public User findByEmail(String email) {
        if (email == null || email.trim().isEmpty()) return null;
        String clean = email.trim();
        for (User u : findAll()) {
            if (u.getEmail() != null && clean.equalsIgnoreCase(u.getEmail().trim())) {
                return u;
            }
        }
        return null;
    }

    // --- CRUD Operation 3: UPDATE ---

    @Override
    public boolean update(User updatedUser) {
        if (updatedUser == null || updatedUser.getUsername() == null) {
            return false;
        }

        List<User> allUsers = findAll();
        boolean found = false;
        List<String> updatedLines = new ArrayList<>();

        for (User existing : allUsers) {
            if (existing.getUsername().equalsIgnoreCase(updatedUser.getUsername()) ||
                (existing.getId() != null && existing.getId().equalsIgnoreCase(updatedUser.getId()))) {
                
                // Preserve password if blank in update form
                if (updatedUser.getPassword() == null || updatedUser.getPassword().trim().isEmpty()) {
                    updatedUser.setPassword(existing.getPassword());
                }
                if (updatedUser.getId() == null || updatedUser.getId().trim().isEmpty()) {
                    updatedUser.setId(existing.getId());
                }
                
                updatedLines.add(updatedUser.toFileString());
                found = true;
            } else {
                updatedLines.add(existing.toFileString());
            }
        }

        if (found) {
            boolean success = FileHandler.writeAllLines(FILE_NAME, updatedLines);
            if (success) {
                DatabaseSyncService.getInstance().syncUser(updatedUser);
            }
            return success;
        }
        return false;
    }

    // --- CRUD Operation 4: DELETE ---

    @Override
    public boolean delete(String usernameOrId) {
        if (usernameOrId == null || usernameOrId.trim().isEmpty()) {
            return false;
        }

        List<User> allUsers = findAll();
        boolean removed = false;
        List<String> retainedLines = new ArrayList<>();

        for (User user : allUsers) {
            if (user.getUsername().equalsIgnoreCase(usernameOrId.trim()) ||
                (user.getId() != null && user.getId().equalsIgnoreCase(usernameOrId.trim()))) {
                // Do not allow deleting the master admin
                if ("admin".equalsIgnoreCase(user.getUsername())) {
                    System.err.println("Cannot delete primary system administrator!");
                    retainedLines.add(user.toFileString());
                    continue;
                }
                removed = true;
            } else {
                retainedLines.add(user.toFileString());
            }
        }

        if (removed) {
            boolean success = FileHandler.writeAllLines(FILE_NAME, retainedLines);
            if (success) {
                DatabaseSyncService.getInstance().deleteUser(usernameOrId);
            }
            return success;
        }
        return false;
    }

    // --- Authentication Method ---

    public User authenticate(String usernameOrEmail, String password) {
        if (usernameOrEmail == null || password == null) return null;
        String identifier = usernameOrEmail.trim();
        User user = findById(identifier);
        if (user == null) {
            user = findByEmail(identifier);
        }
        if (user != null && user.getPassword() != null && user.getPassword().equals(password.trim()) && user.isActive()) {
            return user;
        }
        return null;
    }
}
