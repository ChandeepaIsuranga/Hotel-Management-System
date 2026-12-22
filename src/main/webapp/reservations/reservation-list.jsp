<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.Collections" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.stream.Collectors" %>
<%@ page import="com.hotel.model.*" %>
<%@ page import="com.hotel.service.ReservationService" %>
<%
    User currentUser = (User) session.getAttribute("currentUser");
    if (currentUser == null) {
        response.sendRedirect(request.getContextPath() + "/auth?action=login");
        return;
    }
    boolean isStaff = currentUser.isStaff();

    List<Reservation> reservations = (List<Reservation>) request.getAttribute("reservationList");
    if (reservations == null) {
        reservations = ReservationService.getInstance().findAll();
        if (!isStaff) {
            final String myUser = currentUser.getUsername();
            reservations = reservations.stream()
                    .filter(r -> myUser.equalsIgnoreCase(r.getGuestUsername()))
                    .collect(Collectors.toList());
        }
        Collections.reverse(reservations);
    }
    String searchQuery = (String) request.getAttribute("searchQuery");
    if (searchQuery == null) searchQuery = "";
    String selectedStatus = (String) request.getAttribute("selectedStatus");
    if (selectedStatus == null) selectedStatus = "ALL";
    String listTitle = isStaff ? "Reservation Management" : "My Bookings & Stays";
%>

<jsp:include page="/includes/header.jsp">
    <jsp:param name="title" value="<%= listTitle %>" />
</jsp:include>
<jsp:include page="/includes/navbar.jsp">
    <jsp:param name="active" value="reservations" />
</jsp:include>

<main class="py-4">
    <div class="container-fluid px-lg-5">
        <!-- Breadcrumb & Header -->
        <div class="d-flex flex-wrap justify-content-between align-items-center mb-4 gap-2">
            <div>
                <nav aria-label="breadcrumb">
                    <ol class="breadcrumb mb-1">
                        <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/dashboard" class="text-decoration-none">Dashboard</a></li>
                        <li class="breadcrumb-item active" aria-current="page"><%= isStaff ? "Reservations" : "My Bookings" %></li>
                    </ol>
                </nav>
                <h2 class="mb-0"><%= isStaff ? "Guest Bookings & Stays" : "My Reservations & Stays" %></h2>
                <p class="text-muted small mb-0">
                    <%= isStaff ? "Manage all guest reservations, check-ins, check-outs, and invoices." : "View your room reservations, modify upcoming stays, or download tax invoices." %>
                </p>
            </div>
            <div class="mt-2 mt-md-0 d-flex gap-2">
                <a href="${pageContext.request.contextPath}/reservations?action=new" class="btn btn-gold d-flex align-items-center">
                    <i class="bi bi-calendar-plus-fill me-2"></i> <%= isStaff ? "Create New Reservation" : "Book New Room" %>
                </a>
            </div>
        </div>

        <%@ include file="/includes/alerts.jsp" %>

        <!-- Filter Card -->
        <div class="hotel-card mb-4">
            <div class="card-body p-3">
                <form action="${pageContext.request.contextPath}/reservations" method="get" class="row g-2 align-items-center">
                    <input type="hidden" name="action" value="list">
                    <div class="col-md-5">
                        <div class="input-group">
                            <span class="input-group-text bg-light border-end-0"><i class="bi bi-search"></i></span>
                            <input type="text" name="q" class="form-control border-start-0" 
                                   placeholder='<%= isStaff ? "Search reservation ID, guest username, or room #..." : "Search booking ID or room #..." %>' 
                                   value="<%= searchQuery %>">
                        </div>
                    </div>
                    <div class="col-md-4">
                        <select name="status" class="form-select">
                            <option value="ALL" <%= "ALL".equals(selectedStatus) ? "selected" : "" %>>All Reservation Statuses</option>
                            <option value="CONFIRMED" <%= "CONFIRMED".equals(selectedStatus) ? "selected" : "" %>>Confirmed</option>
                            <option value="CHECKED_IN" <%= "CHECKED_IN".equals(selectedStatus) ? "selected" : "" %>>Checked In (In-House)</option>
                            <option value="CHECKED_OUT" <%= "CHECKED_OUT".equals(selectedStatus) ? "selected" : "" %>>Checked Out (Completed)</option>
                            <option value="CANCELLED" <%= "CANCELLED".equals(selectedStatus) ? "selected" : "" %>>Cancelled</option>
                        </select>
                    </div>
                    <div class="col-md-3 d-flex gap-1">
                        <button type="submit" class="btn btn-navy flex-grow-1"><i class="bi bi-funnel-fill me-1"></i> Filter</button>
                        <a href="${pageContext.request.contextPath}/reservations?action=list" class="btn btn-outline-secondary" title="Reset Filters">
                            <i class="bi bi-arrow-counterclockwise"></i>
                        </a>
                    </div>
                </form>
            </div>
        </div>

        <!-- Reservations Table -->
        <div class="hotel-card">
            <div class="hotel-card-header d-flex flex-wrap justify-content-between align-items-center gap-2">
                <span class="text-uppercase small fw-bold tracking-wide">Booking Records (<%= reservations.size() %> Found)</span>
                <span class="badge bg-secondary"><%= isStaff ? "All Guest Stays" : "Personal History" %></span>
            </div>
            <div class="table-responsive">
                <table class="table hotel-table align-middle">
                    <thead>
                        <tr>
                            <th>Booking ID</th>
                            <% if (isStaff) { %><th>Guest User</th><% } %>
                            <th>Room #</th>
                            <th>Check-In &amp; Check-Out</th>
                            <th>Stay &amp; Guests</th>
                            <th>Total Amount</th>
                            <th>Status</th>
                            <th class="text-end">Actions</th>
                        </tr>
                    </thead>
                    <tbody>
                        <% if (reservations.isEmpty()) { %>
                            <tr>
                                <td colspan="<%= isStaff ? 8 : 7 %>" class="text-center py-5 text-muted">
                                    <i class="bi bi-calendar-x fs-1 d-block mb-2 text-secondary opacity-50"></i>
                                    No reservation records found.
                                </td>
                            </tr>
                        <% } else {
                            for (Reservation res : reservations) {
                                int nights = res.calculateNights();
                        %>
                            <tr>
                                <td>
                                    <strong class="text-dark"><%= res.getReservationId() %></strong>
                                    <div class="small text-muted"><%= res.getBookingDate() %></div>
                                </td>
                                <% if (isStaff) { %>
                                    <td>
                                        <a href="${pageContext.request.contextPath}/users?action=view&username=<%= res.getGuestUsername() %>" 
                                           class="text-decoration-none fw-semibold">
                                            <i class="bi bi-person me-1"></i>@<%= res.getGuestUsername() %>
                                        </a>
                                    </td>
                                <% } %>
                                <td>
                                    <a href="${pageContext.request.contextPath}/rooms?action=view&roomNumber=<%= res.getRoomNumber() %>" 
                                       class="badge bg-navy text-white text-decoration-none px-2 py-1">
                                        Room #<%= res.getRoomNumber() %>
                                    </a>
                                </td>
                                <td>
                                    <div class="small">In: <strong><%= res.getCheckInDate() %></strong></div>
                                    <div class="small text-muted">Out: <strong><%= res.getCheckOutDate() %></strong></div>
                                </td>
                                <td>
                                    <div><span class="badge bg-light text-dark border"><%= nights %> Night<%= nights > 1 ? "s" : "" %></span></div>
                                    <div class="small text-muted"><%= res.getNumberOfGuests() %> Guest<%= res.getNumberOfGuests() > 1 ? "s" : "" %></div>
                                </td>
                                <td>
                                    <strong class="text-gold fs-6">Rs. <%= String.format("%,.2f", res.getTotalAmount()) %></strong>
                                </td>
                                <td>
                                    <span class="badge <%= res.getStatus().getBadgeClass() %> badge-status">
                                        <%= res.getStatus().getLabel() %>
                                    </span>
                                </td>
                                <td class="text-end">
                                    <div class="btn-group btn-group-sm">
                                        <a href="${pageContext.request.contextPath}/reservations?action=invoice&id=<%= res.getReservationId() %>" 
                                           class="btn btn-outline-secondary" title="View / Print Invoice">
                                            <i class="bi bi-receipt"></i>
                                        </a>

                                        <% if (isStaff && res.canCheckIn()) { %>
                                            <a href="${pageContext.request.contextPath}/reservations?action=checkin&id=<%= res.getReservationId() %>" 
                                               class="btn btn-outline-success" title="Check-In Guest">
                                                <i class="bi bi-box-arrow-in-right"></i>
                                            </a>
                                        <% } else if (isStaff && res.canCheckOut()) { %>
                                            <a href="${pageContext.request.contextPath}/reservations?action=checkout&id=<%= res.getReservationId() %>" 
                                               class="btn btn-outline-info" title="Check-Out Guest">
                                                <i class="bi bi-box-arrow-right"></i>
                                            </a>
                                        <% } %>

                                        <% if (isStaff || res.canCancel()) { %>
                                            <a href="${pageContext.request.contextPath}/reservations?action=edit&id=<%= res.getReservationId() %>" 
                                               class="btn btn-outline-primary" title="Edit Booking">
                                                <i class="bi bi-pencil-square"></i>
                                            </a>
                                        <% } %>

                                        <% if (res.canCancel()) { %>
                                            <button type="button" class="btn btn-outline-warning text-dark" 
                                                    onclick="confirmAction('Cancel reservation #<%= res.getReservationId() %> and release the room?', '${pageContext.request.contextPath}/reservations?action=cancel&id=<%= res.getReservationId() %>')" 
                                                    title="Cancel Reservation">
                                                <i class="bi bi-x-circle"></i>
                                            </button>
                                        <% } %>

                                        <% if (isStaff) { %>
                                            <button type="button" class="btn btn-outline-danger" 
                                                    onclick="confirmAction('Permanently delete reservation record #<%= res.getReservationId() %>?', '${pageContext.request.contextPath}/reservations?action=delete&id=<%= res.getReservationId() %>')" 
                                                    title="Delete Record">
                                                <i class="bi bi-trash"></i>
                                            </button>
                                        <% } %>
                                    </div>
                                </td>
                            </tr>
                        <%  }
                        } %>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
</main>

<%@ include file="/includes/footer.jsp" %>
