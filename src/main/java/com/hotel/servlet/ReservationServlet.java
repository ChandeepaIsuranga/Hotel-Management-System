package com.hotel.servlet;

import com.hotel.model.*;
import com.hotel.service.ReservationService;
import com.hotel.service.RoomService;
import com.hotel.service.UserService;
import com.hotel.util.ValidationUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Controller Servlet for Reservation & Booking Management.
 * Enforces user-specific views and role-based access control:
 * - Admin / Staff: Full management of all bookings (Check-In, Check-Out, Edit, Cancel, Delete).
 * - Client / Guest: View, Create, Edit, Invoice, and Cancel ONLY their own bookings.
 */
@WebServlet(name = "ReservationServlet", urlPatterns = {"/reservations"})
public class ReservationServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private ReservationService reservationService;
    private RoomService roomService;
    private UserService userService;

    @Override
    public void init() throws ServletException {
        super.init();
        this.reservationService = ReservationService.getInstance();
        this.roomService = RoomService.getInstance();
        this.userService = UserService.getInstance();
    }

    private User getLoggedInUser(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User currentUser = (session != null) ? (User) session.getAttribute("currentUser") : null;
        if (currentUser == null) {
            response.sendRedirect(request.getContextPath() + "/auth?action=login&error=" +
                    urlEncode("Please sign in or register to manage or book reservations."));
            return null;
        }
        return currentUser;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        User currentUser = getLoggedInUser(request, response);
        if (currentUser == null) return;

        String action = request.getParameter("action");
        if (action == null || action.trim().isEmpty()) {
            action = "list";
        }

        switch (action.toLowerCase()) {
            case "new":
                showCreateForm(request, response, currentUser);
                break;
            case "edit":
                showEditForm(request, response, currentUser);
                break;
            case "invoice":
                showInvoice(request, response, currentUser);
                break;
            case "checkin":
                if (!currentUser.isStaff()) {
                    response.sendRedirect(request.getContextPath() + "/reservations?action=list&error=" + urlEncode("Access denied: Staff or Administrator access required."));
                    return;
                }
                handleStatusTransition(request, response, currentUser, ReservationStatus.CHECKED_IN);
                break;
            case "checkout":
                if (!currentUser.isStaff()) {
                    response.sendRedirect(request.getContextPath() + "/reservations?action=list&error=" + urlEncode("Access denied: Staff or Administrator access required."));
                    return;
                }
                handleStatusTransition(request, response, currentUser, ReservationStatus.CHECKED_OUT);
                break;
            case "cancel":
                handleStatusTransition(request, response, currentUser, ReservationStatus.CANCELLED);
                break;
            case "delete":
                if (!currentUser.isStaff()) {
                    response.sendRedirect(request.getContextPath() + "/reservations?action=list&error=" + urlEncode("Access denied: Only administrators can permanently delete reservation records."));
                    return;
                }
                handleDeleteReservation(request, response);
                break;
            case "list":
            default:
                listReservations(request, response, currentUser);
                break;
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        User currentUser = getLoggedInUser(request, response);
        if (currentUser == null) return;

        String action = request.getParameter("action");
        if (action == null) {
            action = "create";
        }

        switch (action.toLowerCase()) {
            case "update":
                handleUpdateReservation(request, response, currentUser);
                break;
            case "create":
            default:
                handleCreateReservation(request, response, currentUser);
                break;
        }
    }

    // --- Action Handlers ---

    private void listReservations(HttpServletRequest request, HttpServletResponse response, User currentUser) 
            throws ServletException, IOException {
        String q = request.getParameter("q");
        String status = request.getParameter("status");

        List<Reservation> reservations = reservationService.searchReservations(q, status);

        // User-specific isolation: Clients see ONLY their own bookings
        if (!currentUser.isStaff()) {
            String myUsername = currentUser.getUsername();
            reservations = reservations.stream()
                    .filter(r -> myUsername.equalsIgnoreCase(r.getGuestUsername()))
                    .collect(Collectors.toList());
        }
        Collections.reverse(reservations);

        request.setAttribute("reservationList", reservations);
        request.setAttribute("searchQuery", q != null ? q : "");
        request.setAttribute("selectedStatus", status != null ? status : "ALL");
        request.getRequestDispatcher("/reservations/reservation-list.jsp").forward(request, response);
    }

    private void showCreateForm(HttpServletRequest request, HttpServletResponse response, User currentUser) 
            throws ServletException, IOException {
        String preSelectedRoom = request.getParameter("roomNumber");
        request.setAttribute("availableRooms", roomService.findAll());
        request.setAttribute("users", userService.findAll());
        request.setAttribute("preSelectedRoom", preSelectedRoom);
        request.setAttribute("formMode", "create");
        request.getRequestDispatcher("/reservations/reservation-form.jsp").forward(request, response);
    }

    private void showEditForm(HttpServletRequest request, HttpServletResponse response, User currentUser) 
            throws ServletException, IOException {
        String id = request.getParameter("id");
        Reservation res = reservationService.findById(id);
        if (res == null) {
            response.sendRedirect(request.getContextPath() + "/reservations?action=list&error=" + urlEncode("Reservation not found"));
            return;
        }
        if (!currentUser.isStaff() && !currentUser.getUsername().equalsIgnoreCase(res.getGuestUsername())) {
            response.sendRedirect(request.getContextPath() + "/reservations?action=list&error=" + urlEncode("Access denied: You can only modify your own reservations."));
            return;
        }
        if (!currentUser.isStaff() && !res.canCancel()) {
            response.sendRedirect(request.getContextPath() + "/reservations?action=list&error=" + urlEncode("Only confirmed reservations can be modified."));
            return;
        }

        request.setAttribute("reservation", res);
        request.setAttribute("availableRooms", roomService.findAll());
        request.setAttribute("users", userService.findAll());
        request.setAttribute("formMode", "edit");
        request.getRequestDispatcher("/reservations/reservation-form.jsp").forward(request, response);
    }

    private void showInvoice(HttpServletRequest request, HttpServletResponse response, User currentUser) 
            throws ServletException, IOException {
        String id = request.getParameter("id");
        Reservation res = reservationService.findById(id);
        if (res == null) {
            response.sendRedirect(request.getContextPath() + "/reservations?action=list&error=" + urlEncode("Reservation not found"));
            return;
        }
        if (!currentUser.isStaff() && !currentUser.getUsername().equalsIgnoreCase(res.getGuestUsername())) {
            response.sendRedirect(request.getContextPath() + "/reservations?action=list&error=" + urlEncode("Access denied: You can only view invoices for your own reservations."));
            return;
        }

        Room room = roomService.findById(res.getRoomNumber());
        User guest = userService.findById(res.getGuestUsername());

        request.setAttribute("reservation", res);
        request.setAttribute("room", room);
        request.setAttribute("guest", guest);
        request.getRequestDispatcher("/reservations/invoice.jsp").forward(request, response);
    }

    private void handleCreateReservation(HttpServletRequest request, HttpServletResponse response, User currentUser) 
            throws ServletException, IOException {
        String guestUsername = currentUser.isStaff() ? request.getParameter("guestUsername") : currentUser.getUsername();
        String roomNumber = request.getParameter("roomNumber");
        String checkInDate = request.getParameter("checkInDate");
        String checkOutDate = request.getParameter("checkOutDate");
        String guestCountStr = request.getParameter("numberOfGuests");
        String specialRequests = request.getParameter("specialRequests");

        if (guestUsername == null || guestUsername.trim().isEmpty()) {
            forwardWithError(request, response, "Please select a guest account.");
            return;
        }
        if (roomNumber == null || roomNumber.trim().isEmpty()) {
            forwardWithError(request, response, "Please select a room to reserve.");
            return;
        }
        if (!ValidationUtil.isCheckOutAfterCheckIn(checkInDate, checkOutDate)) {
            forwardWithError(request, response, "Check-out date must be after check-in date.");
            return;
        }

        int guests = 1;
        try {
            guests = Integer.parseInt(guestCountStr);
        } catch (Exception ignored) {}

        Room room = roomService.findById(roomNumber);
        if (room == null) {
            forwardWithError(request, response, "Selected room was not found.");
            return;
        }
        if (!room.isAvailable()) {
            forwardWithError(request, response, "Room #" + roomNumber + " is currently occupied or unavailable.");
            return;
        }
        if (guests < 1 || guests > room.getMaxOccupancy()) {
            forwardWithError(request, response, "Room #" + roomNumber + " allows between 1 and " + room.getMaxOccupancy() + " guests.");
            return;
        }

        double totalCost = reservationService.calculateReservationCost(roomNumber, guestUsername, checkInDate, checkOutDate, guests);

        String reservationId = reservationService.generateNextReservationId();
        Reservation newRes = new Reservation(reservationId, guestUsername.trim(), roomNumber.trim(), checkInDate, checkOutDate, 
                guests, ReservationStatus.CONFIRMED, totalCost, specialRequests, LocalDate.now().toString());

        boolean saved = reservationService.save(newRes);
        if (saved) {
            response.sendRedirect(request.getContextPath() + "/reservations?action=list&success=" + 
                    urlEncode("Reservation #" + reservationId + " confirmed! Total: Rs. " + String.format("%,.2f", totalCost)));
        } else {
            forwardWithError(request, response, "Failed to save reservation.");
        }
    }

    private void handleUpdateReservation(HttpServletRequest request, HttpServletResponse response, User currentUser) 
            throws ServletException, IOException {
        String reservationId = request.getParameter("reservationId");
        Reservation existing = reservationService.findById(reservationId);
        if (existing == null) {
            response.sendRedirect(request.getContextPath() + "/reservations?action=list&error=" + urlEncode("Reservation not found for update"));
            return;
        }
        if (!currentUser.isStaff() && !currentUser.getUsername().equalsIgnoreCase(existing.getGuestUsername())) {
            response.sendRedirect(request.getContextPath() + "/reservations?action=list&error=" + urlEncode("Access denied: You can only update your own bookings."));
            return;
        }

        String roomNumber = request.getParameter("roomNumber");
        String checkInDate = request.getParameter("checkInDate");
        String checkOutDate = request.getParameter("checkOutDate");
        String guestCountStr = request.getParameter("numberOfGuests");
        String statusStr = request.getParameter("status");
        String specialRequests = request.getParameter("specialRequests");

        if (!ValidationUtil.isCheckOutAfterCheckIn(checkInDate, checkOutDate)) {
            response.sendRedirect(request.getContextPath() + "/reservations?action=edit&id=" + urlEncode(reservationId) + "&error=" + 
                    urlEncode("Check-out date must be after check-in date."));
            return;
        }

        int guests = 1;
        try { guests = Integer.parseInt(guestCountStr); } catch (Exception ignored) {}

        Room targetRoom = roomService.findById(roomNumber);
        if (targetRoom == null) {
            response.sendRedirect(request.getContextPath() + "/reservations?action=edit&id=" + urlEncode(reservationId) + "&error=" + 
                    urlEncode("Selected room not found."));
            return;
        }
        if (!roomNumber.equalsIgnoreCase(existing.getRoomNumber()) && !targetRoom.isAvailable()) {
            response.sendRedirect(request.getContextPath() + "/reservations?action=edit&id=" + urlEncode(reservationId) + "&error=" + 
                    urlEncode("Room #" + roomNumber + " is currently occupied. Please choose an available room."));
            return;
        }
        if (guests < 1 || guests > targetRoom.getMaxOccupancy()) {
            response.sendRedirect(request.getContextPath() + "/reservations?action=edit&id=" + urlEncode(reservationId) + "&error=" + 
                    urlEncode("Room #" + roomNumber + " max capacity is " + targetRoom.getMaxOccupancy() + " guests."));
            return;
        }

        existing.setRoomNumber(roomNumber);
        existing.setCheckInDate(checkInDate);
        existing.setCheckOutDate(checkOutDate);
        existing.setNumberOfGuests(guests);
        if (currentUser.isStaff() && statusStr != null && !statusStr.trim().isEmpty()) {
            existing.setStatus(ReservationStatus.fromString(statusStr));
        }
        existing.setSpecialRequests(specialRequests);

        double recalculated = reservationService.calculateReservationCost(roomNumber, existing.getGuestUsername(), checkInDate, checkOutDate, guests);
        existing.setTotalAmount(recalculated);

        boolean updated = reservationService.update(existing);
        if (updated) {
            response.sendRedirect(request.getContextPath() + "/reservations?action=list&success=" + 
                    urlEncode("Reservation #" + reservationId + " updated successfully."));
        } else {
            response.sendRedirect(request.getContextPath() + "/reservations?action=edit&id=" + urlEncode(reservationId) + "&error=" + 
                    urlEncode("Failed to update reservation in storage."));
        }
    }

    private void handleStatusTransition(HttpServletRequest request, HttpServletResponse response, User currentUser, ReservationStatus newStatus) 
            throws IOException {
        String id = request.getParameter("id");
        Reservation existing = reservationService.findById(id);
        if (existing == null) {
            response.sendRedirect(request.getContextPath() + "/reservations?action=list&error=" + urlEncode("Reservation #" + id + " not found."));
            return;
        }
        if (!currentUser.isStaff() && !currentUser.getUsername().equalsIgnoreCase(existing.getGuestUsername())) {
            response.sendRedirect(request.getContextPath() + "/reservations?action=list&error=" + urlEncode("Access denied: You can only cancel your own reservations."));
            return;
        }

        boolean updated = reservationService.updateStatus(id, newStatus);
        if (updated) {
            response.sendRedirect(request.getContextPath() + "/reservations?action=list&success=" + 
                    urlEncode("Reservation #" + id + " marked as " + newStatus.getLabel() + "."));
        } else {
            response.sendRedirect(request.getContextPath() + "/reservations?action=list&error=" + 
                    urlEncode("Failed to update status for #" + id));
        }
    }

    private void handleDeleteReservation(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        String id = request.getParameter("id");
        boolean deleted = reservationService.delete(id);
        if (deleted) {
            response.sendRedirect(request.getContextPath() + "/reservations?action=list&success=" + 
                    urlEncode("Reservation #" + id + " permanently removed."));
        } else {
            response.sendRedirect(request.getContextPath() + "/reservations?action=list&error=" + 
                    urlEncode("Failed to delete reservation #" + id));
        }
    }

    private void forwardWithError(HttpServletRequest request, HttpServletResponse response, String errorMsg) 
            throws ServletException, IOException {
        request.setAttribute("errorMessage", errorMsg);
        request.setAttribute("availableRooms", roomService.findAll());
        request.setAttribute("users", userService.findAll());
        request.setAttribute("formMode", "create");
        request.getRequestDispatcher("/reservations/reservation-form.jsp").forward(request, response);
    }

    private String urlEncode(String text) {
        if (text == null) return "";
        try {
            return URLEncoder.encode(text, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return text;
        }
    }
}
