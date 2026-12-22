<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.stream.Collectors" %>
<%@ page import="com.hotel.model.*" %>
<%@ page import="com.hotel.service.RoomService" %>
<%
    User currentUser = (User) session.getAttribute("currentUser");
    boolean isLoggedIn = (currentUser != null);
    boolean isStaff = (isLoggedIn && currentUser.isStaff());
    String roleLabel = !isLoggedIn ? "" : (currentUser.isAdmin() ? "ADMIN" : (currentUser.isStaff() ? "STAFF" : "CLIENT"));

    List<Room> allRooms = RoomService.getInstance().findAll();
    List<Room> availableRooms = RoomService.getInstance().getAvailableRooms();
    List<Room> showcaseRooms = allRooms.stream().limit(6).collect(Collectors.toList());
%>
<jsp:include page="/includes/header.jsp">
    <jsp:param name="title" value="Welcome to Grand Horizon Luxury Resort" />
</jsp:include>
<jsp:include page="/includes/navbar.jsp">
    <jsp:param name="active" value="home" />
</jsp:include>

<!-- Hero Banner (Main Guest Landing Page) -->
<section class="py-5 text-white position-relative overflow-hidden"
         style="background: linear-gradient(135deg, rgba(15, 23, 42, 0.92) 0%, rgba(30, 41, 59, 0.85) 100%), url('https://images.unsplash.com/photo-1566073771259-6a8506099945?auto=format&fit=crop&w=1600&q=80') center/cover no-repeat; border-bottom: 3px solid #c59b27;">
    <div class="container py-4 py-lg-5">
        <div class="row align-items-center g-4">
            <div class="col-lg-8">
                <span class="badge bg-gold text-white px-3 py-2 mb-3 fw-semibold">
                    <i class="bi bi-stars me-1"></i> COLOMBO 03 &bull; OCEANFRONT LUXURY RESORT
                </span>
                <h1 class="display-4 fw-bold text-white mb-3" style="font-family: 'Playfair Display', serif;">
                    Experience Timeless Sri Lankan Coastal Luxury
                </h1>
                <p class="lead text-white-50 mb-4" style="max-width: 650px;">
                    Discover oceanfront suites, tropical garden retreats, and personalized butler service at Grand Horizon Luxury Resort. Instant online reservations with automatic loyalty savings.
                </p>

                <div class="d-flex flex-wrap gap-3">
                    <% if (isLoggedIn) { %>
                        <a href="${pageContext.request.contextPath}/dashboard" class="btn btn-gold btn-lg px-4 fw-semibold">
                            <i class="bi bi-speedometer2 me-2"></i>
                            Go to <%= isStaff ? "Admin Dashboard" : "My Client Dashboard" %>
                            <span class="badge bg-dark text-white ms-2"><%= roleLabel %></span>
                        </a>
                        <a href="${pageContext.request.contextPath}/reservations?action=new" class="btn btn-outline-light btn-lg px-4">
                            <i class="bi bi-calendar-plus me-2"></i> Book a Room
                        </a>
                    <% } else { %>
                        <a href="${pageContext.request.contextPath}/rooms?action=list" class="btn btn-gold btn-lg px-4 fw-semibold">
                            <i class="bi bi-door-open-fill me-2"></i> Explore Rooms &amp; Suites
                        </a>
                        <a href="${pageContext.request.contextPath}/auth?action=login" class="btn btn-outline-light btn-lg px-4">
                            <i class="bi bi-box-arrow-in-right me-2"></i> Sign In
                        </a>
                        <a href="${pageContext.request.contextPath}/auth?action=register" class="btn btn-light btn-lg px-4 text-dark fw-semibold">
                            <i class="bi bi-person-plus-fill me-2"></i> Register Free
                        </a>
                    <% } %>
                </div>
            </div>

            <div class="col-lg-4">
                <div class="p-4 rounded-4 shadow-lg" style="background: rgba(255, 255, 255, 0.96); color: #0f172a;">
                    <% if (isLoggedIn) { %>
                        <div class="d-flex align-items-center justify-content-between mb-3 pb-2 border-bottom">
                            <span class="fw-bold text-uppercase small text-muted">Active Session</span>
                            <span class="badge <%= isStaff ? "bg-danger" : "bg-success" %> px-2 py-1">
                                <%= roleLabel %> USER
                            </span>
                        </div>
                        <h5 class="fw-bold mb-1"><%= currentUser.getFullName() %></h5>
                        <p class="small text-muted mb-3">@<%= currentUser.getUsername() %> &bull; <%= currentUser.getEmail() %></p>
                        <div class="d-grid gap-2">
                            <a href="${pageContext.request.contextPath}/dashboard" class="btn btn-navy btn-sm">
                                <i class="bi bi-layout-text-window-reverse me-1"></i> Open <%= isStaff ? "Admin" : "Client" %> Dashboard
                            </a>
                            <a href="${pageContext.request.contextPath}/users?action=view&username=<%= currentUser.getUsername() %>" class="btn btn-outline-primary btn-sm">
                                <i class="bi bi-person-circle me-1"></i> My Profile Settings
                            </a>
                            <a href="${pageContext.request.contextPath}/auth?action=logout" class="btn btn-outline-danger btn-sm">
                                <i class="bi bi-box-arrow-right me-1"></i> Sign Out
                            </a>
                        </div>
                    <% } else { %>
                        <h5 class="fw-bold mb-2"><i class="bi bi-calendar-check text-gold me-2"></i>Resort Availability</h5>
                        <p class="small text-muted mb-3">Real-time room inventory ready for immediate booking.</p>
                        <div class="d-flex justify-content-between py-2 border-bottom">
                            <span class="text-muted">Available Now</span>
                            <strong class="text-success fs-5"><%= availableRooms.size() %> Rooms</strong>
                        </div>
                        <div class="d-flex justify-content-between py-2 border-bottom mb-3">
                            <span class="text-muted">Rates Starting From</span>
                            <strong class="text-gold fs-5">Rs. 18,500</strong>
                        </div>
                        <div class="d-grid gap-2">
                            <a href="${pageContext.request.contextPath}/auth?action=login" class="btn btn-gold fw-semibold">
                                <i class="bi bi-box-arrow-in-right me-1"></i> Client / Admin Login
                            </a>
                            <a href="${pageContext.request.contextPath}/auth?action=register" class="btn btn-outline-dark btn-sm">
                                Create New Guest Account
                            </a>
                        </div>
                    <% } %>
                </div>
            </div>
        </div>
    </div>
</section>

<!-- Main Guest Page Content -->
<main class="py-5">
    <div class="container">
        <%@ include file="/includes/alerts.jsp" %>

        <!-- Rooms & Suites Showcase -->
        <div class="d-flex flex-wrap justify-content-between align-items-end mb-4 gap-2">
            <div>
                <span class="text-gold fw-bold small text-uppercase">Accommodations</span>
                <h2 class="mb-0">Our Luxury Rooms &amp; Suites</h2>
            </div>
            <a href="${pageContext.request.contextPath}/rooms?action=list" class="btn btn-outline-dark btn-sm">
                View All <%= allRooms.size() %> Rooms <i class="bi bi-arrow-right ms-1"></i>
            </a>
        </div>

        <div class="row g-4 mb-5">
            <% for (Room r : showcaseRooms) {
                String imgUrl = "https://images.unsplash.com/photo-1590490360182-c33d57733427?auto=format&fit=crop&w=700&q=80";
                if (r instanceof DeluxeRoom) {
                    imgUrl = "https://images.unsplash.com/photo-1582719478250-c89cae4dc85b?auto=format&fit=crop&w=700&q=80";
                } else if (r instanceof SuiteRoom) {
                    imgUrl = "https://images.unsplash.com/photo-1631049307264-da0ec9d70304?auto=format&fit=crop&w=700&q=80";
                }
            %>
                <div class="col-md-6 col-lg-4">
                    <div class="hotel-card h-100 d-flex flex-column">
                        <div class="room-card-image" style="background-image: url('<%= imgUrl %>');">
                            <span class="badge <%= r.getCategoryBadgeColor() %> position-absolute top-0 start-0 m-3 shadow-sm">
                                <%= r.getRoomType().getDisplayName() %>
                            </span>
                            <div class="room-price-tag">
                                Rs. <%= String.format("%,.2f", r.getBasePricePerNight()) %> <span class="small fw-normal">/ night</span>
                            </div>
                        </div>
                        <div class="card-body p-3 d-flex flex-column flex-grow-1">
                            <div class="d-flex justify-content-between align-items-center mb-2">
                                <h5 class="mb-0 fw-bold">Room #<%= r.getRoomNumber() %></h5>
                                <% if (r.isAvailable()) { %>
                                    <span class="badge bg-success-subtle text-success border border-success-subtle">Available</span>
                                <% } else { %>
                                    <span class="badge bg-danger-subtle text-danger border border-danger-subtle">Booked</span>
                                <% } %>
                            </div>
                            <p class="small text-muted mb-3 flex-grow-1"><%= r.getDescription() %></p>
                            <div class="d-flex flex-wrap gap-2 text-secondary small mb-3">
                                <span><i class="bi bi-people me-1"></i>Up to <%= r.getMaxOccupancy() %> Guests</span>
                                <span>&bull;</span>
                                <span><i class="bi bi-layout-text-sidebar me-1"></i><%= r.getBedType() %></span>
                            </div>
                            <div class="d-flex gap-2 pt-2 border-top">
                                <a href="${pageContext.request.contextPath}/rooms?action=view&roomNumber=<%= r.getRoomNumber() %>"
                                   class="btn btn-outline-secondary btn-sm flex-grow-1">
                                    <i class="bi bi-eye me-1"></i> Details
                                </a>
                                <% if (r.isAvailable()) { %>
                                    <a href="${pageContext.request.contextPath}/<%= isLoggedIn ? "reservations?action=new&roomNumber=" + r.getRoomNumber() : "auth?action=login" %>"
                                       class="btn btn-gold btn-sm flex-grow-1">
                                        <i class="bi bi-calendar-check me-1"></i> Book Now
                                    </a>
                                <% } else { %>
                                    <button class="btn btn-secondary btn-sm flex-grow-1" disabled>Occupied</button>
                                <% } %>
                            </div>
                        </div>
                    </div>
                </div>
            <% } %>
        </div>

        <!-- Loyalty & Guest Benefits Banner -->
        <div class="hotel-card p-4 p-md-5 bg-light border-0">
            <div class="row align-items-center g-4">
                <div class="col-lg-7">
                    <span class="badge bg-gold-light text-dark fw-bold mb-2">Guest Membership Rewards</span>
                    <h3 class="mb-2">Join Grand Horizon Loyalty Club</h3>
                    <p class="text-muted mb-3">
                        Register a free guest account to unlock instant booking management, downloadable tax invoices, and automatic tier discounts up to 15% on every stay.
                    </p>
                    <div class="d-flex flex-wrap gap-2">
                        <span class="badge bg-secondary px-3 py-2">Silver Tier: 5% Off</span>
                        <span class="badge bg-warning text-dark px-3 py-2">Gold Tier: 10% Off</span>
                        <span class="badge bg-navy text-white px-3 py-2">Platinum Tier: 15% Off</span>
                    </div>
                </div>
                <div class="col-lg-5 text-lg-end">
                    <% if (!isLoggedIn) { %>
                        <a href="${pageContext.request.contextPath}/auth?action=register" class="btn btn-gold btn-lg px-4">
                            <i class="bi bi-person-plus-fill me-2"></i> Register as Guest
                        </a>
                    <% } else { %>
                        <a href="${pageContext.request.contextPath}/reservations?action=new" class="btn btn-gold btn-lg px-4">
                            <i class="bi bi-calendar-plus me-2"></i> Reserve With Member Discount
                        </a>
                    <% } %>
                </div>
            </div>
        </div>
    </div>
</main>

<%@ include file="/includes/footer.jsp" %>
