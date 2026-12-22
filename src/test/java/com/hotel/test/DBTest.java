package com.hotel.test;

import com.hotel.util.DBConnection;

public class DBTest {
    public static void main(String[] args) {
        System.out.println("Testing DBConnection utility:");
        String result = DBConnection.testConnection();
        System.out.println("Result: " + result);
    }
}
