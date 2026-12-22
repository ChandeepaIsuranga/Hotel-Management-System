<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.List" %>
<%@ page import="com.hotel.model.*" %>
<%@ page import="com.hotel.service.RoomService" %>
<%
    User currentUser = (User) session.getAttribute("currentUser");
    boolean isStaff = (currentUser != null && currentUser.isStaff());

    List<Room> rooms = (List<Room>) request.getAttribute("roomList");
    if (rooms == null) {
        rooms = RoomService.getInstance().findAll();
    }
    String searchQuery = (String) request.getAttribute("searchQuery");
    if (searchQuery == null) searchQuery = "";
    String selectedType = (String) request.getAttribute("selectedType");
    if (selectedType == null) selectedType = "ALL";
    Boolean availableOnly = (Boolean) request.getAttribute("availableOnly");
    Double maxPrice = (Double) request.getAttribute("maxPrice");
%>

<jsp:include page="/includes/header.jsp">
    <jsp:param name="title" value="Rooms & Suites Catalog" />
</jsp:include>
<jsp:include page="/includes/navbar.jsp">
    <jsp:param name="active" value="rooms" />
</jsp:include>

<main class="py-4">
    <div class="container-fluid px-lg-5">
        <!-- Breadcrumb & Header -->
        <div class="d-flex flex-wrap justify-content-between align-items-center mb-4 gap-2">
            <div>
                <nav aria-label="breadcrumb">
                    <ol class="breadcrumb mb-1">
                        <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/<%= (currentUser != null) ? "dashboard" : "" %>" class="text-decoration-none"><%= (currentUser != null) ? "Dashboard" : "Home" %></a></li>
                        <li class="breadcrumb-item active" aria-current="page">Room Catalog</li>
                    </ol>
                </nav>
                <h2 class="mb-0">Hotel Rooms &amp; Suites Catalog</h2>
                <p class="text-muted small mb-0">
                    <%= isStaff ? "Manage luxury room inventory, rates, amenities, and real-time availability." : "Explore our luxury accommodations and book your perfect stay." %>
                </p>
            </div>
            <% if (isStaff) { %>
                <div class="mt-2 mt-md-0 d-flex gap-2">
                    <a href="${pageContext.request.contextPath}/rooms?action=add" class="btn btn-gold d-flex align-items-center">
                        <i class="bi bi-plus-lg me-1"></i> Add New Room
                    </a>
                </div>
            <% } %>
        </div>

        <%@ include file="/includes/alerts.jsp" %>

        <!-- Search & Filter Card -->
        <div class="hotel-card mb-4">
            <div class="card-body p-3">
                <form action="${pageContext.request.contextPath}/rooms" method="get" class="row g-2 align-items-center">
                    <input type="hidden" name="action" value="list">
                    <div class="col-md-3">
                        <div class="input-group">
                            <span class="input-group-text bg-light border-end-0"><i class="bi bi-search"></i></span>
                            <input type="text" name="q" class="form-control border-start-0" 
                                   placeholder="Search room # or keyword..." 
                                   value="<%= searchQuery %>">
                        </div>
                    </div>
                    <div class="col-md-3">
                        <select name="type" class="form-select">
                            <option value="ALL" <%= "ALL".equals(selectedType) ? "selected" : "" %>>All Room Types</option>
                            <option value="STANDARD" <%= "STANDARD".equals(selectedType) ? "selected" : "" %>>Standard Rooms</option>
                            <option value="DELUXE" <%= "DELUXE".equals(selectedType) ? "selected" : "" %>>Deluxe Rooms</option>
                            <option value="SUITE" <%= "SUITE".equals(selectedType) ? "selected" : "" %>>Executive Suites</option>
                        </select>
                    </div>
                    <div class="col-md-2">
                        <input type="number" name="maxPrice" class="form-control" placeholder="Max Price (Rs.)" 
                               value="<%= (maxPrice != null) ? maxPrice : "" %>" min="1000" step="1000">
                    </div>
                    <div class="col-md-2">
                        <div class="form-check form-switch pt-2">
                            <input class="form-check-input" type="checkbox" name="availableOnly" value="true" id="availSwitch" 
                                   <%= (availableOnly != null && availableOnly) ? "checked" : "" %>>
                            <label class="form-check-label small fw-semibold" for="availSwitch">Available Only</label>
                        </div>
                    </div>
                    <div class="col-md-2 d-flex gap-1">
                        <button type="submit" class="btn btn-navy flex-grow-1"><i class="bi bi-funnel-fill me-1"></i> Filter</button>
                        <a href="${pageContext.request.contextPath}/rooms?action=list" class="btn btn-outline-secondary" title="Reset Filters">
                            <i class="bi bi-arrow-counterclockwise"></i>
                        </a>
                    </div>
                </form>
            </div>
        </div>

        <!-- Rooms Grid -->
        <div class="row g-4 mb-4">
            <% if (rooms.isEmpty()) { %>
                <div class="col-12 text-center py-5">
                    <div class="hotel-card p-5">
                        <i class="bi bi-door-closed fs-1 text-secondary opacity-50 mb-3 d-block"></i>
                        <h5>No rooms matched your criteria</h5>
                        <p class="text-muted">Try clearing the search query or adjusting your filters.</p>
                        <a href="${pageContext.request.contextPath}/rooms?action=list" class="btn btn-outline-secondary btn-sm">Clear All Filters</a>
                    </div>
                </div>
            <% } else {
                for (Room r : rooms) {
                    String imgUrl = "https://images.unsplash.com/photo-1590490360182-c33d57733427?auto=format&fit=crop&w=700&q=80";
                    if (r instanceof DeluxeRoom) {
                        imgUrl = "https://images.unsplash.com/photo-1582719478250-c89cae4dc85b?auto=format&fit=crop&w=700&q=80";
                    } else if (r instanceof SuiteRoom) {
                        imgUrl = "https://images.unsplash.com/photo-1631049307264-da0ec9d70304?auto=format&fit=crop&w=700&q=80";
                    }
            %>
                <div class="col-md-6 col-lg-4 col-xl-3">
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
                                    <span class="badge bg-danger-subtle text-danger border border-danger-subtle">Occupied</span>
                                <% } %>
                            </div>

                            <p class="small text-muted mb-2 text-truncate" title="<%= r.getDescription() %>">
                                <%= r.getDescription() %>
                            </p>

                            <div class="d-flex flex-wrap gap-2 text-secondary small mb-3">
                                <span><i class="bi bi-people me-1"></i>Up to <%= r.getMaxOccupancy() %> Guests</span>
                                <span>&bull;</span>
                                <span><i class="bi bi-layout-text-sidebar me-1"></i><%= r.getBedType() %></span>
                            </div>

                            <div class="mt-auto pt-3 border-top d-flex justify-content-between align-items-center gap-2">
                                <div class="btn-group btn-group-sm">
                                    <a href="${pageContext.request.contextPath}/rooms?action=view&roomNumber=<%= r.getRoomNumber() %>" 
                                       class="btn btn-outline-secondary" title="View Details">
                                        <i class="bi bi-eye"></i> Details
                                    </a>
                                    <% if (isStaff) { %>
                                        <a href="${pageContext.request.contextPath}/rooms?action=edit&roomNumber=<%= r.getRoomNumber() %>" 
                                           class="btn btn-outline-primary" title="Edit Room">
                                            <i class="bi bi-pencil-square"></i>
                                        </a>
                                        <button type="button" class="btn btn-outline-danger" 
                                                onclick="confirmAction('Permanently remove room #<%= r.getRoomNumber() %> from inventory?', '${pageContext.request.contextPath}/rooms?action=delete&roomNumber=<%= r.getRoomNumber() %>')" 
                                                title="Delete Room">
                                            <i class="bi bi-trash"></i>
                                        </button>
                                    <% } %>
                                </div>

                                <% if (r.isAvailable()) { %>
                                    <a href="${pageContext.request.contextPath}/reservations?action=new&roomNumber=<%= r.getRoomNumber() %>" 
                                       class="btn btn-gold btn-sm">
                                        Book Now
                                    </a>
                                <% } %>
                            </div>
                        </div>
                    </div>
                </div>
            <%  }
            } %>
        </div>
    </div>
</main>

<%@ include file="/includes/footer.jsp" %>
