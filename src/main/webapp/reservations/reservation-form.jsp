<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.List" %>
<%@ page import="com.hotel.model.*" %>
<%@ page import="com.hotel.service.RoomService" %>
<%@ page import="com.hotel.service.UserService" %>
<%@ page import="java.time.LocalDate" %>
<%
    User currentUser = (User) session.getAttribute("currentUser");
    if (currentUser == null) {
        response.sendRedirect(request.getContextPath() + "/auth?action=login");
        return;
    }
    boolean isStaff = currentUser.isStaff();

    String formMode = (String) request.getAttribute("formMode");
    if (formMode == null) formMode = "create";
    boolean isEdit = "edit".equalsIgnoreCase(formMode);
    Reservation res = (Reservation) request.getAttribute("reservation");
    List<Room> rooms = (List<Room>) request.getAttribute("availableRooms");
    if (rooms == null) {
        rooms = RoomService.getInstance().findAll();
    }
    List<User> users = (List<User>) request.getAttribute("users");
    if (users == null) {
        users = UserService.getInstance().findAll();
    }
    String preSelectedRoom = (String) request.getAttribute("preSelectedRoom");

    String todayStr = LocalDate.now().toString();
    String defaultTomorrow = LocalDate.now().plusDays(2).toString();
    String pageTitle = (isEdit && res != null) ? "Modify Reservation #" + res.getReservationId() : "Book Hotel Room";

    double currentGuestDiscount = (currentUser instanceof GuestUser) ? ((GuestUser) currentUser).calculateDiscountRate() : 0.0;
%>

<jsp:include page="/includes/header.jsp">
    <jsp:param name="title" value="<%= pageTitle %>" />
</jsp:include>
<jsp:include page="/includes/navbar.jsp">
    <jsp:param name="active" value="reservations" />
</jsp:include>

<main class="py-4">
    <div class="container" style="max-width: 850px;">
        <!-- Breadcrumb -->
        <nav aria-label="breadcrumb">
            <ol class="breadcrumb mb-1">
                <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/dashboard">Dashboard</a></li>
                <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/reservations?action=list"><%= isStaff ? "Reservations" : "My Bookings" %></a></li>
                <li class="breadcrumb-item active" aria-current="page"><%= (isEdit && res != null) ? "Edit Reservation" : "New Booking" %></li>
            </ol>
        </nav>
        <h2 class="mb-1"><%= (isEdit && res != null) ? "Modify Booking #" + res.getReservationId() : "New Room Reservation" %></h2>
        <p class="text-muted small mb-4">Select your room category, stay dates, and preferences for instant confirmation.</p>

        <%@ include file="/includes/alerts.jsp" %>

        <div class="hotel-card">
            <div class="hotel-card-header bg-light">
                <h5 class="mb-0 text-dark">
                    <i class="bi <%= (isEdit && res != null) ? "bi-pencil-square" : "bi-calendar-check-fill" %> text-gold me-2"></i>
                    <%= (isEdit && res != null) ? "Reservation Details: #" + res.getReservationId() : "Guest & Room Reservation Details" %>
                </h5>
            </div>
            <div class="card-body p-4">
                <form action="${pageContext.request.contextPath}/reservations" method="post">
                    <input type="hidden" name="action" value='<%= isEdit ? "update" : "create" %>'>
                    <% if (isEdit && res != null) { %>
                        <input type="hidden" name="reservationId" value="<%= res.getReservationId() %>">
                    <% } %>

                    <div class="row g-3">
                        <!-- Guest Account Selection (Locked to self for Clients, selectable for Staff/Admin) -->
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Guest Account <span class="text-danger">*</span></label>
                            <% if (isEdit && res != null) { %>
                                <input type="text" name="guestUsername" class="form-control bg-light" value="<%= res.getGuestUsername() %>" readonly>
                            <% } else if (!isStaff) { %>
                                <input type="text" class="form-control bg-light" 
                                       value="<%= currentUser.getFullName() %> (@<%= currentUser.getUsername() %>)" readonly>
                                <input type="hidden" name="guestUsername" id="guestUsernameSelect" 
                                       value="<%= currentUser.getUsername() %>" data-discount="<%= currentGuestDiscount %>">
                                <% if (currentGuestDiscount > 0) { %>
                                    <div class="form-text text-success fw-semibold">
                                        <i class="bi bi-award-fill me-1"></i> Your <%= ((GuestUser) currentUser).getLoyaltyTier() %> discount (<%= Math.round(currentGuestDiscount * 100) %>%) applies automatically!
                                    </div>
                                <% } %>
                            <% } else { %>
                                <select name="guestUsername" id="guestUsernameSelect" class="form-select" required>
                                    <option value="" data-discount="0">-- Choose Registered Guest --</option>
                                    <%
                                        if (users != null) {
                                            for (User u : users) {
                                                if ("GUEST".equalsIgnoreCase(u.getRole())) {
                                                    double disc = (u instanceof GuestUser) ? ((GuestUser) u).calculateDiscountRate() : 0.0;
                                    %>
                                        <option value="<%= u.getUsername() %>" data-discount="<%= disc %>">
                                            <%= u.getFullName() %> (@<%= u.getUsername() %> - <%= (u instanceof GuestUser) ? ((GuestUser) u).getLoyaltyTier() : u.getRole() %>)
                                        </option>
                                    <%
                                                }
                                            }
                                        }
                                    %>
                                </select>
                                <div class="form-text">
                                    Need a new guest account? 
                                    <a href="${pageContext.request.contextPath}/users?action=register">Register guest here</a>.
                                </div>
                            <% } %>
                        </div>

                        <!-- Room Selection -->
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Select Room <span class="text-danger">*</span></label>
                            <select name="roomNumber" id="roomSelect" class="form-select" required>
                                <option value="">-- Select Available Room --</option>
                                <%
                                    if (rooms != null) {
                                        for (Room rm : rooms) {
                                            boolean selected = (isEdit && res != null && rm.getRoomNumber().equalsIgnoreCase(res.getRoomNumber())) ||
                                                               (!isEdit && rm.getRoomNumber().equalsIgnoreCase(preSelectedRoom));
                                %>
                                    <option value="<%= rm.getRoomNumber() %>" 
                                            data-price="<%= rm.getBasePricePerNight() %>" 
                                            data-type="<%= rm.getRoomType().name() %>" 
                                            data-ocean="<%= rm.isHasOceanView() %>" 
                                            <%= selected ? "selected" : "" %> 
                                            <%= (!selected && !rm.isAvailable()) ? "disabled" : "" %>>
                                        Room #<%= rm.getRoomNumber() %> - <%= rm.getRoomType().getDisplayName() %> 
                                        (Rs. <%= String.format("%,.2f", rm.getBasePricePerNight()) %>/night<%= !rm.isAvailable() ? " [Occupied]" : "" %>)
                                    </option>
                                <%
                                        }
                                    }
                                %>
                            </select>
                        </div>

                        <!-- Check-in Date -->
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Check-In Date <span class="text-danger">*</span></label>
                            <input type="date" name="checkInDate" id="checkInDate" class="form-control" 
                                   value='<%= (res != null) ? res.getCheckInDate() : todayStr %>' required <%= isEdit ? "" : "min='" + todayStr + "'" %>>
                        </div>

                        <!-- Check-out Date -->
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Check-Out Date <span class="text-danger">*</span></label>
                            <input type="date" name="checkOutDate" id="checkOutDate" class="form-control" 
                                   value='<%= (res != null) ? res.getCheckOutDate() : defaultTomorrow %>' required <%= isEdit ? "" : "min='" + todayStr + "'" %>>
                        </div>

                        <!-- Number of Guests -->
                        <div class="col-md-4">
                            <label class="form-label fw-semibold">Number of Guests <span class="text-danger">*</span></label>
                            <input type="number" name="numberOfGuests" id="numberOfGuests" class="form-control" 
                                   value='<%= (res != null) ? res.getNumberOfGuests() : 2 %>' min="1" max="10" required>
                        </div>

                        <!-- Status (Edit Mode - Staff/Admin Only) -->
                        <% if (isStaff && isEdit && res != null) { %>
                            <div class="col-md-4">
                                <label class="form-label fw-semibold">Reservation Status</label>
                                <select name="status" class="form-select">
                                    <option value="CONFIRMED" <%= res.getStatus() == ReservationStatus.CONFIRMED ? "selected" : "" %>>Confirmed</option>
                                    <option value="CHECKED_IN" <%= res.getStatus() == ReservationStatus.CHECKED_IN ? "selected" : "" %>>Checked In</option>
                                    <option value="CHECKED_OUT" <%= res.getStatus() == ReservationStatus.CHECKED_OUT ? "selected" : "" %>>Checked Out</option>
                                    <option value="CANCELLED" <%= res.getStatus() == ReservationStatus.CANCELLED ? "selected" : "" %>>Cancelled</option>
                                </select>
                            </div>
                        <% } %>

                        <!-- Live Billing Preview Banner -->
                        <div class="col-12">
                            <div class="p-3 bg-light rounded-3 border d-flex flex-wrap justify-content-between align-items-center">
                                <div>
                                    <span class="text-muted small d-block">Estimated Stay Duration:</span>
                                    <strong id="stayNightsDisplay" class="fs-6">Calculating...</strong>
                                </div>
                                <div class="text-md-end mt-2 mt-md-0">
                                    <span class="text-muted small d-block">Estimated Total Bill:</span>
                                    <span id="estimatedPriceDisplay" class="fw-bold fs-4 text-gold">Rs. 0.00</span>
                                </div>
                            </div>
                        </div>

                        <!-- Special Requests -->
                        <div class="col-12">
                            <label class="form-label fw-semibold">Special Requests / Preferences</label>
                            <textarea name="specialRequests" class="form-control" rows="3" 
                                      placeholder="e.g. Late check-in, quiet floor, floral arrangement, airport pickup..."><%= (res != null && res.getSpecialRequests() != null) ? res.getSpecialRequests() : "" %></textarea>
                        </div>
                    </div>

                    <hr class="my-4">

                    <div class="d-flex justify-content-end gap-2">
                        <a href="${pageContext.request.contextPath}/reservations?action=list" class="btn btn-outline-secondary px-4">Cancel</a>
                        <button type="submit" class="btn btn-gold px-4">
                            <i class="bi <%= isEdit ? "bi-check-circle" : "bi-check2-circle" %> me-1"></i>
                            <%= isEdit ? "Save Booking Changes" : "Confirm & Save Reservation" %>
                        </button>
                    </div>
                </form>
            </div>
        </div>
    </div>
</main>

<%@ include file="/includes/footer.jsp" %>
