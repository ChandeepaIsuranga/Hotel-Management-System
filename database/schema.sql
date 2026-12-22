-- ==============================================================================
-- GRAND HORIZON LUXURY RESORT - HOTEL ROOM RESERVATION SYSTEM
-- SE1020 - Object-Oriented Programming Final Assignment Database Script
-- Database: hotel_reservation_db
-- Target Engine: MySQL 5.7+ / 8.0+ / MariaDB (XAMPP / WAMP / Standalone MySQL)
-- ==============================================================================

-- 1. Create and Select Database
CREATE DATABASE IF NOT EXISTS hotel_reservation_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE hotel_reservation_db;

-- 2. Drop Tables if exist (clean initialization order)
DROP TABLE IF EXISTS reservations;
DROP TABLE IF EXISTS rooms;
DROP TABLE IF EXISTS users;

-- ==============================================================================
-- TABLE 1: USERS (Member 1 Contribution - User Management)
-- Supports Person -> User -> AdminUser / GuestUser hierarchy
-- ==============================================================================
CREATE TABLE users (
    id VARCHAR(30) NOT NULL PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL,
    phone_number VARCHAR(30) NOT NULL,
    address VARCHAR(255) DEFAULT '',
    role ENUM('ADMIN', 'STAFF', 'GUEST') NOT NULL DEFAULT 'GUEST',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    loyalty_points INT NOT NULL DEFAULT 100,
    extra_data VARCHAR(150) DEFAULT '',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ==============================================================================
-- TABLE 2: ROOMS (Member 2 Contribution - Room Management)
-- Supports Room -> StandardRoom / DeluxeRoom / SuiteRoom polymorphism
-- Prices stored in Sri Lankan Rupees (LKR / Rs.)
-- ==============================================================================
CREATE TABLE rooms (
    room_number VARCHAR(20) NOT NULL PRIMARY KEY,
    room_type ENUM('STANDARD', 'DELUXE', 'SUITE') NOT NULL DEFAULT 'STANDARD',
    base_price_per_night DECIMAL(12, 2) NOT NULL,
    max_occupancy INT NOT NULL DEFAULT 2,
    bed_type VARCHAR(50) NOT NULL DEFAULT 'King Bed',
    has_balcony BOOLEAN NOT NULL DEFAULT FALSE,
    has_ocean_view BOOLEAN NOT NULL DEFAULT FALSE,
    is_available BOOLEAN NOT NULL DEFAULT TRUE,
    description TEXT,
    extra_attributes VARCHAR(255) DEFAULT '',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ==============================================================================
-- TABLE 3: RESERVATIONS (Member 3 Contribution - Bookings & Integration)
-- Integrates Guest Users with Available Rooms & Polymorphic Total Amount
-- ==============================================================================
CREATE TABLE reservations (
    reservation_id VARCHAR(30) NOT NULL PRIMARY KEY,
    guest_username VARCHAR(50) NOT NULL,
    room_number VARCHAR(20) NOT NULL,
    check_in_date DATE NOT NULL,
    check_out_date DATE NOT NULL,
    number_of_guests INT NOT NULL DEFAULT 1,
    status ENUM('CONFIRMED', 'CHECKED_IN', 'CHECKED_OUT', 'CANCELLED') NOT NULL DEFAULT 'CONFIRMED',
    total_amount DECIMAL(12, 2) NOT NULL,
    special_requests TEXT,
    booking_date DATE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_res_user FOREIGN KEY (guest_username) REFERENCES users(username) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_res_room FOREIGN KEY (room_number) REFERENCES rooms(room_number) ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- ==============================================================================
-- SEED DATA (Sri Lankan Names & Sri Lankan Rupee Rates)
-- ==============================================================================

-- 1. Seed Users (Sri Lankan Staff & Guests)
INSERT INTO users (id, username, password, full_name, email, phone_number, address, role, status, loyalty_points, extra_data) VALUES
('USR-101', 'admin', 'admin123', 'Nihal Jayasinghe', 'nihal.manager@grandhorizon.com', '+94-771234567', 'Colombo 03, Sri Lanka', 'ADMIN', 'ACTIVE', 1200, 'Executive Management'),
('USR-102', 'staff_frontdesk', 'staff123', 'Nimal Silva', 'nimal.s@grandhorizon.com', '+94-772345678', 'Galle Road, Colombo 03', 'STAFF', 'ACTIVE', 500, 'Front Desk Operations'),
('USR-103', 'john_doe', 'guest123', 'Kasun Perera', 'kasun.perera@email.com', '+94-773456789', '42 Peradeniya Road, Kandy', 'GUEST', 'ACTIVE', 450, 'PASSPORT-LK-N7891234'),
('USR-104', 'dilshan_f', 'guest123', 'Dilshan Fernando', 'dilshan.f@email.com', '+94-774567890', '18 Beach Road, Mount Lavinia', 'GUEST', 'ACTIVE', 850, 'NIC-198811409211'),
('USR-105', 'chamari_a', 'guest123', 'Chamari Atapattu', 'chamari.a@email.com', '+94-775678901', '56 Flower Road, Kurunegala', 'GUEST', 'ACTIVE', 900, 'NIC-199055801234'),
('USR-106', 'anura_b', 'guest123', 'Anura Bandara', 'anura.b@email.com', '+94-776789012', '24 Lake Road, Nuwara Eliya', 'GUEST', 'ACTIVE', 120, 'NIC-198533107890'),
('USR-107', 'sanduni_w', 'guest123', 'Sanduni Wickramasinghe', 'sanduni.w@email.com', '+94-777890123', '15 Kandy Road, Malabe', 'GUEST', 'ACTIVE', 320, 'NIC-199577203456'),
('USR-108', 'kamal_perera', 'guest123', 'Kamal Perera', 'kamal.p@email.com', '+94-778901234', '78 Beach Road, Negombo', 'GUEST', 'ACTIVE', 80, 'NIC-199245601V');

-- 2. Seed Rooms (Sri Lankan Rupee Nightly Rates)
INSERT INTO rooms (room_number, room_type, base_price_per_night, max_occupancy, bed_type, has_balcony, has_ocean_view, is_available, description, extra_attributes) VALUES
('101', 'STANDARD', 18500.00, 2, 'Queen Bed', FALSE, FALSE, TRUE, 'Elegant standard room overlooking tranquil tropical garden courtyard in Colombo.', 'hasWorkDesk=true'),
('102', 'STANDARD', 18500.00, 2, 'Twin Beds', FALSE, FALSE, TRUE, 'Modern twin-bed standard room ideal for business colleagues or family travelers.', 'hasWorkDesk=true'),
('103', 'STANDARD', 21000.00, 3, 'Triple Single', TRUE, FALSE, TRUE, 'Spacious standard family room with private courtyard balcony and desk.', 'hasWorkDesk=true'),
('201', 'DELUXE', 35000.00, 2, 'King Bed', TRUE, TRUE, TRUE, 'Luxury oceanfront deluxe room with panoramic Indian Ocean balcony and mini-bar.', 'miniBar=true;breakfast=true'),
('202', 'DELUXE', 38000.00, 3, 'King + Daybed', TRUE, TRUE, FALSE, 'Premium sunset ocean-view deluxe room with marble ensuite bathroom and complimentary buffet breakfast.', 'miniBar=true;breakfast=true'),
('203', 'DELUXE', 32000.00, 2, 'King Bed', TRUE, FALSE, TRUE, 'Deluxe tropical garden and pool view retreat with custom Ceylon tea station.', 'miniBar=true;breakfast=true'),
('301', 'SUITE', 75000.00, 4, 'Presidential King', TRUE, TRUE, TRUE, 'Grand Presidential Suite featuring master bedroom, living lounge, heated private jacuzzi and 24/7 dedicated butler service.', 'sqft=1100;jacuzzi=true;butler=true'),
('302', 'SUITE', 65000.00, 4, 'King + Queen Sofa', TRUE, TRUE, TRUE, 'Executive Penthouse Suite with oceanfront sun terrace, private dining area, and personal butler.', 'sqft=900;jacuzzi=true;butler=true');

-- 3. Seed Reservations (Sri Lankan Rupee Totals)
INSERT INTO reservations (reservation_id, guest_username, room_number, check_in_date, check_out_date, number_of_guests, status, total_amount, special_requests, booking_date) VALUES
('RES-1001', 'john_doe', '201', '2026-11-10', '2026-11-14', 2, 'CONFIRMED', 133000.00, 'Late evening check-in requested (approx. 9:00 PM)', '2026-11-01'),
('RES-1002', 'chamari_a', '301', '2026-11-15', '2026-11-18', 3, 'CONFIRMED', 213750.00, 'Anniversary arrangement with fresh tropical orchids and Ceylon king coconut welcome', '2026-11-02'),
('RES-1003', 'kamal_perera', '101', '2026-10-20', '2026-10-23', 1, 'CHECKED_OUT', 55500.00, 'Quiet upper floor room requested', '2026-10-15'),
('RES-1004', 'dilshan_f', '202', '2026-11-05', '2026-11-09', 2, 'CHECKED_IN', 144400.00, 'Bandaranaike International Airport (CMB) shuttle transfer arranged', '2026-10-28');

-- End of Script
