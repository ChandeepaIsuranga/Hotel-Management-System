<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.hotel.model.User" %>
<%
    User currentUser = (User) session.getAttribute("currentUser");
    String activePage = request.getParameter("active");
    if (activePage == null) activePage = "";
    boolean isStaff = (currentUser != null && currentUser.isStaff());
    String roleDisplay = (currentUser == null) ? "" : (currentUser.isAdmin() ? "ADMIN" : (currentUser.isStaff() ? "STAFF" : "CLIENT"));
    String roleBadgeClass = (currentUser == null) ? "bg-secondary" : (currentUser.isAdmin() ? "bg-danger" : (currentUser.isStaff() ? "bg-primary" : "bg-success"));
%>
<nav class="navbar navbar-expand-lg navbar-dark hotel-navbar sticky-top">
    <div class="container-fluid px-lg-5">
        <a class="navbar-brand d-flex align-items-center" href="${pageContext.request.contextPath}/">
            <i class="bi bi-buildings-fill text-gold me-2 fs-4"></i>
            <span>Grand Horizon <span class="text-gold fw-normal fs-6 d-none d-sm-inline">Luxury Resort</span></span>
        </a>

        <button class="navbar-toggler border-0" type="button" data-bs-toggle="collapse" data-bs-target="#hotelNav" 
                aria-controls="hotelNav" aria-expanded="false" aria-label="Toggle navigation">
            <span class="navbar-toggler-icon"></span>
        </button>

        <div class="collapse navbar-collapse" id="hotelNav">
            <% if (currentUser != null) { %>
                <ul class="navbar-nav me-auto mb-2 mb-lg-0 ms-lg-4">
                    <li class="nav-item">
                        <a class="nav-link <%= "home".equals(activePage) ? "active" : "" %>" 
                           href="${pageContext.request.contextPath}/">
                            <i class="bi bi-house-door-fill me-1"></i> Home
                        </a>
                    </li>
                    <li class="nav-item">
                        <a class="nav-link <%= "dashboard".equals(activePage) ? "active" : "" %>" 
                           href="${pageContext.request.contextPath}/dashboard">
                            <i class="bi bi-speedometer2 me-1"></i> <%= isStaff ? "Admin Dashboard" : "Client Dashboard" %>
                        </a>
                    </li>
                    <li class="nav-item">
                        <a class="nav-link <%= "rooms".equals(activePage) ? "active" : "" %>" 
                           href="${pageContext.request.contextPath}/rooms?action=list">
                            <i class="bi bi-door-open-fill me-1"></i> <%= isStaff ? "Rooms" : "Browse Rooms" %>
                        </a>
                    </li>
                    <li class="nav-item">
                        <a class="nav-link <%= "reservations".equals(activePage) ? "active" : "" %>" 
                           href="${pageContext.request.contextPath}/reservations?action=list">
                            <i class="bi bi-calendar-check-fill me-1"></i> <%= isStaff ? "Reservations" : "My Bookings" %>
                        </a>
                    </li>
                    <% if (isStaff) { %>
                        <li class="nav-item">
                            <a class="nav-link <%= "users".equals(activePage) ? "active" : "" %>" 
                               href="${pageContext.request.contextPath}/users?action=list">
                                <i class="bi bi-people-fill me-1"></i> Users
                            </a>
                        </li>
                    <% } else { %>
                        <li class="nav-item">
                            <a class="nav-link <%= "users".equals(activePage) ? "active" : "" %>" 
                               href="${pageContext.request.contextPath}/users?action=view&username=<%= currentUser.getUsername() %>">
                                <i class="bi bi-person-circle me-1"></i> My Profile
                            </a>
                        </li>
                    <% } %>
                </ul>

                <div class="d-flex flex-column flex-lg-row align-items-stretch align-items-lg-center gap-2 gap-lg-3 mt-2 mt-lg-0">
                    <!-- User Account & Role Dropdown -->
                    <div class="dropdown">
                        <button class="btn btn-sm btn-outline-light dropdown-toggle d-flex align-items-center justify-content-between w-100" type="button" 
                                id="userMenuDropdown" data-bs-toggle="dropdown" aria-expanded="false">
                            <span>
                                <i class="bi <%= isStaff ? "bi-shield-check text-gold" : "bi-person-badge text-gold" %> me-1"></i>
                                <span><%= currentUser.getFullName() %></span>
                                <span class="badge <%= roleBadgeClass %> ms-1" style="font-size: 0.7rem;">
                                    <%= roleDisplay %>
                                </span>
                            </span>
                        </button>
                        <ul class="dropdown-menu dropdown-menu-end shadow" aria-labelledby="userMenuDropdown">
                            <li>
                                <div class="dropdown-header">
                                    <div class="fw-bold text-dark"><%= currentUser.getFullName() %></div>
                                    <div class="small text-muted">@<%= currentUser.getUsername() %> &bull; Account Type: <strong class="text-dark"><%= roleDisplay %></strong></div>
                                </div>
                            </li>
                            <li><hr class="dropdown-divider"></li>
                            <li>
                                <a class="dropdown-item" href="${pageContext.request.contextPath}/users?action=view&username=<%= currentUser.getUsername() %>">
                                    <i class="bi bi-person-lines-fill me-2 text-secondary"></i> My Profile
                                </a>
                            </li>
                            <li>
                                <a class="dropdown-item" href="${pageContext.request.contextPath}/users?action=edit&username=<%= currentUser.getUsername() %>">
                                    <i class="bi bi-pencil-square me-2 text-primary"></i> Edit Profile Details
                                </a>
                            </li>
                            <% if (isStaff) { %>
                                <li>
                                    <a class="dropdown-item" href="${pageContext.request.contextPath}/users?action=register">
                                        <i class="bi bi-person-plus-fill me-2 text-success"></i> Register New User
                                    </a>
                                </li>
                            <% } %>
                            <li><hr class="dropdown-divider"></li>
                            <li><h6 class="dropdown-header text-uppercase" style="font-size: 0.7rem;">Quick Portal Switch</h6></li>
                            <li>
                                <a class="dropdown-item small" href="${pageContext.request.contextPath}/auth?action=switch&user=john_doe">
                                    <span class="badge bg-success me-2">CLIENT</span> Kasun Perera
                                </a>
                            </li>
                            <li>
                                <a class="dropdown-item small" href="${pageContext.request.contextPath}/auth?action=switch&user=admin">
                                    <span class="badge bg-danger me-2">ADMIN</span> Nihal Jayasinghe
                                </a>
                            </li>
                            <li><hr class="dropdown-divider"></li>
                            <li>
                                <a class="dropdown-item text-danger fw-semibold" href="${pageContext.request.contextPath}/auth?action=logout">
                                    <i class="bi bi-box-arrow-right me-2"></i> Sign Out
                                </a>
                            </li>
                        </ul>
                    </div>

                    <a href="${pageContext.request.contextPath}/reservations?action=new" class="btn btn-gold btn-sm d-flex align-items-center justify-content-center">
                        <i class="bi bi-plus-circle me-1"></i> Book Room
                    </a>
                </div>
            <% } else { %>
                <ul class="navbar-nav me-auto mb-2 mb-lg-0 ms-lg-4">
                    <li class="nav-item">
                        <a class="nav-link <%= "home".equals(activePage) ? "active" : "" %>" href="${pageContext.request.contextPath}/">
                            <i class="bi bi-house-door-fill me-1"></i> Home
                        </a>
                    </li>
                    <li class="nav-item">
                        <a class="nav-link <%= "rooms".equals(activePage) ? "active" : "" %>" href="${pageContext.request.contextPath}/rooms?action=list">
                            <i class="bi bi-door-open-fill me-1"></i> Rooms &amp; Suites
                        </a>
                    </li>
                </ul>
                <div class="d-flex flex-column flex-lg-row gap-2 mt-2 mt-lg-0">
                    <a href="${pageContext.request.contextPath}/auth?action=login" class="btn btn-outline-light btn-sm">
                        <i class="bi bi-box-arrow-in-right me-1"></i> Sign In
                    </a>
                    <a href="${pageContext.request.contextPath}/auth?action=register" class="btn btn-gold btn-sm">
                        <i class="bi bi-person-plus-fill me-1"></i> Register Free
                    </a>
                </div>
            <% } %>
        </div>
    </div>
</nav>
