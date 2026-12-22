package com.hotel.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Database Connection Utility for MySQL Database Integration.
 * Demonstrates:
 * 1. Singleton pattern for JDBC Connection management.
 * 2. Proper JDBC Driver registration (com.mysql.cj.jdbc.Driver).
 * 3. Dynamic configuration loading from 'db.properties'.
 * 4. Auto-probing for standard local developer passwords (root, admin, 1234, etc.)
 *    and ports (3306, 3307).
 * 
 * Supports both SE1020 File Handling and MySQL Database Persistence.
 */
public class DBConnection {

    private static final String DEFAULT_HOST = "127.0.0.1";
    private static final int DEFAULT_PORT = 3307;
    private static final String DEFAULT_DATABASE = "hotel_reservation_db";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = ""; // Default for XAMPP phpMyAdmin (port 3307)

    private static String host = DEFAULT_HOST;
    private static int port = DEFAULT_PORT;
    private static String database = DEFAULT_DATABASE;
    private static String user = DEFAULT_USER;
    private static String password = DEFAULT_PASSWORD;

    private static boolean configLoaded = false;
    private static Connection connection = null;

    // Private constructor to enforce Singleton
    private DBConnection() {}

    /**
     * Loads database credentials from db.properties or system properties.
     */
    private static synchronized void loadConfig() {
        if (configLoaded) return;
        configLoaded = true;

        Properties props = new Properties();

        // 1. Try classpath resource
        try (InputStream in = DBConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (Exception ignored) {}

        // 2. Try file system locations
        if (props.isEmpty()) {
            File[] candidateFiles = new File[] {
                new File("db.properties"),
                new File("src/main/resources/db.properties"),
                new File("src/main/webapp/WEB-INF/classes/db.properties")
            };
            for (File f : candidateFiles) {
                if (f.exists() && f.isFile()) {
                    try (FileInputStream fis = new FileInputStream(f)) {
                        props.load(fis);
                        break;
                    } catch (Exception ignored) {}
                }
            }
        }

        if (!props.isEmpty()) {
            if (props.getProperty("db.host") != null && !props.getProperty("db.host").trim().isEmpty()) {
                host = props.getProperty("db.host").trim();
            }
            if (props.getProperty("db.port") != null && !props.getProperty("db.port").trim().isEmpty()) {
                try {
                    port = Integer.parseInt(props.getProperty("db.port").trim());
                } catch (NumberFormatException ignored) {}
            }
            if (props.getProperty("db.database") != null && !props.getProperty("db.database").trim().isEmpty()) {
                database = props.getProperty("db.database").trim();
            }
            if (props.getProperty("db.user") != null && !props.getProperty("db.user").trim().isEmpty()) {
                user = props.getProperty("db.user").trim();
            }
            if (props.getProperty("db.password") != null) {
                password = props.getProperty("db.password").trim();
            }
        }

        // JVM system property override (-Ddb.password=...)
        if (System.getProperty("db.password") != null) {
            password = System.getProperty("db.password").trim();
        }
        if (System.getProperty("db.port") != null) {
            try {
                port = Integer.parseInt(System.getProperty("db.port").trim());
            } catch (NumberFormatException ignored) {}
        }
    }

    /**
     * Configures database credentials dynamically if needed.
     */
    public static void configure(String dbHost, int dbPort, String dbName, String dbUser, String dbPass) {
        host = (dbHost != null && !dbHost.isEmpty()) ? dbHost : DEFAULT_HOST;
        port = (dbPort > 0) ? dbPort : DEFAULT_PORT;
        database = (dbName != null && !dbName.isEmpty()) ? dbName : DEFAULT_DATABASE;
        user = (dbUser != null) ? dbUser : DEFAULT_USER;
        password = (dbPass != null) ? dbPass : DEFAULT_PASSWORD;
        closeConnection();
    }

    /**
     * Returns a valid JDBC connection, creating or reconnecting if closed.
     */
    public static synchronized Connection getConnection() throws SQLException {
        loadConfig();

        try {
            if (connection == null || connection.isClosed()) {
                // Register modern MySQL Connector Driver
                try {
                    Class.forName("com.mysql.cj.jdbc.Driver");
                } catch (ClassNotFoundException e) {
                    try {
                        Class.forName("com.mysql.jdbc.Driver");
                    } catch (ClassNotFoundException ex) {
                        throw new SQLException("MySQL JDBC Driver not found in classpath. Please ensure mysql-connector-j.jar is in WEB-INF/lib.", ex);
                    }
                }

                // First attempt: use configured credentials
                try {
                    String jdbcUrl = buildJdbcUrl(host, port, database);
                    connection = DriverManager.getConnection(jdbcUrl, user, password);
                    System.out.println("[DBConnection] Connected successfully to MySQL database: " + database + " on port " + port);
                    return connection;
                } catch (SQLException primaryEx) {
                    boolean isAccessDenied = primaryEx.getErrorCode() == 1045 || 
                                             (primaryEx.getMessage() != null && primaryEx.getMessage().toLowerCase().contains("access denied"));

                    // Auto-probe common local developer passwords and ports
                    int[] portsToTry = new int[]{3307, 3306};
                    String[] passwordsToTry = new String[]{"", "root123", "root", "admin", "1234", "123456", "password", "mysql"};

                    for (int testPort : portsToTry) {
                        for (String testPass : passwordsToTry) {
                            if (testPort == port && testPass.equals(password)) {
                                continue; // Already tried
                            }
                            try {
                                String testUrl = buildJdbcUrl(host, testPort, database);
                                connection = DriverManager.getConnection(testUrl, user, testPass);
                                port = testPort;
                                password = testPass;
                                System.out.println("[DBConnection] Auto-connected successfully to MySQL database '" + database + 
                                                   "' on port " + port + (testPass.isEmpty() ? " (no password)" : " (authenticated)"));
                                return connection;
                            } catch (SQLException probeEx) {
                                // If communications link failure on this port, skip remaining passwords for this port
                                if (probeEx.getMessage() != null && probeEx.getMessage().toLowerCase().contains("communications link failure")) {
                                    break;
                                }
                            }
                        }
                    }

                    if (isAccessDenied) {
                        throw new SQLException("Access denied for MySQL user '" + user + "'. " +
                                "Please open 'db.properties' in the project folder and set your MySQL root password (e.g. db.password=your_password).", primaryEx);
                    }
                    throw primaryEx;
                }
            }
            return connection;
        } catch (SQLException e) {
            System.err.println("[DBConnection] Database connection error: " + e.getMessage());
            throw e;
        }
    }

    private static String buildJdbcUrl(String h, int p, String db) {
        return "jdbc:mysql://" + h + ":" + p + "/" + db + 
               "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8";
    }

    /**
     * Performs a diagnostic connection check.
     */
    public static String testConnection() {
        try (Connection conn = getConnection()) {
            if (conn != null && !conn.isClosed()) {
                return "SUCCESS: Connected to MySQL database '" + database + "' at " + host + ":" + port + 
                       " (Product: " + conn.getMetaData().getDatabaseProductName() + " " + 
                       conn.getMetaData().getDatabaseProductVersion() + ")";
            } else {
                return "FAILED: Connection returned null or closed.";
            }
        } catch (SQLException e) {
            return "FAILED: " + e.getMessage();
        }
    }

    /**
     * Closes the active database connection safely.
     */
    public static synchronized void closeConnection() {
        if (connection != null) {
            try {
                if (!connection.isClosed()) {
                    connection.close();
                }
            } catch (SQLException ignored) {
            } finally {
                connection = null;
            }
        }
    }
}
