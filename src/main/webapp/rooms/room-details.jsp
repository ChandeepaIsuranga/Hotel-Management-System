<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.hotel.model.*" %>
<%@ page import="com.hotel.service.RoomService" %>
<%@ page import="java.util.List" %>
<%
    User currentUser = (User) session.getAttribute("currentUser");
    boolean isStaff = (currentUser != null && currentUser.isStaff());

    Room room = (Room) request.getAttribute("room");
    if (room == null) {
        String num = request.getParameter("roomNumber");
        if (num != null && !num.trim().isEmpty()) {
            room = RoomService.getInstance().findById(num.trim());
        }
        if (room == null) {
            response.sendRedirect(request.getContextPath() + "/rooms?action=list");
            return;
        }
    }

    String imgUrl = "https://images.unsplash.com/photo-1590490360182-c33d57733427?auto=format&fit=crop&w=1200&q=80";
    if (room instanceof DeluxeRoom) {
        imgUrl = "https://images.unsplash.com/photo-1582719478250-c89cae4dc85b?auto=format&fit=crop&w=1200&q=80";
    } else if (room instanceof SuiteRoom) {
        imgUrl = "https://images.unsplash.com/photo-1631049307264-da0ec9d70304?auto=format&fit=crop&w=1200&q=80";
    }
    String pageTitle = "Room #" + room.getRoomNumber() + " Details";
%>

<jsp:include page="/includes/header.jsp">
    <jsp:param name="title" value="<%= pageTitle %>" />
</jsp:include>
<jsp:include page="/includes/navbar.jsp">
    <jsp:param name="active" value="rooms" />
</jsp:include>

<main class="py-4">
    <div class="container" style="max-width: 950px;">
        <!-- Breadcrumb -->
        <nav aria-label="breadcrumb">
            <ol class="breadcrumb mb-2">
                <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/<%= (currentUser != null) ? "dashboard" : "" %>"><%= (currentUser != null) ? "Dashboard" : "Home" %></a></li>
                <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/rooms?action=list">Room Catalog</a></li>
                <li class="breadcrumb-item active" aria-current="page">Room #<%= room.getRoomNumber() %></li>
            </ol>
        </nav>

        <div class="hotel-card mb-4 overflow-hidden">
            <div style="min-height: 290px; background-image: url('<%= imgUrl %>'); background-size: cover; background-position: center; position: relative;"
                 class="d-flex align-items-end">
                <div style="position: absolute; inset: 0; background: linear-gradient(180deg, rgba(15,23,42,0.2) 0%, rgba(15,23,42,0.88) 100%);"></div>
                <div class="position-relative w-100 p-4 d-flex flex-column flex-md-row justify-content-between align-items-start align-items-md-end gap-3 text-white">
                    <div>
                        <span class="badge <%= room.getCategoryBadgeColor() %> mb-2 fs-6">
                            <%= room.getRoomType().getDisplayName() %>
                        </span>
                        <h1 class="text-white mb-1">Room #<%= room.getRoomNumber() %></h1>
                        <div class="d-flex flex-wrap align-items-center gap-2 gap-md-3 small text-white-50">
                            <span><i class="bi bi-people me-1"></i> Max <%= room.getMaxOccupancy() %> Guests</span>
                            <span>&bull;</span>
                            <span><i class="bi bi-layout-text-sidebar me-1"></i> <%= room.getBedType() %></span>
                            <% if (room.isHasBalcony()) { %>
                                <span>&bull;</span>
                                <span><i class="bi bi-sun me-1"></i> Private Balcony</span>
                            <% } %>
                            <% if (room.isHasOceanView()) { %>
                                <span>&bull;</span>
                                <span><i class="bi bi-water me-1"></i> Ocean View</span>
                            <% } %>
                        </div>
                    </div>
                    <div>
                        <% if (room.isAvailable()) { %>
                            <a href="${pageContext.request.contextPath}/reservations?action=new&roomNumber=<%= room.getRoomNumber() %>" 
                               class="btn btn-gold btn-lg shadow">
                                <i class="bi bi-calendar-check me-2"></i> Book This Room
                            </a>
                        <% } else { %>
                            <button class="btn btn-secondary btn-lg" disabled>Currently Occupied</button>
                        <% } %>
                    </div>
                </div>
            </div>

            <div class="card-body p-4">
                <div class="row g-4">
                    <!-- Description & Amenities -->
                    <div class="col-lg-7">
                        <h5 class="fw-bold mb-3">Room Overview</h5>
                        <p class="text-secondary leading-relaxed">
                            <%= room.getDescription() %>
                        </p>

                        <h5 class="fw-bold mt-4 mb-3">Included Amenities</h5>
                        <div class="row g-2">
                            <%
                                List<String> amenities = room.getIncludedAmenities();
                                for (String item : amenities) {
                            %>
                                <div class="col-sm-6">
                                    <div class="d-flex align-items-center p-2 rounded bg-light small">
                                        <i class="bi bi-check-circle-fill text-gold me-2"></i>
                                        <span><%= item %></span>
                                    </div>
                                </div>
                            <%
                                }
                            %>
                        </div>
                    </div>

                    <!-- Pricing & Seasonal Rates -->
                    <div class="col-lg-5">
                        <div class="p-4 bg-light rounded-3 border">
                            <h6 class="fw-bold text-uppercase text-muted small mb-3">Rate Breakdown</h6>
                            
                            <div class="d-flex justify-content-between align-items-center mb-2">
                                <span class="text-muted">Base Nightly Rate:</span>
                                <span class="fw-bold fs-5 text-gold">Rs. <%= String.format("%,.2f", room.getBasePricePerNight()) %></span>
                            </div>

                            <hr class="my-2">

                            <div class="mb-3">
                                <label class="small text-muted d-block">Standard Rate (2 Guests):</label>
                                <span class="badge bg-secondary fs-6">Rs. <%= String.format("%,.2f", room.calculateNightlyRate(2, false)) %> / night</span>
                            </div>

                            <div class="mb-3">
                                <label class="small text-muted d-block">Peak Season Rate (2 Guests):</label>
                                <span class="badge bg-gold-light text-dark fs-6">Rs. <%= String.format("%,.2f", room.calculateNightlyRate(2, true)) %> / night</span>
                                <small class="d-block text-muted mt-1">
                                    * Loyalty membership discounts apply automatically at checkout.
                                </small>
                            </div>

                            <hr class="my-3">

                            <div class="d-grid gap-2">
                                <% if (isStaff) { %>
                                    <a href="${pageContext.request.contextPath}/rooms?action=edit&roomNumber=<%= room.getRoomNumber() %>" 
                                       class="btn btn-outline-primary btn-sm">
                                        <i class="bi bi-pencil-square me-1"></i> Edit Room Specifications
                                    </a>
                                <% } %>
                                <a href="${pageContext.request.contextPath}/rooms?action=list" 
                                   class="btn btn-outline-secondary btn-sm">
                                    <i class="bi bi-arrow-left me-1"></i> Return to Room Catalog
                                </a>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>
</main>

<%@ include file="/includes/footer.jsp" %>
