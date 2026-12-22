package com.hotel.servlet;

import com.hotel.model.Reservation;
import com.hotel.model.Room;
import com.hotel.model.User;
import com.hotel.service.DashboardStatsService;
import com.hotel.service.ReservationService;
import com.hotel.service.RoomService;
import com.hotel.service.UserService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Controller Servlet for Role-Specific Dashboard Operations.
 * Serves either the Executive Admin Dashboard or the Personalized Guest Portal
 * depending on the authenticated user's role.
 */
@WebServlet(name = "DashboardServlet", urlPatterns = {"/dashboard"})
public class DashboardServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private DashboardStatsService statsService;
    private ReservationService reservationService;
    private RoomService roomService;
    private UserService userService;

    @Override
    public void init() throws ServletException {
        super.init();
        this.statsService = new DashboardStatsService();
        this.reservationService = ReservationService.getInstance();
        this.roomService = RoomService.getInstance();
        this.userService = UserService.getInstance();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User currentUser = (session != null) ? (User) session.getAttribute("currentUser") : null;

        if (currentUser == null) {
            response.sendRedirect(request.getContextPath() + "/auth?action=login");
            return;
        }

        // Refresh user from storage to keep points and profile details current
        User refreshed = userService.findById(currentUser.getUsername());
        if (refreshed != null) {
            currentUser = refreshed;
            session.setAttribute("currentUser", currentUser);
        }

        if (currentUser.isStaff()) {
            // Admin / Staff Dashboard: System-wide telemetry & recent bookings
            Map<String, Object> metrics = statsService.getSystemMetrics();
            request.setAttribute("metrics", metrics);

            List<Reservation> allReservations = reservationService.findAll();
            Collections.reverse(allReservations);
            List<Reservation> recentReservations = allReservations.stream()
                    .limit(5)
                    .collect(Collectors.toList());
            request.setAttribute("recentReservations", recentReservations);
        } else {
            // Client / Guest Dashboard: User-specific telemetry & own bookings
            Map<String, Object> guestMetrics = statsService.getGuestMetrics(currentUser);
            request.setAttribute("guestMetrics", guestMetrics);

            List<Reservation> myReservations = reservationService.getReservationsByGuest(currentUser.getUsername());
            Collections.reverse(myReservations);
            List<Reservation> recentMyReservations = myReservations.stream()
                    .limit(5)
                    .collect(Collectors.toList());
            request.setAttribute("recentReservations", recentMyReservations);
        }

        // Featured available rooms (up to 4)
        List<Room> availableRooms = roomService.getAvailableRooms().stream()
                .limit(4)
                .collect(Collectors.toList());
        request.setAttribute("featuredRooms", availableRooms);

        request.getRequestDispatcher("/dashboard.jsp").forward(request, response);
    }
}
