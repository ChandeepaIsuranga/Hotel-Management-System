package com.hotel.util;

import com.hotel.service.DashboardStatsService;
import com.hotel.service.ReservationService;
import com.hotel.service.RoomService;
import com.hotel.service.UserService;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;
import java.io.File;

/**
 * Application Lifecycle Listener for the Hotel Room Reservation System.
 * Automatically initializes data storage directories, seeds sample datasets,
 * and ensures services are ready upon servlet container startup.
 * 
 * Contributed by: Member 3 (System Integration)
 */
@WebListener
public class AppContextListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        System.out.println("==================================================================");
        System.out.println("  Initializing Grand Horizon Hotel Room Reservation System...");
        System.out.println("==================================================================");

        try {
            // Attempt to resolve real path for webapp data folder
            String webAppRealPath = sce.getServletContext().getRealPath("/data");
            if (webAppRealPath != null) {
                File dir = new File(webAppRealPath);
                if (!dir.exists()) {
                    dir.mkdirs();
                }
                if (dir.canWrite()) {
                    FileHandler.setDataDirectory(webAppRealPath);
                    System.out.println("[AppContextListener] Data directory set to webapp context: " + webAppRealPath);
                }
            }
        } catch (Exception e) {
            System.err.println("[AppContextListener] Warning setting data directory: " + e.getMessage());
        }

        // Initialize Services & seed data
        try {
            UserService.getInstance();
            RoomService.getInstance();
            ReservationService.getInstance();
            System.out.println("[AppContextListener] All domain services and repositories initialized successfully.");
        } catch (Exception e) {
            System.err.println("[AppContextListener] Error initializing services: " + e.getMessage());
        }
        System.out.println("==================================================================");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        System.out.println("[AppContextListener] Grand Horizon Hotel System shutting down cleanly.");
    }
}
