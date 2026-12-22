<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.hotel.model.User" %>
<%@ page import="com.hotel.service.UserService" %>
<%!
    private String escAttr(String s) {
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

    String formMode = (String) request.getAttribute("formMode");
    User u = (User) request.getAttribute("user");

    // Fallback if JSP accessed directly with ?username=...
    if (u == null) {
        String uParam = request.getParameter("username");
        if (uParam != null && !uParam.trim().isEmpty()) {
            u = isStaff ? UserService.getInstance().findById(uParam.trim()) : UserService.getInstance().findById(currentUser.getUsername());
            if (u != null) formMode = "edit";
        }
    }

    if (formMode == null) formMode = "create";
    boolean isEdit = "edit".equalsIgnoreCase(formMode);

    if (!isStaff && !isEdit) {
        u = UserService.getInstance().findById(currentUser.getUsername());
        if (u == null) u = currentUser;
        isEdit = true;
    }

    String pageTitle = (isEdit && u != null)
            ? (isStaff ? "Edit User: " + u.getUsername() : "Edit My Profile")
            : "Register New User";
    String headingTitle = (isEdit && u != null)
            ? (isStaff ? "Edit User Details" : "Update My Profile")
            : "Register New Account";
    String cardHeading = (isEdit && u != null)
            ? "Modify Account: @" + u.getUsername()
            : "New User Registration";
    String cancelUrl = isStaff
            ? request.getContextPath() + "/users?action=list"
            : request.getContextPath() + "/users?action=view&username=" + currentUser.getUsername();
    String pwAttr = isEdit ? "" : "required minlength='4'";
    String pwPlaceholder = isEdit ? "Leave blank to keep unchanged" : "Minimum 4 characters";
    String extraPlaceholder = isStaff ? "e.g. PASSPORT-LK-9912 or Front Desk Operations" : "e.g. NIC-199512345678 or PASSPORT-LK-9912";
%>

<jsp:include page="/includes/header.jsp">
    <jsp:param name="title" value="<%= pageTitle %>" />
</jsp:include>
<jsp:include page="/includes/navbar.jsp">
    <jsp:param name="active" value="users" />
</jsp:include>

<main class="py-4">
    <div class="container" style="max-width: 800px;">
        <!-- Breadcrumb & Title -->
        <nav aria-label="breadcrumb">
            <ol class="breadcrumb mb-1">
                <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/dashboard">Dashboard</a></li>
                <% if (isStaff) { %>
                    <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/users?action=list">User Management</a></li>
                <% } else { %>
                    <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/users?action=view&username=<%= escAttr(currentUser.getUsername()) %>">My Profile</a></li>
                <% } %>
                <li class="breadcrumb-item active" aria-current="page"><%= isEdit ? "Edit Profile" : "Register User" %></li>
            </ol>
        </nav>
        <h2 class="mb-1"><%= headingTitle %></h2>
        <p class="text-muted small mb-4">Update account contact information, credentials, and preferences.</p>

        <%@ include file="/includes/alerts.jsp" %>

        <!-- User Form Card -->
        <div class="hotel-card">
            <div class="hotel-card-header bg-light">
                <h5 class="mb-0 text-dark">
                    <i class="bi <%= isEdit ? "bi-pencil-square" : "bi-person-plus-fill" %> text-gold me-2"></i>
                    <%= escAttr(cardHeading) %>
                </h5>
            </div>
            <div class="card-body p-4">
                <form action="${pageContext.request.contextPath}/users" method="post">
                    <input type="hidden" name="action" value="<%= isEdit ? "update" : "register" %>">

                    <div class="row g-3">
                        <!-- Username -->
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Username <span class="text-danger">*</span></label>
                            <input type="text" name="username" class="form-control <%= isEdit ? "bg-light" : "" %>" 
                                   value="<%= (u != null && u.getUsername() != null) ? escAttr(u.getUsername()) : "" %>" 
                                   <%= isEdit ? "readonly" : "required" %> 
                                   placeholder="e.g. kasun_p (3-20 chars)" pattern="^[a-zA-Z0-9_]{3,20}$">
                            <% if (isEdit) { %>
                                <div class="form-text">Username cannot be changed after creation.</div>
                            <% } %>
                        </div>

                        <!-- Password -->
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">
                                Password <%= isEdit ? "<span class='text-muted fw-normal'>(Leave blank to keep current)</span>" : "<span class='text-danger'>*</span>" %>
                            </label>
                            <div class="input-group">
                                <input type="password" name="password" id="userFormPassword" class="form-control" 
                                       <%= pwAttr %> 
                                       placeholder="<%= pwPlaceholder %>">
                                <button class="btn btn-outline-secondary" type="button" onclick="togglePassword('userFormPassword', this)" title="Show / Hide Password">
                                    <i class="bi bi-eye"></i>
                                </button>
                            </div>
                        </div>

                        <!-- Full Name -->
                        <div class="col-md-12">
                            <label class="form-label fw-semibold">Full Legal Name <span class="text-danger">*</span></label>
                            <input type="text" name="fullName" class="form-control" 
                                   value="<%= (u != null && u.getFullName() != null) ? escAttr(u.getFullName()) : "" %>" 
                                   required placeholder="e.g. Kasun Perera">
                        </div>

                        <!-- Email -->
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Email Address <span class="text-danger">*</span></label>
                            <input type="email" name="email" class="form-control" 
                                   value="<%= (u != null && u.getEmail() != null) ? escAttr(u.getEmail()) : "" %>" 
                                   required placeholder="e.g. guest@email.com">
                        </div>

                        <!-- Phone -->
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Phone Number <span class="text-danger">*</span></label>
                            <input type="tel" name="phoneNumber" class="form-control" 
                                   value="<%= (u != null && u.getPhoneNumber() != null) ? escAttr(u.getPhoneNumber()) : "" %>" 
                                   required placeholder="e.g. +94-771234567">
                        </div>

                        <!-- Address -->
                        <div class="col-md-12">
                            <label class="form-label fw-semibold">Physical Address</label>
                            <input type="text" name="address" class="form-control" 
                                   value="<%= (u != null && u.getAddress() != null) ? escAttr(u.getAddress()) : "" %>" 
                                   placeholder="e.g. 42 Peradeniya Road, Kandy, Sri Lanka">
                        </div>

                        <% if (isStaff) { %>
                            <!-- Role (Staff/Admin Only) -->
                            <div class="col-md-6">
                                <label class="form-label fw-semibold">System Role <span class="text-danger">*</span></label>
                                <select name="role" id="userRoleSelect" class="form-select" required>
                                    <option value="GUEST" <%= (u != null && "GUEST".equalsIgnoreCase(u.getRole())) ? "selected" : "" %>>Client / Guest</option>
                                    <option value="STAFF" <%= (u != null && "STAFF".equalsIgnoreCase(u.getRole())) ? "selected" : "" %>>Hotel Staff</option>
                                    <option value="ADMIN" <%= (u != null && "ADMIN".equalsIgnoreCase(u.getRole())) ? "selected" : "" %>>Administrator</option>
                                </select>
                            </div>

                            <!-- Status (Staff/Admin Only) -->
                            <div class="col-md-6">
                                <label class="form-label fw-semibold">Account Status</label>
                                <select name="status" class="form-select">
                                    <option value="ACTIVE" <%= (u != null && "ACTIVE".equalsIgnoreCase(u.getStatus())) ? "selected" : "" %>>Active</option>
                                    <option value="INACTIVE" <%= (u != null && "INACTIVE".equalsIgnoreCase(u.getStatus())) ? "selected" : "" %>>Inactive / Suspended</option>
                                </select>
                            </div>
                        <% } %>

                        <!-- Extra Data -->
                        <div class="col-md-12">
                            <label class="form-label fw-semibold"><%= isStaff ? "Department / Identity Document (Passport or NIC)" : "NIC / Passport Number" %></label>
                            <input type="text" name="extraData" class="form-control" 
                                   value="<%= (u != null && u.getExtraData() != null) ? escAttr(u.getExtraData()) : "" %>" 
                                   placeholder="<%= extraPlaceholder %>">
                        </div>
                    </div>

                    <hr class="my-4">

                    <div class="d-flex justify-content-end gap-2">
                        <a href="<%= cancelUrl %>" class="btn btn-outline-secondary px-4">Cancel</a>
                        <button type="submit" class="btn btn-gold px-4">
                            <i class="bi <%= isEdit ? "bi-check-circle" : "bi-save-fill" %> me-1"></i>
                            <%= isEdit ? "Save Changes" : "Create User" %>
                        </button>
                    </div>
                </form>
            </div>
        </div>
    </div>
</main>

<%@ include file="/includes/footer.jsp" %>
