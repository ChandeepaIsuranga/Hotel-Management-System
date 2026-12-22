package com.hotel.test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class Print3307Reservations {
    public static void main(String[] args) {
        String url = "jdbc:mysql://127.0.0.1:3307/hotel_reservation_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            try (Connection conn = DriverManager.getConnection(url, "root", "");
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM reservations")) {
                System.out.println("--- ROWS IN PORT 3307 (XAMPP phpMyAdmin) ---");
                int count = 0;
                while (rs.next()) {
                    count++;
                    System.out.println(rs.getString("reservation_id") + " | " + 
                                       rs.getString("guest_username") + " | " + 
                                       rs.getString("room_number") + " | " + 
                                       rs.getString("total_amount") + " | " + 
                                       rs.getString("status"));
                }
                System.out.println("Total rows found: " + count);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
