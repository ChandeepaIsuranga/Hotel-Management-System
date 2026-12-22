<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.hotel.model.User" %>
<%@ page import="com.hotel.model.AdminUser" %>
<%@ page import="com.hotel.model.GuestUser" %>
<%@ page import="com.hotel.service.UserService" %>
<%!
    private String escHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
%>
<%
    User currentUser = (User) session.getAttribute("currentUser");
    if (currentUser == null) {
        response.sendRedirect(request.getContextPath() + "/auth?action=login");
        return;
    }
    boolean isStaff = currentUser.isStaff();

    User profileUser = (User) request.getAttribute("profileUser");
    if (profileUser == null) {
        String uParam = isStaff ? request.getParameter("username") : currentUser.getUsername();
        if (uParam != null && !uParam.trim().isEmpty()) {
            profileUser = UserService.getInstance().findById(uParam);
        }
        if (profileUser == null) {
            profileUser = UserService.getInstance().findById(currentUser.getUsername());
            if (profileUser == null) profileUser = currentUser;
        }
    }

    String initialLetter = "U";
    if (profileUser.getFullName() != null && !profileUser.getFullName().trim().isEmpty()) {
        initialLetter = profileUser.getFullName().trim().substring(0, 1).toUpperCase();
    }
    String profileRoleLabel = profileUser.isAdmin() ? "ADMIN" : (profileUser.isStaff() ? "STAFF" : "CLIENT");
    String profileRoleBadge = profileUser.isAdmin() ? "bg-danger" : (profileUser.isStaff() ? "bg-primary" : "bg-success");
    String pageTitle = profileUser.getFullName() + " - Profile";
    String backUrl = isStaff ? request.getContextPath() + "/users?action=list" : request.getContextPath() + "/dashboard";
    String bookingsUrl = isStaff
            ? request.getContextPath() + "/reservations?action=list&q=" + profileUser.getUsername()
            : request.getContextPath() + "/reservations?action=list";
%>

<jsp:include page="/includes/header.jsp">
    <jsp:param name="title" value="<%= pageTitle %>" />
</jsp:include>
<jsp:include page="/includes/navbar.jsp">
    <jsp:param name="active" value="users" />
</jsp:include>

<main class="py-4">
    <div class="container" style="max-width: 1020px;">
        <!-- Breadcrumb -->
        <nav aria-label="breadcrumb">
            <ol class="breadcrumb mb-1">
                <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/dashboard">Dashboard</a></li>
                <% if (isStaff) { %>
                    <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/users?action=list">User Directory</a></li>
                <% } %>
                <li class="breadcrumb-item active" aria-current="page">@<%= escHtml(profileUser.getUsername()) %></li>
            </ol>
        </nav>
        <div class="d-flex flex-wrap justify-content-between align-items-center mb-4 gap-2">
            <div>
                <h2 class="mb-0"><%= isStaff ? "Account Profile & Settings" : "My Account Profile" %></h2>
                <p class="text-muted small mb-0">View your membership details and update your contact information or password.</p>
            </div>
            <div class="d-flex flex-wrap gap-2">
                <a href="<%= backUrl %>" class="btn btn-outline-secondary btn-sm">
                    <i class="bi bi-arrow-left me-1"></i> <%= isStaff ? "Back to Users" : "Back to Dashboard" %>
                </a>
                <a href="<%= bookingsUrl %>" class="btn btn-navy btn-sm">
                    <i class="bi bi-calendar-check me-1"></i> <%= isStaff ? "View Bookings" : "My Bookings" %>
                </a>
            </div>
        </div>

        <%@ include file="/includes/alerts.jsp" %>

        <div class="row g-4">
            <!-- Left Column: Account Summary -->
            <div class="col-lg-5">
                <div class="hotel-card h-100">
                    <div class="card-body p-4">
                        <div class="text-center border-bottom pb-4 mb-4">
                            <div class="rounded-circle bg-gold text-white d-inline-flex align-items-center justify-content-center fs-1 fw-bold mb-3 shadow-sm" 
                                 style="width: 84px; height: 84px;">
                                <%= initialLetter %>
                            </div>
                            <h4 class="mb-1"><%= escHtml(profileUser.getFullName()) %></h4>
                            <div class="text-muted small mb-2">@<%= escHtml(profileUser.getUsername()) %> &bull; <%= escHtml(profileUser.getId()) %></div>
                            <div class="d-flex justify-content-center gap-2 flex-wrap">
                                <span class="badge <%= profileRoleBadge %> badge-status"><%= profileRoleLabel %> USER</span>
                                <span class="badge <%= profileUser.isActive() ? "bg-success-subtle text-success border border-success-subtle" : "bg-danger-subtle text-danger" %> badge-status">
                                    <%= escHtml(profileUser.getStatus()) %>
                                </span>
                            </div>
                        </div>

                        <ul class="list-group list-group-flush border rounded-3 mb-3">
                            <li class="list-group-item d-flex justify-content-between align-items-center flex-wrap gap-2">
                                <span class="text-muted small">Email:</span>
                                <span class="fw-semibold small"><%= escHtml(profileUser.getEmail()) %></span>
                            </li>
                            <li class="list-group-item d-flex justify-content-between align-items-center flex-wrap gap-2">
                                <span class="text-muted small">Phone:</span>
                                <span class="fw-semibold small"><%= escHtml(profileUser.getPhoneNumber()) %></span>
                            </li>
                            <li class="list-group-item d-flex justify-content-between align-items-center flex-wrap gap-2">
                                <span class="text-muted small">Address:</span>
                                <span class="fw-semibold small text-end"><%= escHtml(profileUser.getAddress()) %></span>
                            </li>
                            <li class="list-group-item d-flex justify-content-between align-items-center flex-wrap gap-2">
                                <span class="text-muted small">Loyalty Points:</span>
                                <span class="badge bg-gold-light text-dark fw-bold"><%= profileUser.getLoyaltyPoints() %> pts</span>
                            </li>
                            <% if (profileUser instanceof GuestUser) { %>
                                <li class="list-group-item d-flex justify-content-between align-items-center flex-wrap gap-2">
                                    <span class="text-muted small">Membership Tier:</span>
                                    <span class="badge bg-primary"><%= ((GuestUser) profileUser).getLoyaltyTier() %> (<%= Math.round(((GuestUser) profileUser).calculateDiscountRate() * 100) %>% Off)</span>
                                </li>
                                <li class="list-group-item d-flex justify-content-between align-items-center flex-wrap gap-2">
                                    <span class="text-muted small">Document ID:</span>
                                    <span class="fw-semibold small"><%= escHtml(((GuestUser) profileUser).getIdentityDocNumber()) %></span>
                                </li>
                            <% } else if (profileUser instanceof AdminUser) { %>
                                <li class="list-group-item d-flex justify-content-between align-items-center flex-wrap gap-2">
                                    <span class="text-muted small">Department:</span>
                                    <span class="fw-semibold small"><%= escHtml(((AdminUser) profileUser).getDepartment()) %></span>
                                </li>
                                <li class="list-group-item d-flex justify-content-between align-items-center flex-wrap gap-2">
                                    <span class="text-muted small">Access Level:</span>
                                    <span class="fw-semibold small">Level <%= ((AdminUser) profileUser).getAccessLevel() %></span>
                                </li>
                            <% } %>
                        </ul>

                        <div class="p-3 bg-light rounded-3 border small">
                            <span class="text-muted d-block mb-1">Role Classification:</span>
                            <strong class="text-dark"><%= escHtml(profileUser.getRoleTitle()) %></strong>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Right Column: Direct Profile Update Form -->
            <div class="col-lg-7">
                <div class="hotel-card h-100">
                    <div class="hotel-card-header bg-light">
                        <h5 class="mb-0 text-dark">
                            <i class="bi bi-pencil-square text-gold me-2"></i>
                            Update Profile Details
                        </h5>
                    </div>
                    <div class="card-body p-4">
                        <form action="${pageContext.request.contextPath}/users" method="post">
                            <input type="hidden" name="action" value="update">
                            <input type="hidden" name="returnTo" value="profile">
                            <input type="hidden" name="username" value="<%= escHtml(profileUser.getUsername()) %>">

                            <div class="row g-3">
                                <div class="col-md-6">
                                    <label class="form-label fw-semibold">Username</label>
                                    <input type="text" class="form-control bg-light" value="<%= escHtml(profileUser.getUsername()) %>" readonly>
                                </div>

                                <div class="col-md-6">
                                    <label class="form-label fw-semibold">Account Type</label>
                                    <input type="text" class="form-control bg-light" value="<%= profileRoleLabel %>" readonly>
                                </div>

                                <div class="col-12">
                                    <label class="form-label fw-semibold">Full Legal Name <span class="text-danger">*</span></label>
                                    <input type="text" name="fullName" class="form-control" value="<%= escHtml(profileUser.getFullName()) %>" required>
                                </div>

                                <div class="col-md-6">
                                    <label class="form-label fw-semibold">Email Address <span class="text-danger">*</span></label>
                                    <input type="email" name="email" class="form-control" value="<%= escHtml(profileUser.getEmail()) %>" required>
                                </div>

                                <div class="col-md-6">
                                    <label class="form-label fw-semibold">Phone Number <span class="text-danger">*</span></label>
                                    <input type="tel" name="phoneNumber" class="form-control" value="<%= escHtml(profileUser.getPhoneNumber()) %>" required>
                                </div>

                                <div class="col-12">
                                    <label class="form-label fw-semibold">Residential Address</label>
                                    <input type="text" name="address" class="form-control" value="<%= escHtml(profileUser.getAddress()) %>" placeholder="Enter your address">
                                </div>

                                <div class="col-12">
                                    <label class="form-label fw-semibold">
                                        <%= profileUser.isStaff() ? "Department / Division" : "NIC or Passport Number" %>
                                    </label>
                                    <input type="text" name="extraData" class="form-control" value="<%= escHtml(profileUser.getExtraData()) %>">
                                </div>

                                <% if (isStaff) { %>
                                    <div class="col-md-6">
                                        <label class="form-label fw-semibold">System Role</label>
                                        <select name="role" class="form-select">
                                            <option value="GUEST" <%= "GUEST".equalsIgnoreCase(profileUser.getRole()) ? "selected" : "" %>>Client / Guest</option>
                                            <option value="STAFF" <%= "STAFF".equalsIgnoreCase(profileUser.getRole()) ? "selected" : "" %>>Hotel Staff</option>
                                            <option value="ADMIN" <%= "ADMIN".equalsIgnoreCase(profileUser.getRole()) ? "selected" : "" %>>Administrator</option>
                                        </select>
                                    </div>
                                    <div class="col-md-6">
                                        <label class="form-label fw-semibold">Account Status</label>
                                        <select name="status" class="form-select">
                                            <option value="ACTIVE" <%= "ACTIVE".equalsIgnoreCase(profileUser.getStatus()) ? "selected" : "" %>>Active</option>
                                            <option value="INACTIVE" <%= "INACTIVE".equalsIgnoreCase(profileUser.getStatus()) ? "selected" : "" %>>Inactive</option>
                                        </select>
                                    </div>
                                <% } %>

                                <div class="col-12">
                                    <label class="form-label fw-semibold">
                                        New Password <span class="text-muted fw-normal small">(Leave blank to keep your current password)</span>
                                    </label>
                                    <div class="input-group">
                                        <span class="input-group-text bg-light"><i class="bi bi-lock"></i></span>
                                        <input type="password" name="password" id="profileNewPassword" class="form-control"
                                               placeholder="Enter new password (min 4 characters)">
                                        <button class="btn btn-outline-secondary" type="button" onclick="togglePassword('profileNewPassword', this)" title="Show / Hide Password">
                                            <i class="bi bi-eye"></i>
                                        </button>
                                    </div>
                                </div>
                            </div>

                            <hr class="my-4">

                            <div class="d-flex justify-content-end gap-2">
                                <button type="submit" class="btn btn-gold px-4 fw-semibold">
                                    <i class="bi bi-check-circle-fill me-1"></i> Save Profile Changes
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            </div>
        </div>
    </div>
</main>

<%@ include file="/includes/footer.jsp" %>
