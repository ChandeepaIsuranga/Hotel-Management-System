<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    String enteredUsername = (String) request.getAttribute("enteredUsername");
    if (enteredUsername == null) {
        enteredUsername = request.getParameter("username");
    }
    if (enteredUsername == null) enteredUsername = "";

    String selectedPortal = (String) request.getAttribute("selectedPortal");
    if (selectedPortal == null) {
        selectedPortal = request.getParameter("portal");
    }
    if (selectedPortal == null || (!"admin".equalsIgnoreCase(selectedPortal) && !"client".equalsIgnoreCase(selectedPortal))) {
        selectedPortal = "client";
    }
    boolean isAdminPortal = "admin".equalsIgnoreCase(selectedPortal);
%>
<jsp:include page="/includes/header.jsp">
    <jsp:param name="title" value="Sign In" />
</jsp:include>

<main class="d-flex align-items-center justify-content-center py-4 py-md-5 auth-bg" style="min-height: 85vh;">
    <div class="container" style="max-width: 490px;">
        <div class="text-center mb-4">
            <div class="d-inline-flex align-items-center justify-content-center rounded-circle bg-navy text-gold mb-3 shadow-sm" style="width: 64px; height: 64px; background: #0f172a;">
                <i class="bi bi-buildings-fill fs-2"></i>
            </div>
            <h2 class="hotel-brand mb-1">Grand Horizon Luxury Resort</h2>
            <p class="text-muted small mb-0">Hotel Room Reservation &bull; Guest &amp; Management Portal</p>
        </div>

        <%@ include file="/includes/alerts.jsp" %>

        <div class="hotel-card p-3 p-md-4 shadow-lg border-0">
            <!-- Portal Mode Switcher Tabs (Client vs Admin) -->
            <ul class="nav nav-pills nav-fill bg-light p-1 rounded-3 mb-4" id="portalTabs" role="tablist">
                <li class="nav-item" role="presentation">
                    <button type="button" class="nav-link fw-semibold <%= !isAdminPortal ? "active bg-navy text-white" : "text-dark" %>"
                            id="clientPortalTab" onclick="switchLoginPortal('client')">
                        <i class="bi bi-person-circle me-1"></i> Client / Guest
                    </button>
                </li>
                <li class="nav-item" role="presentation">
                    <button type="button" class="nav-link fw-semibold <%= isAdminPortal ? "active bg-navy text-white" : "text-dark" %>"
                            id="adminPortalTab" onclick="switchLoginPortal('admin')">
                        <i class="bi bi-shield-lock-fill me-1"></i> Admin / Staff
                    </button>
                </li>
            </ul>

            <form action="${pageContext.request.contextPath}/auth" method="post" novalidate>
                <input type="hidden" name="action" value="login">
                <input type="hidden" name="portal" id="loginPortalInput" value="<%= isAdminPortal ? "admin" : "client" %>">

                <div class="mb-3">
                    <h5 class="fw-bold mb-1" id="loginHeading">
                        <%= isAdminPortal ? "Staff &amp; Administrator Sign In" : "Welcome Back, Valued Guest" %>
                    </h5>
                    <p class="text-muted small mb-3" id="loginSubheading">
                        <%= isAdminPortal ? "Sign in to manage rooms, guests, bookings, and resort operations." : "Sign in to book luxury rooms, track stays, and view invoices." %>
                    </p>
                </div>

                <div class="mb-3">
                    <label for="loginUsername" class="form-label fw-semibold">Username or Email <span class="text-danger">*</span></label>
                    <div class="input-group">
                        <span class="input-group-text bg-light"><i class="bi bi-person"></i></span>
                        <input type="text" id="loginUsername" name="username" class="form-control" 
                               value="<%= enteredUsername %>"
                               placeholder="Enter your username or email" required autofocus>
                    </div>
                </div>

                <div class="mb-4">
                    <label for="loginPassword" class="form-label fw-semibold">Password <span class="text-danger">*</span></label>
                    <div class="input-group">
                        <span class="input-group-text bg-light"><i class="bi bi-lock"></i></span>
                        <input type="password" id="loginPassword" name="password" class="form-control" placeholder="Enter your password" required>
                        <button class="btn btn-outline-secondary" type="button" onclick="togglePassword('loginPassword', this)" title="Show / Hide Password">
                            <i class="bi bi-eye"></i>
                        </button>
                    </div>
                </div>

                <button type="submit" class="btn btn-gold w-100 py-2 fw-semibold fs-6">
                    <i class="bi bi-box-arrow-in-right me-1"></i> Sign In
                </button>
            </form>

            <div class="text-center mt-3 pt-2">
                <span class="text-muted small">Don't have an account yet?</span>
                <a href="${pageContext.request.contextPath}/auth?action=register" class="fw-semibold text-decoration-none ms-1" style="color: #92400e;">
                    Create New Account <i class="bi bi-arrow-right"></i>
                </a>
            </div>
            <div class="text-center mt-2">
                <a href="${pageContext.request.contextPath}/" class="text-muted small text-decoration-none">
                    <i class="bi bi-house-door me-1"></i> Back to Main Guest Page
                </a>
            </div>

            <hr class="my-4">

            <!-- Quick Demo Accounts for Both Client and Admin Sides -->
            <div class="text-center">
                <span class="text-muted small d-block mb-2 fw-semibold text-uppercase">Quick Demo Access</span>
                <div class="row g-2">
                    <div class="col-12 col-sm-4">
                        <a href="${pageContext.request.contextPath}/auth?action=switch&user=john_doe" class="btn btn-outline-success btn-sm w-100">
                            <i class="bi bi-person-check-fill me-1"></i> Client Demo
                        </a>
                    </div>
                    <div class="col-12 col-sm-4">
                        <a href="${pageContext.request.contextPath}/auth?action=switch&user=staff_frontdesk" class="btn btn-outline-primary btn-sm w-100">
                            <i class="bi bi-headset me-1"></i> Staff Demo
                        </a>
                    </div>
                    <div class="col-12 col-sm-4">
                        <a href="${pageContext.request.contextPath}/auth?action=switch&user=admin" class="btn btn-outline-danger btn-sm w-100">
                            <i class="bi bi-shield-lock-fill me-1"></i> Admin Demo
                        </a>
                    </div>
                </div>
            </div>
        </div>
    </div>
</main>

<script>
function switchLoginPortal(mode) {
    var clientTab = document.getElementById('clientPortalTab');
    var adminTab = document.getElementById('adminPortalTab');
    var portalInput = document.getElementById('loginPortalInput');
    var heading = document.getElementById('loginHeading');
    var subheading = document.getElementById('loginSubheading');

    if (mode === 'admin') {
        portalInput.value = 'admin';
        adminTab.className = 'nav-link fw-semibold active bg-navy text-white';
        clientTab.className = 'nav-link fw-semibold text-dark';
        heading.textContent = 'Staff & Administrator Sign In';
        subheading.textContent = 'Sign in to manage rooms, guests, bookings, and resort operations.';
    } else {
        portalInput.value = 'client';
        clientTab.className = 'nav-link fw-semibold active bg-navy text-white';
        adminTab.className = 'nav-link fw-semibold text-dark';
        heading.textContent = 'Welcome Back, Valued Guest';
        subheading.textContent = 'Sign in to book luxury rooms, track stays, and view invoices.';
    }
}
</script>

<%@ include file="/includes/footer.jsp" %>
