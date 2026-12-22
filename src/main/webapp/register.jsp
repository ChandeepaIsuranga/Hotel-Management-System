<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    String regUsername = (String) request.getAttribute("regUsername");
    String regFullName = (String) request.getAttribute("regFullName");
    String regEmail = (String) request.getAttribute("regEmail");
    String regPhone = (String) request.getAttribute("regPhone");
    String regAddress = (String) request.getAttribute("regAddress");
    String regExtra = (String) request.getAttribute("regExtra");
    String regRole = (String) request.getAttribute("regRole");

    if (regUsername == null) regUsername = "";
    if (regFullName == null) regFullName = "";
    if (regEmail == null) regEmail = "";
    if (regPhone == null) regPhone = "";
    if (regAddress == null) regAddress = "";
    if (regExtra == null) regExtra = "";
    if (regRole == null || regRole.isEmpty()) {
        String pRole = request.getParameter("role");
        regRole = (pRole != null && !pRole.isEmpty()) ? pRole.toUpperCase() : "GUEST";
    }
    boolean isAdminReg = "ADMIN".equalsIgnoreCase(regRole) || "STAFF".equalsIgnoreCase(regRole);
%>
<jsp:include page="/includes/header.jsp">
    <jsp:param name="title" value="Create Account" />
</jsp:include>

<main class="d-flex align-items-center justify-content-center py-4 py-md-5 auth-bg" style="min-height: 88vh;">
    <div class="container" style="max-width: 650px;">
        <div class="text-center mb-4">
            <div class="d-inline-flex align-items-center justify-content-center rounded-circle text-gold mb-2 shadow-sm" style="width: 58px; height: 58px; background: #0f172a;">
                <i class="bi bi-person-plus-fill fs-3"></i>
            </div>
            <h2 class="hotel-brand mb-1">Create Your Account</h2>
            <p class="text-muted small mb-0">Grand Horizon Luxury Resort &bull; Client &amp; Administration Registration</p>
        </div>

        <%@ include file="/includes/alerts.jsp" %>

        <div class="hotel-card p-3 p-md-4 shadow-lg border-0">
            <!-- Account Type Tabs -->
            <ul class="nav nav-pills nav-fill bg-light p-1 rounded-3 mb-4" role="tablist">
                <li class="nav-item" role="presentation">
                    <button type="button" id="regClientTab"
                            class="nav-link fw-semibold <%= !isAdminReg ? "active bg-navy text-white" : "text-dark" %>"
                            onclick="switchRegisterRole('GUEST')">
                        <i class="bi bi-person-heart me-1"></i> Client / Guest Account
                    </button>
                </li>
                <li class="nav-item" role="presentation">
                    <button type="button" id="regAdminTab"
                            class="nav-link fw-semibold <%= isAdminReg ? "active bg-navy text-white" : "text-dark" %>"
                            onclick="switchRegisterRole('ADMIN')">
                        <i class="bi bi-shield-check me-1"></i> Admin / Staff Account
                    </button>
                </li>
            </ul>

            <form action="${pageContext.request.contextPath}/auth" method="post" id="registerForm">
                <input type="hidden" name="action" value="register">

                <div class="row g-3">
                    <!-- Full Name -->
                    <div class="col-md-6">
                        <label class="form-label fw-semibold">Full Legal Name <span class="text-danger">*</span></label>
                        <input type="text" name="fullName" class="form-control" value="<%= regFullName %>"
                               placeholder="e.g. Kasun Perera" required>
                    </div>

                    <!-- Username -->
                    <div class="col-md-6">
                        <label class="form-label fw-semibold">Username <span class="text-danger">*</span></label>
                        <input type="text" name="username" class="form-control" value="<%= regUsername %>"
                               placeholder="3-20 chars (e.g. kasun_p)" pattern="^[a-zA-Z0-9_]{3,20}$" required>
                    </div>

                    <!-- Email -->
                    <div class="col-md-6">
                        <label class="form-label fw-semibold">Email Address <span class="text-danger">*</span></label>
                        <input type="email" name="email" class="form-control" value="<%= regEmail %>"
                               placeholder="e.g. kasun@email.com" required>
                    </div>

                    <!-- Phone Number -->
                    <div class="col-md-6">
                        <label class="form-label fw-semibold">Phone Number <span class="text-danger">*</span></label>
                        <input type="tel" name="phoneNumber" class="form-control" value="<%= regPhone %>"
                               placeholder="e.g. +94-771234567" required>
                    </div>

                    <!-- Account Role Selection (shown when Admin/Staff tab is active or hidden as GUEST) -->
                    <div class="col-md-6" id="adminRoleGroup" style="display: <%= isAdminReg ? "block" : "none" %>;">
                        <label class="form-label fw-semibold">Management Role <span class="text-danger">*</span></label>
                        <select name="role" id="regRoleSelect" class="form-select" onchange="updateExtraFieldLabel()">
                            <option value="GUEST" <%= "GUEST".equalsIgnoreCase(regRole) ? "selected" : "" %>>Client / Guest</option>
                            <option value="STAFF" <%= "STAFF".equalsIgnoreCase(regRole) ? "selected" : "" %>>Hotel Staff</option>
                            <option value="ADMIN" <%= "ADMIN".equalsIgnoreCase(regRole) ? "selected" : "" %>>Administrator</option>
                        </select>
                    </div>

                    <!-- Extra Data: NIC/Passport or Department -->
                    <div class="<%= isAdminReg ? "col-md-6" : "col-md-12" %>" id="extraDataCol">
                        <label class="form-label fw-semibold" id="extraFieldLabel">
                            <%= isAdminReg ? "Department / Division" : "NIC or Passport Number" %>
                        </label>
                        <input type="text" name="extraData" id="extraFieldInput" class="form-control" value="<%= regExtra %>"
                               placeholder="<%= isAdminReg ? "e.g. Front Desk Operations / Management" : "e.g. NIC-199512345678 or PASSPORT-LK" %>">
                    </div>

                    <!-- Physical Address -->
                    <div class="col-12">
                        <label class="form-label fw-semibold">Residential Address</label>
                        <input type="text" name="address" class="form-control" value="<%= regAddress %>"
                               placeholder="e.g. 42 Galle Road, Colombo 03, Sri Lanka">
                    </div>

                    <!-- Password -->
                    <div class="col-md-6">
                        <label class="form-label fw-semibold">Password <span class="text-danger">*</span></label>
                        <div class="input-group">
                            <input type="password" name="password" id="regPassword" class="form-control"
                                   placeholder="Minimum 4 characters" minlength="4" required>
                            <button class="btn btn-outline-secondary" type="button" onclick="togglePassword('regPassword', this)">
                                <i class="bi bi-eye"></i>
                            </button>
                        </div>
                    </div>

                    <!-- Confirm Password -->
                    <div class="col-md-6">
                        <label class="form-label fw-semibold">Confirm Password <span class="text-danger">*</span></label>
                        <div class="input-group">
                            <input type="password" name="confirmPassword" id="regConfirmPassword" class="form-control"
                                   placeholder="Re-enter password" minlength="4" required>
                            <button class="btn btn-outline-secondary" type="button" onclick="togglePassword('regConfirmPassword', this)">
                                <i class="bi bi-eye"></i>
                            </button>
                        </div>
                    </div>
                </div>

                <div class="mt-4">
                    <button type="submit" class="btn btn-gold w-100 py-2 fw-semibold fs-6">
                        <i class="bi bi-check-circle-fill me-1"></i> Complete Registration &amp; Enter Portal
                    </button>
                </div>
            </form>

            <div class="text-center mt-3 pt-2 border-top">
                <span class="text-muted small">Already have an account?</span>
                <a href="${pageContext.request.contextPath}/auth?action=login" class="fw-semibold text-decoration-none ms-1" style="color: #92400e;">
                    Sign In Here <i class="bi bi-box-arrow-in-right"></i>
                </a>
            </div>
        </div>
    </div>
</main>

<script>
function switchRegisterRole(targetRole) {
    var clientTab = document.getElementById('regClientTab');
    var adminTab = document.getElementById('regAdminTab');
    var roleGroup = document.getElementById('adminRoleGroup');
    var roleSelect = document.getElementById('regRoleSelect');
    var extraCol = document.getElementById('extraDataCol');

    if (targetRole === 'ADMIN' || targetRole === 'STAFF') {
        adminTab.className = 'nav-link fw-semibold active bg-navy text-white';
        clientTab.className = 'nav-link fw-semibold text-dark';
        roleGroup.style.display = 'block';
        extraCol.className = 'col-md-6';
        roleSelect.value = (targetRole === 'STAFF') ? 'STAFF' : 'ADMIN';
    } else {
        clientTab.className = 'nav-link fw-semibold active bg-navy text-white';
        adminTab.className = 'nav-link fw-semibold text-dark';
        roleGroup.style.display = 'none';
        extraCol.className = 'col-md-12';
        roleSelect.value = 'GUEST';
    }
    updateExtraFieldLabel();
}

function updateExtraFieldLabel() {
    var roleSelect = document.getElementById('regRoleSelect');
    var label = document.getElementById('extraFieldLabel');
    var input = document.getElementById('extraFieldInput');
    if (roleSelect.value === 'GUEST') {
        label.textContent = 'NIC or Passport Number';
        input.placeholder = 'e.g. NIC-199512345678 or PASSPORT-LK';
    } else {
        label.textContent = 'Department / Division';
        input.placeholder = 'e.g. Front Desk Operations / Executive Management';
    }
}
</script>

<%@ include file="/includes/footer.jsp" %>
