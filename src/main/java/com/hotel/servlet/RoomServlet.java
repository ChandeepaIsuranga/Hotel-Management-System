package com.hotel.servlet;

import com.hotel.model.*;
import com.hotel.service.RoomService;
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
import java.util.List;

/**
 * Controller Servlet for Room Management & Catalog Browsing.
 * Enforces role-based access control:
 * - Admin / Staff: Add, Edit, Delete, View, Search Rooms.
 * - Client / Guest: Browse, Search, Filter, and View Room Details.
 */
@WebServlet(name = "RoomServlet", urlPatterns = {"/rooms"})
public class RoomServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private RoomService roomService;

    @Override
    public void init() throws ServletException {
        super.init();
        this.roomService = RoomService.getInstance();
    }

    private User getLoggedInUser(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User currentUser = (session != null) ? (User) session.getAttribute("currentUser") : null;
        if (currentUser == null) {
            response.sendRedirect(request.getContextPath() + "/auth?action=login");
            return null;
        }
        return currentUser;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User currentUser = (session != null) ? (User) session.getAttribute("currentUser") : null;

        String action = request.getParameter("action");
        if (action == null || action.trim().isEmpty()) {
            action = "list";
        }

        switch (action.toLowerCase()) {
            case "new":
            case "add":
                if (currentUser == null) {
                    response.sendRedirect(request.getContextPath() + "/auth?action=login");
                    return;
                }
                if (!currentUser.isStaff()) {
                    response.sendRedirect(request.getContextPath() + "/rooms?action=list&error=" + urlEncode("Access denied: Staff or Administrator access required to add rooms."));
                    return;
                }
                showAddForm(request, response);
                break;
            case "edit":
                if (currentUser == null) {
                    response.sendRedirect(request.getContextPath() + "/auth?action=login");
                    return;
                }
                if (!currentUser.isStaff()) {
                    response.sendRedirect(request.getContextPath() + "/rooms?action=list&error=" + urlEncode("Access denied: Staff or Administrator access required to edit rooms."));
                    return;
                }
                showEditForm(request, response);
                break;
            case "view":
                showRoomDetails(request, response);
                break;
            case "delete":
                if (currentUser == null) {
                    response.sendRedirect(request.getContextPath() + "/auth?action=login");
                    return;
                }
                if (!currentUser.isStaff()) {
                    response.sendRedirect(request.getContextPath() + "/rooms?action=list&error=" + urlEncode("Access denied: Staff or Administrator access required to delete rooms."));
                    return;
                }
                handleDeleteRoom(request, response);
                break;
            case "list":
            default:
                listRooms(request, response);
                break;
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        User currentUser = getLoggedInUser(request, response);
        if (currentUser == null) return;

        if (!currentUser.isStaff()) {
            response.sendRedirect(request.getContextPath() + "/rooms?action=list&error=" + urlEncode("Access denied: Staff or Administrator access required."));
            return;
        }

        String action = request.getParameter("action");
        if (action == null) {
            action = "create";
        }

        switch (action.toLowerCase()) {
            case "update":
                handleUpdateRoom(request, response);
                break;
            case "create":
            case "add":
            default:
                handleCreateRoom(request, response);
                break;
        }
    }

    // --- Action Handlers ---

    private void listRooms(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        String type = request.getParameter("type");
        String avail = request.getParameter("availableOnly");
        String maxPriceStr = request.getParameter("maxPrice");
        String q = request.getParameter("q");

        Boolean availableOnly = "true".equalsIgnoreCase(avail) ? Boolean.TRUE : null;
        Double maxPrice = null;
        if (maxPriceStr != null && !maxPriceStr.trim().isEmpty()) {
            try {
                maxPrice = Double.parseDouble(maxPriceStr.trim());
            } catch (NumberFormatException ignored) {}
        }

        List<Room> rooms = roomService.searchRooms(type, availableOnly, maxPrice, q);

        request.setAttribute("roomList", rooms);
        request.setAttribute("selectedType", type != null ? type : "ALL");
        request.setAttribute("availableOnly", availableOnly);
        request.setAttribute("maxPrice", maxPrice);
        request.setAttribute("searchQuery", q != null ? q : "");
        request.getRequestDispatcher("/rooms/room-list.jsp").forward(request, response);
    }

    private void showAddForm(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        request.setAttribute("formMode", "create");
        request.getRequestDispatcher("/rooms/room-form.jsp").forward(request, response);
    }

    private void showEditForm(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        String roomNumber = request.getParameter("roomNumber");
        Room room = roomService.findById(roomNumber);
        if (room == null) {
            response.sendRedirect(request.getContextPath() + "/rooms?action=list&error=" + urlEncode("Room not found"));
            return;
        }
        request.setAttribute("room", room);
        request.setAttribute("formMode", "edit");
        request.getRequestDispatcher("/rooms/room-form.jsp").forward(request, response);
    }

    private void showRoomDetails(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        String roomNumber = request.getParameter("roomNumber");
        Room room = roomService.findById(roomNumber);
        if (room == null) {
            response.sendRedirect(request.getContextPath() + "/rooms?action=list&error=" + urlEncode("Room not found"));
            return;
        }
        request.setAttribute("room", room);
        request.getRequestDispatcher("/rooms/room-details.jsp").forward(request, response);
    }

    private void handleCreateRoom(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        String roomNumber = request.getParameter("roomNumber");
        String roomTypeStr = request.getParameter("roomType");
        String priceStr = request.getParameter("basePrice");
        String occupancyStr = request.getParameter("maxOccupancy");
        String bedType = request.getParameter("bedType");
        boolean hasBalcony = "on".equalsIgnoreCase(request.getParameter("hasBalcony")) || "true".equalsIgnoreCase(request.getParameter("hasBalcony"));
        boolean hasOceanView = "on".equalsIgnoreCase(request.getParameter("hasOceanView")) || "true".equalsIgnoreCase(request.getParameter("hasOceanView"));
        boolean isAvailable = "on".equalsIgnoreCase(request.getParameter("isAvailable")) || "true".equalsIgnoreCase(request.getParameter("isAvailable"));
        String description = request.getParameter("description");

        if (!ValidationUtil.isValidRoomNumber(roomNumber)) {
            forwardWithError(request, response, "Please enter a valid room number (e.g. 101, 204).");
            return;
        }
        roomNumber = roomNumber.trim();
        if (roomService.findById(roomNumber) != null) {
            forwardWithError(request, response, "Room #" + roomNumber + " already exists in inventory.");
            return;
        }

        double basePrice;
        int maxOccupancy;
        try {
            basePrice = Double.parseDouble(priceStr);
            maxOccupancy = Integer.parseInt(occupancyStr);
        } catch (Exception e) {
            forwardWithError(request, response, "Invalid price or occupancy format.");
            return;
        }

        if (!ValidationUtil.isValidPrice(basePrice)) {
            forwardWithError(request, response, "Nightly price must be between Rs. 100 and Rs. 5,000,000.");
            return;
        }
        if (!ValidationUtil.isValidOccupancy(maxOccupancy)) {
            forwardWithError(request, response, "Occupancy must be between 1 and 10 guests.");
            return;
        }

        RoomType type = RoomType.fromString(roomTypeStr);
        Room newRoom;

        switch (type) {
            case SUITE:
                int sqft = 850;
                try { sqft = Integer.parseInt(request.getParameter("livingAreaSquareFeet")); } catch (Exception ignored) {}
                boolean jacuzzi = "on".equalsIgnoreCase(request.getParameter("hasJacuzzi"));
                boolean butler = "on".equalsIgnoreCase(request.getParameter("hasButlerService"));
                newRoom = new SuiteRoom(roomNumber, basePrice, maxOccupancy, bedType, hasBalcony, hasOceanView, isAvailable, description, sqft, jacuzzi, butler);
                break;
            case DELUXE:
                boolean miniBar = "on".equalsIgnoreCase(request.getParameter("hasMiniBar"));
                boolean breakfast = "on".equalsIgnoreCase(request.getParameter("complimentaryBreakfast"));
                newRoom = new DeluxeRoom(roomNumber, basePrice, maxOccupancy, bedType, hasBalcony, hasOceanView, isAvailable, description, miniBar, breakfast);
                break;
            case STANDARD:
            default:
                boolean workDesk = "on".equalsIgnoreCase(request.getParameter("hasWorkDesk"));
                newRoom = new StandardRoom(roomNumber, basePrice, maxOccupancy, bedType, hasBalcony, hasOceanView, isAvailable, description, workDesk);
                break;
        }

        boolean saved = roomService.save(newRoom);
        if (saved) {
            response.sendRedirect(request.getContextPath() + "/rooms?action=list&success=" + 
                    urlEncode("Room #" + roomNumber + " added successfully!"));
        } else {
            forwardWithError(request, response, "Failed to save room to storage.");
        }
    }

    private void handleUpdateRoom(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        String roomNumber = request.getParameter("roomNumber");
        Room existing = roomService.findById(roomNumber);
        if (existing == null) {
            response.sendRedirect(request.getContextPath() + "/rooms?action=list&error=" + urlEncode("Room not found for update"));
            return;
        }

        try {
            double price = Double.parseDouble(request.getParameter("basePrice"));
            int occupancy = Integer.parseInt(request.getParameter("maxOccupancy"));
            if (!ValidationUtil.isValidPrice(price) || !ValidationUtil.isValidOccupancy(occupancy)) {
                response.sendRedirect(request.getContextPath() + "/rooms?action=edit&roomNumber=" + urlEncode(roomNumber) + "&error=" + 
                        urlEncode("Price or occupancy out of allowed range."));
                return;
            }
            existing.setBasePricePerNight(price);
            existing.setMaxOccupancy(occupancy);
        } catch (Exception e) {
            response.sendRedirect(request.getContextPath() + "/rooms?action=edit&roomNumber=" + urlEncode(roomNumber) + "&error=" + 
                    urlEncode("Invalid number format for price or occupancy."));
            return;
        }

        existing.setBedType(request.getParameter("bedType"));
        existing.setHasBalcony("on".equalsIgnoreCase(request.getParameter("hasBalcony")) || "true".equalsIgnoreCase(request.getParameter("hasBalcony")));
        existing.setHasOceanView("on".equalsIgnoreCase(request.getParameter("hasOceanView")) || "true".equalsIgnoreCase(request.getParameter("hasOceanView")));
        existing.setAvailable("on".equalsIgnoreCase(request.getParameter("isAvailable")) || "true".equalsIgnoreCase(request.getParameter("isAvailable")));
        existing.setDescription(request.getParameter("description"));

        if (existing instanceof StandardRoom) {
            ((StandardRoom) existing).setHasWorkDesk("on".equalsIgnoreCase(request.getParameter("hasWorkDesk")));
        } else if (existing instanceof DeluxeRoom) {
            ((DeluxeRoom) existing).setHasMiniBar("on".equalsIgnoreCase(request.getParameter("hasMiniBar")));
            ((DeluxeRoom) existing).setComplimentaryBreakfast("on".equalsIgnoreCase(request.getParameter("complimentaryBreakfast")));
        } else if (existing instanceof SuiteRoom) {
            try {
                int sqft = Integer.parseInt(request.getParameter("livingAreaSquareFeet"));
                ((SuiteRoom) existing).setLivingAreaSquareFeet(sqft);
            } catch (Exception ignored) {}
            ((SuiteRoom) existing).setHasJacuzzi("on".equalsIgnoreCase(request.getParameter("hasJacuzzi")));
            ((SuiteRoom) existing).setHasButlerService("on".equalsIgnoreCase(request.getParameter("hasButlerService")));
        }

        boolean updated = roomService.update(existing);
        if (updated) {
            response.sendRedirect(request.getContextPath() + "/rooms?action=list&success=" + 
                    urlEncode("Room #" + roomNumber + " updated successfully!"));
        } else {
            response.sendRedirect(request.getContextPath() + "/rooms?action=edit&roomNumber=" + urlEncode(roomNumber) + "&error=" + 
                    urlEncode("Failed to persist room update."));
        }
    }

    private void handleDeleteRoom(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        String roomNumber = request.getParameter("roomNumber");
        boolean deleted = roomService.delete(roomNumber);
        if (deleted) {
            response.sendRedirect(request.getContextPath() + "/rooms?action=list&success=" + 
                    urlEncode("Room #" + roomNumber + " removed from catalog."));
        } else {
            response.sendRedirect(request.getContextPath() + "/rooms?action=list&error=" + 
                    urlEncode("Failed to delete room #" + roomNumber));
        }
    }

    private void forwardWithError(HttpServletRequest request, HttpServletResponse response, String errorMsg) 
            throws ServletException, IOException {
        request.setAttribute("errorMessage", errorMsg);
        request.setAttribute("formMode", "create");
        request.getRequestDispatcher("/rooms/room-form.jsp").forward(request, response);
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
