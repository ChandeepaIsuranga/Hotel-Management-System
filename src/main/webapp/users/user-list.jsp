<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.List" %>
<%@ page import="com.hotel.model.*" %>
<%@ page import="com.hotel.service.UserService" %>
<%
    User currentUser = (User) session.getAttribute("currentUser");
    if (currentUser == null || !currentUser.isStaff()) {
        response.sendRedirect(request.getContextPath() + "/dashboard");
        return;
    }

    List<User> users = (List<User>) request.getAttribute("userList");
    if (users == null) {
        users = UserService.getInstance().findAll();
    }
    String searchQuery = (String) request.getAttribute("searchQuery");
    if (searchQuery == null) searchQuery = "";
    String selectedRole = (String) request.getAttribute("selectedRole");
    if (selectedRole == null) selectedRole = "ALL";
%>

<jsp:include page="/includes/header.jsp">
    <jsp:param name="title" value="User Management" />
</jsp:include>
<jsp:include page="/includes/navbar.jsp">
    <jsp:param name="active" value="users" />
</jsp:include>

<main class="py-4">
    <div class="container-fluid px-lg-5">
        <!-- Breadcrumb & Header -->
        <div class="d-flex flex-wrap justify-content-between align-items-center mb-4 gap-2">
            <div>
                <nav aria-label="breadcrumb">
                    <ol class="breadcrumb mb-1">
                        <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/dashboard" class="text-decoration-none">Dashboard</a></li>
                        <li class="breadcrumb-item active" aria-current="page">User Management</li>
                    </ol>
                </nav>
                <h2 class="mb-0">User Directory &amp; Accounts</h2>
                <p class="text-muted small mb-0">Manage registered guests, hotel staff, and administrator accounts.</p>
            </div>
            <div class="mt-2 mt-md-0">
                <a href="${pageContext.request.contextPath}/users?action=register" class="btn btn-gold d-flex align-items-center">
                    <i class="bi bi-person-plus-fill me-2"></i> Register New User
                </a>
            </div>
        </div>

        <%@ include file="/includes/alerts.jsp" %>

        <!-- Search & Filter Card -->
        <div class="hotel-card mb-4">
            <div class="card-body p-3">
                <form action="${pageContext.request.contextPath}/users" method="get" class="row g-2 align-items-center">
                    <input type="hidden" name="action" value="list">
                    <div class="col-md-6 col-lg-5">
                        <div class="input-group">
                            <span class="input-group-text bg-light border-end-0"><i class="bi bi-search"></i></span>
                            <input type="text" name="q" class="form-control border-start-0" 
                                   placeholder="Search by name, username, email, phone..." 
                                   value="<%= searchQuery %>">
                        </div>
                    </div>
                    <div class="col-md-4 col-lg-3">
                        <select name="role" class="form-select">
                            <option value="ALL" <%= "ALL".equals(selectedRole) ? "selected" : "" %>>All Roles</option>
                            <option value="ADMIN" <%= "ADMIN".equals(selectedRole) ? "selected" : "" %>>Administrators</option>
                            <option value="STAFF" <%= "STAFF".equals(selectedRole) ? "selected" : "" %>>Hotel Staff</option>
                            <option value="GUEST" <%= "GUEST".equals(selectedRole) ? "selected" : "" %>>Valued Guests</option>
                        </select>
                    </div>
                    <div class="col-md-2 d-flex gap-2">
                        <button type="submit" class="btn btn-navy flex-grow-1"><i class="bi bi-funnel-fill me-1"></i> Filter</button>
                        <a href="${pageContext.request.contextPath}/users?action=list" class="btn btn-outline-secondary" title="Reset Filters">
                            <i class="bi bi-arrow-counterclockwise"></i>
                        </a>
                    </div>
                </form>
            </div>
        </div>

        <!-- User Accounts Table Card -->
        <div class="hotel-card">
            <div class="hotel-card-header d-flex flex-wrap justify-content-between align-items-center gap-2">
                <span class="text-uppercase small fw-bold tracking-wide">Registered Accounts (<%= users.size() %> Found)</span>
                <span class="badge bg-secondary">Active Directory</span>
            </div>
            <div class="table-responsive">
                <table class="table hotel-table align-middle">
                    <thead>
                        <tr>
                            <th>User ID / Username</th>
                            <th>Full Name &amp; Contact</th>
                            <th>Role &amp; Access</th>
                            <th>Status</th>
                            <th>Details / Membership</th>
                            <th class="text-end">Actions</th>
                        </tr>
                    </thead>
                    <tbody>
                        <% if (users.isEmpty()) { %>
                            <tr>
                                <td colspan="6" class="text-center py-5 text-muted">
                                    <i class="bi bi-people fs-1 d-block mb-2 text-secondary opacity-50"></i>
                                    No users found matching the given search criteria.
                                </td>
                            </tr>
                        <% } else {
                            for (User u : users) {
                                String roleBadge = "bg-secondary";
                                if (u.isAdmin()) roleBadge = "bg-danger";
                                else if (u.isStaff()) roleBadge = "bg-primary";
                                else roleBadge = "bg-success";
                        %>
                            <tr>
                                <td>
                                    <div class="fw-bold text-dark">@<%= u.getUsername() %></div>
                                    <div class="small text-muted"><%= u.getId() %></div>
                                </td>
                                <td>
                                    <div class="fw-semibold"><%= u.getFullName() %></div>
                                    <div class="small text-muted"><i class="bi bi-envelope me-1"></i><%= u.getEmail() %></div>
                                    <div class="small text-muted"><i class="bi bi-telephone me-1"></i><%= u.getPhoneNumber() %></div>
                                </td>
                                <td>
                                    <span class="badge <%= roleBadge %> badge-status mb-1"><%= u.getRole() %></span>
                                    <div class="small text-secondary fst-italic"><%= u.getRoleTitle() %></div>
                                </td>
                                <td>
                                    <% if (u.isActive()) { %>
                                        <span class="badge bg-success-subtle text-success border border-success-subtle px-2 py-1">Active</span>
                                    <% } else { %>
                                        <span class="badge bg-danger-subtle text-danger border border-danger-subtle px-2 py-1">Inactive</span>
                                    <% } %>
                                </td>
                                <td>
                                    <% if (u instanceof AdminUser) { %>
                                        <div class="small">Dept: <strong><%= ((AdminUser) u).getDepartment() %></strong></div>
                                        <div class="small text-muted">Access Level: <%= ((AdminUser) u).getAccessLevel() %></div>
                                    <% } else if (u instanceof GuestUser) { %>
                                        <div class="small">Tier: <span class="badge bg-gold-light text-dark"><%= ((GuestUser) u).getLoyaltyTier() %></span></div>
                                        <div class="small text-muted">Doc: <%= ((GuestUser) u).getIdentityDocNumber() %></div>
                                    <% } else { %>
                                        <div class="small text-muted"><%= u.getExtraData() %></div>
                                    <% } %>
                                </td>
                                <td class="text-end">
                                    <div class="btn-group btn-group-sm">
                                        <a href="${pageContext.request.contextPath}/users?action=view&username=<%= u.getUsername() %>" 
                                           class="btn btn-outline-secondary" title="View Profile">
                                            <i class="bi bi-eye-fill"></i>
                                        </a>
                                        <a href="${pageContext.request.contextPath}/users?action=edit&username=<%= u.getUsername() %>" 
                                           class="btn btn-outline-primary" title="Edit User">
                                            <i class="bi bi-pencil-square"></i>
                                        </a>
                                        <% if (!"admin".equalsIgnoreCase(u.getUsername()) && !currentUser.getUsername().equalsIgnoreCase(u.getUsername())) { %>
                                            <button type="button" class="btn btn-outline-danger" 
                                                    onclick="confirmAction('Are you sure you want to delete user \'<%= u.getUsername() %>\'?', '${pageContext.request.contextPath}/users?action=delete&username=<%= u.getUsername() %>')" 
                                                    title="Delete User">
                                                <i class="bi bi-trash-fill"></i>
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
