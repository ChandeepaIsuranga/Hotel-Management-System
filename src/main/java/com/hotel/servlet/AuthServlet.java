package com.hotel.servlet;

import com.hotel.model.AdminUser;
import com.hotel.model.GuestUser;
import com.hotel.model.User;
import com.hotel.service.UserService;
import com.hotel.util.ValidationUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

/**
 * Controller Servlet for Authentication, Registration, and Session Management.
 * Supports both Client (Guest) and Admin/Staff login & registration flows.
 */
@WebServlet(name = "AuthServlet", urlPatterns = {"/auth"})
public class AuthServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private UserService userService;

    @Override
    public void init() throws ServletException {
        super.init();
        this.userService = UserService.getInstance();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        String action = request.getParameter("action");
        if (action == null || action.trim().isEmpty()) {
            action = "login";
        }

        HttpSession existingSession = request.getSession(false);
        User currentUser = (existingSession != null) ? (User) existingSession.getAttribute("currentUser") : null;

        switch (action.toLowerCase()) {
            case "logout":
                handleLogout(request, response);
                break;
            case "switch":
                handleDemoSwitch(request, response);
                break;
            case "register":
                if (currentUser != null) {
                    if (currentUser.isStaff()) {
                        response.sendRedirect(request.getContextPath() + "/users?action=register");
                    } else {
                        response.sendRedirect(request.getContextPath() + "/dashboard");
                    }
                    return;
                }
                request.getRequestDispatcher("/register.jsp").forward(request, response);
                break;
            case "login":
            default:
                if (currentUser != null && !"true".equalsIgnoreCase(request.getParameter("force"))) {
                    response.sendRedirect(request.getContextPath() + "/dashboard");
                    return;
                }
                request.getRequestDispatcher("/login.jsp").forward(request, response);
                break;
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String action = request.getParameter("action");
        if (action == null || action.trim().isEmpty()) {
            action = "login";
        }

        if ("register".equalsIgnoreCase(action)) {
            handleRegister(request, response);
        } else {
            handleLogin(request, response);
        }
    }

    private void handleLogin(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        String username = request.getParameter("username");
        String password = request.getParameter("password");
        String portal = request.getParameter("portal"); // optional: "client" or "admin"

        if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            request.setAttribute("errorMessage", "Please enter both username/email and password.");
            request.setAttribute("selectedPortal", portal != null ? portal : "client");
            request.getRequestDispatcher("/login.jsp").forward(request, response);
            return;
        }

        User user = userService.authenticate(username.trim(), password);
        if (user == null) {
            request.setAttribute("errorMessage", "Invalid username/email or password, or account is inactive.");
            request.setAttribute("enteredUsername", username.trim());
            request.setAttribute("selectedPortal", portal != null ? portal : "client");
            request.getRequestDispatcher("/login.jsp").forward(request, response);
            return;
        }

        // Enforce portal selection feedback if user specifically chose Admin portal with Guest account (or vice versa)
        if ("admin".equalsIgnoreCase(portal) && !user.isStaff()) {
            request.setAttribute("errorMessage", "Access denied for Admin Portal: '" + user.getUsername() + "' is a Client/Guest account. Please sign in using the Client Portal tab.");
            request.setAttribute("enteredUsername", username.trim());
            request.setAttribute("selectedPortal", "client");
            request.getRequestDispatcher("/login.jsp").forward(request, response);
            return;
        }

        HttpSession session = request.getSession(true);
        session.setAttribute("currentUser", user);

        String roleBadgeText = user.isAdmin() ? "ADMIN" : (user.isStaff() ? "STAFF" : "CLIENT");
        String welcomeMsg = "Welcome back, " + user.getFullName() + "! Signed in as " + roleBadgeText + ".";
        String redirect = request.getParameter("redirect");
        if (redirect != null && !redirect.trim().isEmpty() && redirect.startsWith("/")) {
            response.sendRedirect(request.getContextPath() + redirect);
        } else {
            response.sendRedirect(request.getContextPath() + "/dashboard?success=" + urlEncode(welcomeMsg));
        }
    }

    private void handleRegister(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        String username = request.getParameter("username");
        String password = request.getParameter("password");
        String confirmPassword = request.getParameter("confirmPassword");
        String fullName = request.getParameter("fullName");
        String email = request.getParameter("email");
        String phoneNumber = request.getParameter("phoneNumber");
        String address = request.getParameter("address");
        String role = request.getParameter("role");
        String extraData = request.getParameter("extraData");

        if (role == null || role.trim().isEmpty()) {
            role = "GUEST";
        }
        role = role.trim().toUpperCase();
        if (!"ADMIN".equals(role) && !"STAFF".equals(role)) {
            role = "GUEST";
        }

        // Preserve entered fields on validation error
        request.setAttribute("regUsername", username != null ? username.trim() : "");
        request.setAttribute("regFullName", fullName != null ? fullName.trim() : "");
        request.setAttribute("regEmail", email != null ? email.trim() : "");
        request.setAttribute("regPhone", phoneNumber != null ? phoneNumber.trim() : "");
        request.setAttribute("regAddress", address != null ? address.trim() : "");
        request.setAttribute("regExtra", extraData != null ? extraData.trim() : "");
        request.setAttribute("regRole", role);

        // Server-side validation
        if (fullName == null || fullName.trim().length() < 2) {
            forwardRegisterError(request, response, "Please enter your full legal name.");
            return;
        }
        if (!ValidationUtil.isValidUsername(username)) {
            forwardRegisterError(request, response, "Invalid username. Must be 3-20 alphanumeric or underscore characters.");
            return;
        }
        if (password == null || password.trim().length() < 4) {
            forwardRegisterError(request, response, "Password must be at least 4 characters long.");
            return;
        }
        if (confirmPassword != null && !password.equals(confirmPassword)) {
            forwardRegisterError(request, response, "Passwords do not match. Please re-enter carefully.");
            return;
        }
        if (!ValidationUtil.isValidEmail(email)) {
            forwardRegisterError(request, response, "Please enter a valid email address.");
            return;
        }
        if (!ValidationUtil.isValidPhoneNumber(phoneNumber)) {
            forwardRegisterError(request, response, "Please enter a valid phone number (e.g. +94-771234567).");
            return;
        }
        if (userService.findById(username.trim()) != null) {
            forwardRegisterError(request, response, "Username '" + username.trim() + "' is already taken. Please choose another.");
            return;
        }

        String id = userService.generateNextUserId();
        String cleanUsername = username.trim();
        String cleanName = fullName.trim();
        String cleanEmail = email.trim();
        String cleanPhone = phoneNumber.trim();
        String cleanAddr = (address != null && !address.trim().isEmpty()) ? address.trim() : "Colombo, Sri Lanka";
        String cleanExtra = (extraData != null && !extraData.trim().isEmpty())
                ? extraData.trim()
                : ("ADMIN".equals(role) ? "Hotel Operations" : ("STAFF".equals(role) ? "Front Desk" : "NIC-PENDING"));

        User newUser;
        if ("ADMIN".equals(role)) {
            newUser = new AdminUser(id, cleanUsername, password, cleanName, cleanEmail, cleanPhone, cleanAddr, "ACTIVE", 500, cleanExtra);
        } else if ("STAFF".equals(role)) {
            newUser = new User(id, cleanUsername, password, cleanName, cleanEmail, cleanPhone, cleanAddr, "STAFF", "ACTIVE", 200, cleanExtra);
        } else {
            newUser = new GuestUser(id, cleanUsername, password, cleanName, cleanEmail, cleanPhone, cleanAddr, "ACTIVE", 100, cleanExtra);
        }

        boolean saved = userService.save(newUser);
        if (saved) {
            HttpSession session = request.getSession(true);
            session.setAttribute("currentUser", newUser);
            String roleBadgeText = newUser.isAdmin() ? "ADMIN" : (newUser.isStaff() ? "STAFF" : "CLIENT");
            String msg = "Account created successfully! Welcome, " + newUser.getFullName() + " (Signed in as " + roleBadgeText + ").";
            response.sendRedirect(request.getContextPath() + "/dashboard?success=" + urlEncode(msg));
        } else {
            forwardRegisterError(request, response, "Failed to save account. Please try again.");
        }
    }

    private void forwardRegisterError(HttpServletRequest request, HttpServletResponse response, String message)
            throws ServletException, IOException {
        request.setAttribute("errorMessage", message);
        request.getRequestDispatcher("/register.jsp").forward(request, response);
    }

    private void handleLogout(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        response.sendRedirect(request.getContextPath() + "/auth?action=login&success=" + urlEncode("You have signed out safely."));
    }

    /**
     * Quick account switcher for testing Client and Admin portals.
     */
    private void handleDemoSwitch(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        String username = request.getParameter("user");
        if (username != null && !username.trim().isEmpty()) {
            User user = userService.findById(username.trim());
            if (user != null) {
                HttpSession session = request.getSession(true);
                session.setAttribute("currentUser", user);
            }
        }
        String redirect = request.getParameter("redirect");
        if (redirect != null && !redirect.isEmpty()) {
            response.sendRedirect(request.getContextPath() + redirect);
        } else {
            response.sendRedirect(request.getContextPath() + "/dashboard");
        }
    }

    private String urlEncode(String text) {
        if (text == null) return "";
        try {
            return URLEncoder.encode(text, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return text;
        }
    }
}
