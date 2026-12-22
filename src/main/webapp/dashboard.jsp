<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.Collections" %>
<%@ page import="java.util.Map" %>
<%@ page import="java.util.List" %>
<%@ page import="com.hotel.model.*" %>
<%@ page import="com.hotel.service.*" %>
<%@ page import="java.util.stream.Collectors" %>
<%
    User currentUser = (User) session.getAttribute("currentUser");
    if (currentUser == null) {
        response.sendRedirect(request.getContextPath() + "/auth?action=login");
        return;
    }

    boolean isStaff = currentUser.isStaff();

    Map<String, Object> metrics = (Map<String, Object>) request.getAttribute("metrics");
    Map<String, Object> guestMetrics = (Map<String, Object>) request.getAttribute("guestMetrics");
    List<Reservation> recentReservations = (List<Reservation>) request.getAttribute("recentReservations");
    List<Room> featuredRooms = (List<Room>) request.getAttribute("featuredRooms");

    DashboardStatsService statsFallback = new DashboardStatsService();
    if (isStaff && metrics == null) {
        metrics = statsFallback.getSystemMetrics();
    }
    if (!isStaff && guestMetrics == null) {
        guestMetrics = statsFallback.getGuestMetrics(currentUser);
    }
    if (recentReservations == null) {
        List<Reservation> all = isStaff
                ? ReservationService.getInstance().findAll()
                : ReservationService.getInstance().getReservationsByGuest(currentUser.getUsername());
        Collections.reverse(all);
        recentReservations = all.stream().limit(5).collect(Collectors.toList());
    }
    if (featuredRooms == null) {
        featuredRooms = RoomService.getInstance().getAvailableRooms().stream().limit(4).collect(Collectors.toList());
    }
    String dashTitle = isStaff ? "Admin Operations Dashboard" : "My Guest Portal";
%>

<jsp:include page="/includes/header.jsp">
    <jsp:param name="title" value="<%= dashTitle %>" />
</jsp:include>
<jsp:include page="/includes/navbar.jsp">
    <jsp:param name="active" value="dashboard" />
</jsp:include>

<main class="py-4">
    <div class="container-fluid px-lg-5">

        <% if (isStaff) { %>
            <!-- =========================================================
                 ADMIN / STAFF VIEW
                 ========================================================= -->
            <div class="d-flex flex-wrap justify-content-between align-items-center mb-4 pb-3 border-bottom gap-3">
                <div>
                    <span class="badge <%= currentUser.isAdmin() ? "bg-danger" : "bg-primary" %> text-white mb-2 px-3 py-1">
                        <i class="bi bi-shield-lock-fill me-1"></i> <%= currentUser.isAdmin() ? "ADMIN USER" : "STAFF USER" %> &bull; Management Portal
                    </span>
                    <h1 class="mb-1">Resort Operations Dashboard</h1>
                    <p class="text-muted small mb-0">
                        Signed in as <strong><%= currentUser.getFullName() %></strong> (<span class="fw-semibold text-dark"><%= currentUser.getRole() %></span>) &bull; Live hotel occupancy, guest accounts, and reservations overview.
                    </p>
                </div>
                <div class="d-flex flex-wrap gap-2">
                    <a href="${pageContext.request.contextPath}/reservations?action=new" class="btn btn-gold">
                        <i class="bi bi-calendar-plus me-1"></i> New Booking
                    </a>
                    <a href="${pageContext.request.contextPath}/rooms?action=add" class="btn btn-navy">
                        <i class="bi bi-plus-lg me-1"></i> Add Room
                    </a>
                    <a href="${pageContext.request.contextPath}/users?action=register" class="btn btn-outline-primary">
                        <i class="bi bi-person-plus-fill me-1"></i> Add User
                    </a>
                </div>
            </div>

            <%@ include file="/includes/alerts.jsp" %>

            <!-- Admin KPI Metrics Grid -->
            <div class="row g-3 mb-4">
                <div class="col-sm-6 col-xl-3">
                    <div class="metric-card">
                        <div class="metric-icon"><i class="bi bi-people-fill"></i></div>
                        <div>
                            <div class="metric-value"><%= (metrics != null && metrics.get("totalUsers") != null) ? metrics.get("totalUsers") : "0" %></div>
                            <div class="metric-label">Registered Accounts</div>
                            <div class="small text-muted mt-1">
                                <span class="text-success fw-bold"><%= (metrics != null && metrics.get("activeUsers") != null) ? metrics.get("activeUsers") : "0" %></span> Active Users
                            </div>
                        </div>
                    </div>
                </div>

                <div class="col-sm-6 col-xl-3">
                    <div class="metric-card">
                        <div class="metric-icon"><i class="bi bi-door-open-fill"></i></div>
                        <div>
                            <div class="metric-value"><%= (metrics != null && metrics.get("totalRooms") != null) ? metrics.get("totalRooms") : "0" %></div>
                            <div class="metric-label">Hotel Rooms</div>
                            <div class="small text-muted mt-1">
                                <span class="text-success fw-bold"><%= (metrics != null && metrics.get("availableRooms") != null) ? metrics.get("availableRooms") : "0" %></span> Available Now
                            </div>
                        </div>
                    </div>
                </div>

                <div class="col-sm-6 col-xl-3">
                    <div class="metric-card">
                        <div class="metric-icon"><i class="bi bi-calendar-check-fill"></i></div>
                        <div>
                            <div class="metric-value"><%= (metrics != null && metrics.get("totalReservations") != null) ? metrics.get("totalReservations") : "0" %></div>
                            <div class="metric-label">Total Bookings</div>
                            <div class="small text-muted mt-1">
                                <span class="text-primary fw-bold"><%= (metrics != null && metrics.get("confirmedReservations") != null) ? metrics.get("confirmedReservations") : "0" %></span> Confirmed &bull;
                                <span class="text-info fw-bold"><%= (metrics != null && metrics.get("activeCheckedIn") != null) ? metrics.get("activeCheckedIn") : "0" %></span> In-House
                            </div>
                        </div>
                    </div>
                </div>

                <div class="col-sm-6 col-xl-3">
                    <div class="metric-card">
                        <div class="metric-icon"><i class="bi bi-cash-stack"></i></div>
                        <div>
                            <div class="metric-value text-gold">
                                Rs. <%= (metrics != null && metrics.get("totalRevenue") != null) ? String.format("%,.2f", ((Number) metrics.get("totalRevenue")).doubleValue()) : "0.00" %>
                            </div>
                            <div class="metric-label">Projected Revenue</div>
                            <div class="small text-muted mt-1">
                                Occupancy: <strong class="text-dark"><%= (metrics != null && metrics.get("occupancyRate") != null) ? metrics.get("occupancyRate") : "0.0" %>%</strong>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Admin Main Grid -->
            <div class="row g-4 mb-4">
                <div class="col-lg-8">
                    <div class="hotel-card h-100">
                        <div class="hotel-card-header d-flex justify-content-between align-items-center">
                            <h5 class="mb-0 fw-bold">Recent Guest Reservations</h5>
                            <a href="${pageContext.request.contextPath}/reservations?action=list" class="btn btn-outline-secondary btn-sm">
                                Manage All <i class="bi bi-arrow-right"></i>
                            </a>
                        </div>
                        <div class="table-responsive">
                            <table class="table hotel-table align-middle">
                                <thead>
                                    <tr>
                                        <th>ID</th>
                                        <th>Guest</th>
                                        <th>Room</th>
                                        <th>Dates</th>
                                        <th>Total</th>
                                        <th>Status</th>
                                        <th class="text-end">Actions</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <% if (recentReservations == null || recentReservations.isEmpty()) { %>
                                        <tr><td colspan="7" class="text-center py-4 text-muted">No reservations on file.</td></tr>
                                    <% } else {
                                        for (Reservation r : recentReservations) { %>
                                        <tr>
                                            <td><strong><%= r.getReservationId() %></strong></td>
                                            <td>
                                                <a href="${pageContext.request.contextPath}/users?action=view&username=<%= r.getGuestUsername() %>" class="text-decoration-none fw-semibold">
                                                    @<%= r.getGuestUsername() %>
                                                </a>
                                            </td>
                                            <td><span class="badge bg-light text-dark border">#<%= r.getRoomNumber() %></span></td>
                                            <td><small><%= r.getCheckInDate() %> &rarr; <%= r.getCheckOutDate() %></small></td>
                                            <td><strong class="text-gold">Rs. <%= String.format("%,.2f", r.getTotalAmount()) %></strong></td>
                                            <td><span class="badge <%= r.getStatus().getBadgeClass() %> badge-status"><%= r.getStatus().getLabel() %></span></td>
                                            <td class="text-end">
                                                <div class="btn-group btn-group-sm">
                                                    <a href="${pageContext.request.contextPath}/reservations?action=invoice&id=<%= r.getReservationId() %>" class="btn btn-outline-secondary" title="Invoice">
                                                        <i class="bi bi-receipt"></i>
                                                    </a>
                                                    <a href="${pageContext.request.contextPath}/reservations?action=edit&id=<%= r.getReservationId() %>" class="btn btn-outline-primary" title="Edit">
                                                        <i class="bi bi-pencil-square"></i>
                                                    </a>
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

                <!-- Right: Inventory & Quick Management Shortcuts -->
                <div class="col-lg-4">
                    <div class="hotel-card h-100">
                        <div class="hotel-card-header bg-light">
                            <h5 class="mb-0 fw-bold text-dark">Management Hub</h5>
                        </div>
                        <div class="card-body p-3">
                            <div class="mb-3 p-3 bg-light rounded-3 border">
                                <div class="d-flex justify-content-between align-items-center mb-1">
                                    <span class="fw-bold text-dark"><i class="bi bi-people-fill text-primary me-1"></i> Guest &amp; Staff Accounts</span>
                                    <span class="badge bg-primary"><%= (metrics != null && metrics.get("guestCount") != null) ? metrics.get("guestCount") : "0" %> Guests</span>
                                </div>
                                <p class="small text-secondary mb-2">Register new accounts, search profiles, or update access roles.</p>
                                <a href="${pageContext.request.contextPath}/users?action=list" class="btn btn-sm btn-outline-primary w-100">Open User Directory</a>
                            </div>

                            <div class="mb-3 p-3 bg-light rounded-3 border">
                                <div class="d-flex justify-content-between align-items-center mb-1">
                                    <span class="fw-bold text-dark"><i class="bi bi-door-open-fill text-success me-1"></i> Room Inventory</span>
                                    <span class="badge bg-success"><%= (metrics != null && metrics.get("availableRooms") != null) ? metrics.get("availableRooms") : "0" %> Ready</span>
                                </div>
                                <div class="small text-secondary mb-2">
                                    Standard: <strong><%= metrics.get("standardRooms") %></strong> &bull;
                                    Deluxe: <strong><%= metrics.get("deluxeRooms") %></strong> &bull;
                                    Suites: <strong><%= metrics.get("suiteRooms") %></strong>
                                </div>
                                <a href="${pageContext.request.contextPath}/rooms?action=list" class="btn btn-sm btn-outline-success w-100">Manage Room Catalog</a>
                            </div>

                            <div class="p-3 bg-light rounded-3 border">
                                <div class="d-flex justify-content-between align-items-center mb-1">
                                    <span class="fw-bold text-dark"><i class="bi bi-calendar-check-fill text-gold me-1"></i> Front Desk Check-In / Out</span>
                                    <span class="badge bg-warning text-dark"><%= (metrics != null && metrics.get("completedReservations") != null) ? metrics.get("completedReservations") : "0" %> Done</span>
                                </div>
                                <p class="small text-secondary mb-2">Process arrivals, departures, cancellations, and tax invoices.</p>
                                <a href="${pageContext.request.contextPath}/reservations?action=list" class="btn btn-sm btn-outline-dark w-100">Open Bookings Console</a>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

        <% } else { %>
            <!-- =========================================================
                 CLIENT / GUEST USER-SPECIFIC PORTAL VIEW
                 ========================================================= -->
            <div class="d-flex flex-wrap justify-content-between align-items-center mb-4 pb-3 border-bottom gap-3">
                <div>
                    <span class="badge bg-success text-white me-1 mb-2 px-3 py-1">
                        <i class="bi bi-person-check-fill me-1"></i> CLIENT USER
                    </span>
                    <span class="badge bg-gold-light text-dark fw-bold mb-2 px-3 py-1">
                        <i class="bi bi-award-fill me-1"></i> <%= guestMetrics.get("loyaltyTier") %> Tier
                    </span>
                    <h1 class="mb-1">Welcome back, <%= currentUser.getFullName() %>!</h1>
                    <p class="text-muted small mb-0">
                        Signed in as <strong>Client (@<%= currentUser.getUsername() %>)</strong> &bull; Track your stays, manage your profile, and reserve rooms.
                    </p>
                </div>
                <div class="d-flex flex-wrap gap-2">
                    <a href="${pageContext.request.contextPath}/reservations?action=new" class="btn btn-gold">
                        <i class="bi bi-calendar-plus me-1"></i> Book a Room
                    </a>
                    <a href="${pageContext.request.contextPath}/users?action=view&username=<%= currentUser.getUsername() %>" class="btn btn-outline-secondary">
                        <i class="bi bi-person-circle me-1"></i> My Profile
                    </a>
                </div>
            </div>

            <%@ include file="/includes/alerts.jsp" %>

            <!-- Guest Personal KPI Cards -->
            <div class="row g-3 mb-4">
                <div class="col-sm-6 col-xl-3">
                    <div class="metric-card">
                        <div class="metric-icon"><i class="bi bi-calendar2-check-fill"></i></div>
                        <div>
                            <div class="metric-value"><%= guestMetrics.get("myTotalBookings") %></div>
                            <div class="metric-label">My Total Bookings</div>
                            <div class="small text-muted mt-1">
                                <span class="text-success fw-bold"><%= guestMetrics.get("myCompletedStays") %></span> Completed Stays
                            </div>
                        </div>
                    </div>
                </div>

                <div class="col-sm-6 col-xl-3">
                    <div class="metric-card">
                        <div class="metric-icon"><i class="bi bi-key-fill"></i></div>
                        <div>
                            <div class="metric-value"><%= guestMetrics.get("myActiveStays") %></div>
                            <div class="metric-label">Active &amp; Upcoming</div>
                            <div class="small text-muted mt-1">Confirmed or Checked-In</div>
                        </div>
                    </div>
                </div>

                <div class="col-sm-6 col-xl-3">
                    <div class="metric-card">
                        <div class="metric-icon"><i class="bi bi-stars"></i></div>
                        <div>
                            <div class="metric-value"><%= guestMetrics.get("loyaltyPoints") %> <span class="fs-6 fw-normal text-muted">pts</span></div>
                            <div class="metric-label"><%= guestMetrics.get("loyaltyTier") %> Tier</div>
                            <div class="small text-success fw-semibold mt-1">
                                <%= guestMetrics.get("discountPercent") %>% Automatic Member Discount
                            </div>
                        </div>
                    </div>
                </div>

                <div class="col-sm-6 col-xl-3">
                    <div class="metric-card">
                        <div class="metric-icon"><i class="bi bi-wallet2"></i></div>
                        <div>
                            <div class="metric-value text-gold">
                                Rs. <%= String.format("%,.2f", ((Number) guestMetrics.get("myTotalSpent")).doubleValue()) %>
                            </div>
                            <div class="metric-label">My Total Booking Value</div>
                            <div class="small text-muted mt-1">
                                <span class="text-success fw-bold"><%= guestMetrics.get("availableRooms") %></span> Rooms Ready to Book
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Guest Bookings + Profile Summary Card -->
            <div class="row g-4 mb-4">
                <div class="col-lg-8">
                    <div class="hotel-card h-100">
                        <div class="hotel-card-header d-flex justify-content-between align-items-center">
                            <h5 class="mb-0 fw-bold">My Recent Bookings</h5>
                            <a href="${pageContext.request.contextPath}/reservations?action=list" class="btn btn-outline-secondary btn-sm">
                                View All My Bookings <i class="bi bi-arrow-right"></i>
                            </a>
                        </div>
                        <div class="table-responsive">
                            <table class="table hotel-table align-middle">
                                <thead>
                                    <tr>
                                        <th>Booking ID</th>
                                        <th>Room</th>
                                        <th>Check-In &rarr; Check-Out</th>
                                        <th>Total</th>
                                        <th>Status</th>
                                        <th class="text-end">Actions</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <% if (recentReservations == null || recentReservations.isEmpty()) { %>
                                        <tr>
                                            <td colspan="6" class="text-center py-5 text-muted">
                                                <i class="bi bi-calendar-plus fs-2 d-block mb-2 text-gold"></i>
                                                You haven't made any reservations yet.
                                                <div class="mt-2">
                                                    <a href="${pageContext.request.contextPath}/reservations?action=new" class="btn btn-gold btn-sm">Book Your First Stay</a>
                                                </div>
                                            </td>
                                        </tr>
                                    <% } else {
                                        for (Reservation r : recentReservations) { %>
                                        <tr>
                                            <td><strong><%= r.getReservationId() %></strong></td>
                                            <td>
                                                <a href="${pageContext.request.contextPath}/rooms?action=view&roomNumber=<%= r.getRoomNumber() %>" class="badge bg-navy text-white text-decoration-none">
                                                    Room #<%= r.getRoomNumber() %>
                                                </a>
                                            </td>
                                            <td><small><%= r.getCheckInDate() %> &rarr; <%= r.getCheckOutDate() %></small></td>
                                            <td><strong class="text-gold">Rs. <%= String.format("%,.2f", r.getTotalAmount()) %></strong></td>
                                            <td><span class="badge <%= r.getStatus().getBadgeClass() %> badge-status"><%= r.getStatus().getLabel() %></span></td>
                                            <td class="text-end">
                                                <div class="btn-group btn-group-sm">
                                                    <a href="${pageContext.request.contextPath}/reservations?action=invoice&id=<%= r.getReservationId() %>" class="btn btn-outline-secondary" title="View Invoice">
                                                        <i class="bi bi-receipt"></i>
                                                    </a>
                                                    <% if (r.canCancel()) { %>
                                                        <a href="${pageContext.request.contextPath}/reservations?action=edit&id=<%= r.getReservationId() %>" class="btn btn-outline-primary" title="Modify Booking">
                                                            <i class="bi bi-pencil-square"></i>
                                                        </a>
                                                        <button type="button" class="btn btn-outline-danger"
                                                                onclick="confirmAction('Cancel booking #<%= r.getReservationId() %>?', '${pageContext.request.contextPath}/reservations?action=cancel&id=<%= r.getReservationId() %>')"
                                                                title="Cancel Booking">
                                                            <i class="bi bi-x-circle"></i>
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

                <!-- Right: Guest Membership Card & Quick Actions -->
                <div class="col-lg-4">
                    <div class="hotel-card h-100">
                        <div class="hotel-card-header bg-light">
                            <h5 class="mb-0 fw-bold text-dark">My Account &amp; Loyalty</h5>
                        </div>
                        <div class="card-body p-3">
                            <div class="p-3 rounded-3 mb-3 text-white" style="background: linear-gradient(135deg, #0f172a 0%, #1e293b 100%); border-bottom: 3px solid #c59b27;">
                                <div class="d-flex justify-content-between align-items-center mb-2">
                                    <span class="badge bg-gold text-white"><%= guestMetrics.get("loyaltyTier") %> MEMBER</span>
                                    <small class="text-white-50">@<%= currentUser.getUsername() %></small>
                                </div>
                                <h5 class="text-white mb-1"><%= currentUser.getFullName() %></h5>
                                <div class="small text-white-50 mb-2"><i class="bi bi-envelope me-1"></i> <%= currentUser.getEmail() %></div>
                                <div class="small text-white-50"><i class="bi bi-telephone me-1"></i> <%= currentUser.getPhoneNumber() %></div>
                            </div>

                            <div class="d-grid gap-2">
                                <a href="${pageContext.request.contextPath}/reservations?action=new" class="btn btn-gold">
                                    <i class="bi bi-calendar-plus me-1"></i> Reserve a Luxury Room
                                </a>
                                <a href="${pageContext.request.contextPath}/rooms?action=list&availableOnly=true" class="btn btn-outline-success">
                                    <i class="bi bi-door-open me-1"></i> Browse Available Rooms (<%= guestMetrics.get("availableRooms") %>)
                                </a>
                                <a href="${pageContext.request.contextPath}/users?action=edit&username=<%= currentUser.getUsername() %>" class="btn btn-outline-primary">
                                    <i class="bi bi-pencil-square me-1"></i> Edit My Profile Details
                                </a>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        <% } %>

        <!-- Section: Featured Available Rooms (Shared for Both Admin and Client) -->
        <div class="mb-4">
            <div class="d-flex flex-wrap justify-content-between align-items-center mb-3 gap-2">
                <h4 class="mb-0 fw-bold"><%= isStaff ? "Featured Available Rooms" : "Available Rooms for Your Stay" %></h4>
                <a href="${pageContext.request.contextPath}/rooms?action=list&availableOnly=true" class="btn btn-outline-secondary btn-sm">
                    Browse All Available Rooms <i class="bi bi-arrow-right"></i>
                </a>
            </div>
            <div class="row g-3">
                <% if (featuredRooms != null && !featuredRooms.isEmpty()) {
                    for (Room rm : featuredRooms) { %>
                    <div class="col-md-6 col-lg-3">
                        <div class="hotel-card p-3 h-100 d-flex flex-column">
                            <div class="d-flex justify-content-between align-items-center mb-2">
                                <span class="badge <%= rm.getCategoryBadgeColor() %>"><%= rm.getRoomType().getDisplayName() %></span>
                                <strong class="text-gold">Rs. <%= String.format("%,.2f", rm.getBasePricePerNight()) %>/night</strong>
                            </div>
                            <h6 class="fw-bold mb-1">Room #<%= rm.getRoomNumber() %></h6>
                            <p class="small text-muted flex-grow-1 text-truncate mb-3"><%= rm.getDescription() %></p>
                            <div class="d-flex gap-2 mt-auto">
                                <a href="${pageContext.request.contextPath}/rooms?action=view&roomNumber=<%= rm.getRoomNumber() %>" 
                                   class="btn btn-outline-secondary btn-sm flex-grow-1">Details</a>
                                <a href="${pageContext.request.contextPath}/reservations?action=new&roomNumber=<%= rm.getRoomNumber() %>" 
                                   class="btn btn-gold btn-sm flex-grow-1">Book Now</a>
                            </div>
                        </div>
                    </div>
                <%  }
                } else { %>
                    <div class="col-12">
                        <div class="hotel-card p-4 text-center text-muted">
                            All rooms are currently reserved. Please check the Room Catalog for upcoming availability.
                        </div>
                    </div>
                <% } %>
            </div>
        </div>
    </div>
</main>

<%@ include file="/includes/footer.jsp" %>
