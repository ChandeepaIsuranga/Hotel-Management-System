<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.hotel.model.*" %>
<%@ page import="com.hotel.service.*" %>
<%
    User currentUser = (User) session.getAttribute("currentUser");
    if (currentUser == null) {
        response.sendRedirect(request.getContextPath() + "/auth?action=login");
        return;
    }

    Reservation res = (Reservation) request.getAttribute("reservation");
    if (res == null) {
        String idParam = request.getParameter("id");
        if (idParam != null && !idParam.trim().isEmpty()) {
            res = ReservationService.getInstance().findById(idParam.trim());
        }
    }
    if (res == null) {
        response.sendRedirect(request.getContextPath() + "/reservations?action=list");
        return;
    }
    if (!currentUser.isStaff() && !currentUser.getUsername().equalsIgnoreCase(res.getGuestUsername())) {
        response.sendRedirect(request.getContextPath() + "/reservations?action=list");
        return;
    }

    Room room = (Room) request.getAttribute("room");
    if (room == null) {
        room = RoomService.getInstance().findById(res.getRoomNumber());
    }

    User guest = (User) request.getAttribute("guest");
    if (guest == null) {
        guest = UserService.getInstance().findById(res.getGuestUsername());
    }

    int nights = res.calculateNights();
    double baseNightly = (room != null) ? room.getBasePricePerNight() : (res.getTotalAmount() / Math.max(1, nights));
    double subtotal = baseNightly * nights;
    double discountFraction = 0.0;
    String tierName = "Standard";
    if (guest instanceof GuestUser) {
        discountFraction = ((GuestUser) guest).calculateDiscountRate();
        tierName = ((GuestUser) guest).getLoyaltyTier();
    }
    double discountAmount = subtotal * discountFraction;
    String pageTitle = "Invoice " + res.getReservationId();
%>

<jsp:include page="/includes/header.jsp">
    <jsp:param name="title" value="<%= pageTitle %>" />
</jsp:include>
<jsp:include page="/includes/navbar.jsp">
    <jsp:param name="active" value="reservations" />
</jsp:include>

<main class="py-4">
    <div class="container" style="max-width: 850px;">
        <!-- Top Toolbar (Hidden when printing) -->
        <div class="d-flex justify-content-between align-items-center mb-3 no-print">
            <a href="${pageContext.request.contextPath}/reservations?action=list" class="btn btn-outline-secondary btn-sm">
                <i class="bi bi-arrow-left me-1"></i> Back to Reservations
            </a>
            <div class="d-flex gap-2">
                <button type="button" class="btn btn-gold btn-sm" onclick="window.print()">
                    <i class="bi bi-printer-fill me-1"></i> Print / Save as PDF
                </button>
            </div>
        </div>

        <!-- Official Invoice Card -->
        <div class="hotel-card p-4 p-md-5">
            <!-- Header -->
            <div class="row align-items-center border-bottom pb-4 mb-4">
                <div class="col-sm-7">
                    <h2 class="hotel-brand text-primary mb-1">Grand Horizon Luxury Resort</h2>
                    <p class="text-muted small mb-0">100 Galle Face Ocean Drive, Colombo 03, Sri Lanka</p>
                    <p class="text-muted small mb-0">Tel: +94 (11) 234-5678 &bull; Email: reservations@grandhorizon.com</p>
                </div>
                <div class="col-sm-5 text-sm-end mt-3 mt-sm-0">
                    <h3 class="text-uppercase fw-bold text-dark mb-1">Tax Invoice</h3>
                    <div class="fw-bold text-gold fs-5"><%= res.getReservationId() %></div>
                    <div class="small text-muted">Date: <%= res.getBookingDate() %></div>
                    <span class="badge <%= res.getStatus().getBadgeClass() %> mt-1"><%= res.getStatus().getLabel() %></span>
                </div>
            </div>

            <!-- Billed To & Room Details -->
            <div class="row g-4 mb-4">
                <div class="col-sm-6">
                    <h6 class="text-uppercase fw-bold text-muted small">Guest Details</h6>
                    <div class="fw-bold fs-6"><%= (guest != null) ? guest.getFullName() : res.getGuestUsername() %></div>
                    <div class="small text-muted">Username: @<%= res.getGuestUsername() %></div>
                    <% if (guest != null) { %>
                        <div class="small text-muted">Email: <%= guest.getEmail() %></div>
                        <div class="small text-muted">Phone: <%= guest.getPhoneNumber() %></div>
                        <% if (guest instanceof GuestUser) { %>
                            <div class="small mt-1">
                                Membership Tier: <span class="badge bg-gold-light text-dark"><%= tierName %></span>
                                (<%= Math.round(discountFraction * 100) %>% Savings)
                            </div>
                        <% } %>
                    <% } %>
                </div>
                <div class="col-sm-6 text-sm-end">
                    <h6 class="text-uppercase fw-bold text-muted small">Stay &amp; Room Details</h6>
                    <div>Room: <strong>#<%= res.getRoomNumber() %></strong> (<%= (room != null) ? room.getRoomType().getDisplayName() : "Standard Room" %>)</div>
                    <div class="small text-muted">Check-In: <strong><%= res.getCheckInDate() %></strong></div>
                    <div class="small text-muted">Check-Out: <strong><%= res.getCheckOutDate() %></strong></div>
                    <div class="small text-muted">Duration: <strong><%= nights %> Night(s) &bull; <%= res.getNumberOfGuests() %> Guest(s)</strong></div>
                </div>
            </div>

            <!-- Invoice Item Table -->
            <div class="table-responsive mb-4">
                <table class="table hotel-table">
                    <thead>
                        <tr>
                            <th>Item Description</th>
                            <th class="text-center">Rate / Night</th>
                            <th class="text-center">Nights</th>
                            <th class="text-end">Subtotal</th>
                        </tr>
                    </thead>
                    <tbody>
                        <tr>
                            <td>
                                <strong><%= (room != null) ? room.getRoomType().getDisplayName() : "Hotel Room" %> - Room #<%= res.getRoomNumber() %></strong>
                                <div class="small text-muted"><%= (room != null) ? room.getDescription() : "Accommodation stay" %></div>
                                <% if (res.getSpecialRequests() != null && !"None".equalsIgnoreCase(res.getSpecialRequests())) { %>
                                    <div class="small text-secondary fst-italic">Special Notes: <%= res.getSpecialRequests() %></div>
                                <% } %>
                            </td>
                            <td class="text-center">Rs. <%= String.format("%,.2f", baseNightly) %></td>
                            <td class="text-center"><%= nights %></td>
                            <td class="text-end fw-semibold">Rs. <%= String.format("%,.2f", subtotal) %></td>
                        </tr>
                    </tbody>
                </table>
            </div>

            <!-- Financial Totals -->
            <div class="row justify-content-end mb-4">
                <div class="col-md-6 col-lg-5">
                    <ul class="list-group list-group-flush border rounded-3">
                        <li class="list-group-item d-flex justify-content-between">
                            <span class="text-muted">Stay Subtotal:</span>
                            <span>Rs. <%= String.format("%,.2f", subtotal) %></span>
                        </li>
                        <% if (discountAmount > 0.0) { %>
                            <li class="list-group-item d-flex justify-content-between text-success">
                                <span>Loyalty Tier Discount (<%= tierName %>):</span>
                                <span>-Rs. <%= String.format("%,.2f", discountAmount) %></span>
                            </li>
                        <% } %>
                        <li class="list-group-item d-flex justify-content-between align-items-center bg-light">
                            <strong class="fs-5 text-dark">Grand Total:</strong>
                            <strong class="fs-4 text-gold">Rs. <%= String.format("%,.2f", res.getTotalAmount()) %></strong>
                        </li>
                    </ul>
                </div>
            </div>

            <!-- Footer Notes -->
            <div class="border-top pt-3 text-muted small text-center">
                <p class="mb-1">Thank you for choosing Grand Horizon Luxury Resort. We wish you an unforgettable stay!</p>
                <p class="mb-0 text-secondary">Official Electronic Tax Invoice &bull; Grand Horizon Luxury Resort, Colombo 03</p>
            </div>
        </div>
    </div>
</main>

<%@ include file="/includes/footer.jsp" %>
