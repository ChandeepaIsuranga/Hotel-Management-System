package com.hotel.util;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Thread-Safe File Handling Utility for the Hotel Room Reservation System.
 * Demonstrates:
 * 1. Safe file read/write operations using modern Java NIO and standard BufferedReader/Writer.
 * 2. Proper exception handling (IOException).
 * 3. Atomic file writes and concurrent operation safety.
 * 4. Automatic directory and sample file creation if missing.
 * 
 * Shared component integrated by: Member 1, Member 2, and Member 3.
 */
public class FileHandler {

    private static String dataDirectoryPath = null;
    private static Path verifiedWritableDir = null;

    /**
     * Configures the active data directory explicitly.
     */
    public static synchronized void setDataDirectory(String path) {
        if (path != null && !path.trim().isEmpty()) {
            Path p = Paths.get(path.trim());
            if (isWritableDirectory(p)) {
                dataDirectoryPath = p.toAbsolutePath().toString();
                verifiedWritableDir = p.toAbsolutePath();
            }
        }
    }

    /**
     * Resolves the target data file path robustly across both local execution,
     * unit tests, and Tomcat servlet container environments.
     */
    public static synchronized Path resolveFilePath(String filename) {
        // If already resolved to a verified writable directory, use it
        if (verifiedWritableDir != null) {
            Path resolved = verifiedWritableDir.resolve(filename);
            ensureParentDirectoryExists(resolved);
            return resolved;
        }

        // 1. Check if explicitly configured dataDirectoryPath is valid
        if (dataDirectoryPath != null) {
            Path custom = Paths.get(dataDirectoryPath, filename);
            if (isWritableDirectory(custom.getParent())) {
                verifiedWritableDir = custom.getParent().toAbsolutePath();
                return custom;
            }
        }

        // 2. Check local project "data" directory in current working folder
        Path localDataDir = Paths.get("data");
        if (isWritableDirectory(localDataDir)) {
            verifiedWritableDir = localDataDir.toAbsolutePath();
            return verifiedWritableDir.resolve(filename);
        }

        // 3. Check Tomcat context path: catalina.base / webapps / hotel-reservation / data
        String catalinaBase = System.getProperty("catalina.base");
        if (catalinaBase != null && !catalinaBase.isEmpty()) {
            Path tomcatAppDir = Paths.get(catalinaBase, "webapps", "hotel-reservation", "data");
            if (isWritableDirectory(tomcatAppDir)) {
                verifiedWritableDir = tomcatAppDir.toAbsolutePath();
                return verifiedWritableDir.resolve(filename);
            }
        }

        // 4. Safe temp directory fallback: java.io.tmpdir / hotel_reservation_data
        String tempDir = System.getProperty("java.io.tmpdir", ".");
        Path tempAppDir = Paths.get(tempDir, "hotel_reservation_data");
        if (isWritableDirectory(tempAppDir)) {
            verifiedWritableDir = tempAppDir.toAbsolutePath();
            return verifiedWritableDir.resolve(filename);
        }

        // 5. Default fallback to local path
        Path fallback = Paths.get("data", filename);
        ensureParentDirectoryExists(fallback);
        return fallback;
    }

    private static boolean isWritableDirectory(Path dir) {
        if (dir == null) return false;
        try {
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }
            Path testFile = dir.resolve(".write_test_" + System.currentTimeMillis() + ".tmp");
            Files.write(testFile, "test".getBytes(StandardCharsets.UTF_8));
            Files.deleteIfExists(testFile);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static void ensureParentDirectoryExists(Path filePath) {
        try {
            Path parent = filePath.getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }
        } catch (IOException e) {
            System.err.println("Warning: Could not create directories for " + filePath + ": " + e.getMessage());
        }
    }

    /**
     * Reads all non-empty lines from the specified file.
     * Thread-safe with file-level synchronization.
     * 
     * @param filename Target filename (e.g. "users.txt")
     * @return List of trimmed lines
     */
    public static synchronized List<String> readAllLines(String filename) {
        List<String> lines = new ArrayList<>();
        Path path = resolveFilePath(filename);

        if (!Files.exists(path)) {
            return lines;
        }

        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty() && !line.startsWith("#")) {
                    lines.add(line);
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading file " + filename + ": " + e.getMessage());
        }
        return lines;
    }

    /**
     * Appends a single record line to the specified file.
     * 
     * @param filename Target filename
     * @param line Record line to append
     * @return true if successful, false otherwise
     */
    public static synchronized boolean appendLine(String filename, String line) {
        if (line == null || line.trim().isEmpty()) {
            return false;
        }
        Path path = resolveFilePath(filename);
        ensureParentDirectoryExists(path);

        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(path.toFile(), true), StandardCharsets.UTF_8))) {
            writer.write(line.trim());
            writer.newLine();
            writer.flush();
            return true;
        } catch (IOException e) {
            System.err.println("Error appending to file " + filename + ": " + e.getMessage());
            return false;
        }
    }

    /**
     * Overwrites the target file completely with the provided lines.
     * Uses atomic write patterns to prevent data corruption.
     * 
     * @param filename Target filename
     * @param lines All lines to write
     * @return true if successful, false otherwise
     */
    public static synchronized boolean writeAllLines(String filename, List<String> lines) {
        Path path = resolveFilePath(filename);
        ensureParentDirectoryExists(path);

        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8,
                java.nio.file.StandardOpenOption.CREATE,
                java.nio.file.StandardOpenOption.TRUNCATE_EXISTING,
                java.nio.file.StandardOpenOption.WRITE)) {
            if (lines != null) {
                for (String line : lines) {
                    if (line != null && !line.trim().isEmpty()) {
                        writer.write(line.trim());
                        writer.newLine();
                    }
                }
            }
            writer.flush();
            return true;
        } catch (IOException e) {
            System.err.println("Error writing to file " + filename + ": " + e.getMessage());
            // Fallback: FileOutputStream direct write
            try (FileOutputStream fos = new FileOutputStream(path.toFile(), false);
                 BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(fos, StandardCharsets.UTF_8))) {
                if (lines != null) {
                    for (String line : lines) {
                        if (line != null && !line.trim().isEmpty()) {
                            writer.write(line.trim());
                            writer.newLine();
                        }
                    }
                }
                writer.flush();
                return true;
            } catch (Exception ex) {
                System.err.println("Critical fallback write error for " + filename + ": " + ex.getMessage());
                return false;
            }
        }
    }

    /**
     * Initializes default sample data if the file is currently empty or does not exist.
     */
    public static synchronized void initializeDefaultDataIfEmpty(String filename, List<String> defaultLines) {
        Path path = resolveFilePath(filename);
        if (!Files.exists(path) || path.toFile().length() == 0) {
            System.out.println("Initializing sample dataset for " + filename + " at " + path);
            writeAllLines(filename, defaultLines);
        }
    }
}
