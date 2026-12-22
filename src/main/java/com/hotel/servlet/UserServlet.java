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
import java.util.List;

/**
 * Controller Servlet for User Management & Profile Operations.
 * Enforces role-based permissions:
 * - Admin / Staff: Full directory, registration, editing, and deletion.
 * - Client / Guest: View and update only their own profile.
 */
@WebServlet(name = "UserServlet", urlPatterns = {"/users"})
public class UserServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private UserService userService;

    @Override
    public void init() throws ServletException {
        super.init();
        this.userService = UserService.getInstance();
    }

    private User getLoggedInUser(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User currentUser = (session != null) ? (User) session.getAttribute("currentUser") : null;
        if (currentUser == null) {
            response.sendRedirect(request.getContextPath() + "/auth?action=login");
            return null;
        }
        return currentUser;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        User currentUser = getLoggedInUser(request, response);
        if (currentUser == null) return;

        String action = request.getParameter("action");
        if (action == null || action.trim().isEmpty()) {
            action = currentUser.isStaff() ? "list" : "view";
        }

        switch (action.toLowerCase()) {
            case "new":
            case "register":
                if (!currentUser.isStaff()) {
                    response.sendRedirect(request.getContextPath() + "/dashboard?error=" + urlEncode("Access denied: Staff or Administrator access required."));
                    return;
                }
                showRegisterForm(request, response);
                break;
            case "edit":
                showEditForm(request, response, currentUser);
                break;
            case "view":
                showUserProfile(request, response, currentUser);
                break;
            case "delete":
                if (!currentUser.isStaff()) {
                    response.sendRedirect(request.getContextPath() + "/dashboard?error=" + urlEncode("Access denied: Staff or Administrator access required."));
                    return;
                }
                handleDeleteUser(request, response, currentUser);
                break;
            case "list":
            default:
                if (!currentUser.isStaff()) {
                    response.sendRedirect(request.getContextPath() + "/users?action=view&username=" + urlEncode(currentUser.getUsername()));
                    return;
                }
                listUsers(request, response);
                break;
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        User currentUser = getLoggedInUser(request, response);
        if (currentUser == null) return;

        String action = request.getParameter("action");
        if (action == null) {
            action = "register";
        }

        switch (action.toLowerCase()) {
            case "update":
                handleUpdateUser(request, response, currentUser);
                break;
            case "register":
            case "create":
            default:
                if (!currentUser.isStaff()) {
                    response.sendRedirect(request.getContextPath() + "/dashboard?error=" + urlEncode("Access denied: Only administrators can register accounts here."));
                    return;
                }
                handleRegisterUser(request, response);
                break;
        }
    }

    // --- Action Handlers ---

    private void listUsers(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        String query = request.getParameter("q");
        String role = request.getParameter("role");

        List<User> users;
        if ((query != null && !query.trim().isEmpty()) || (role != null && !role.trim().isEmpty())) {
            users = userService.searchUsers(query, role);
        } else {
            users = userService.findAll();
        }

        request.setAttribute("userList", users);
        request.setAttribute("searchQuery", query != null ? query : "");
        request.setAttribute("selectedRole", role != null ? role : "ALL");
        request.getRequestDispatcher("/users/user-list.jsp").forward(request, response);
    }

    private void showRegisterForm(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        request.setAttribute("formMode", "create");
        request.getRequestDispatcher("/users/user-form.jsp").forward(request, response);
    }

    private void showEditForm(HttpServletRequest request, HttpServletResponse response, User currentUser) 
            throws ServletException, IOException {
        String username = request.getParameter("username");
        if (!currentUser.isStaff()) {
            if (username != null && !username.equalsIgnoreCase(currentUser.getUsername())) {
                response.sendRedirect(request.getContextPath() + "/users?action=edit&username=" + urlEncode(currentUser.getUsername()) +
                        "&error=" + urlEncode("Access denied: You can only edit your own profile."));
                return;
            }
            username = currentUser.getUsername();
        }

        User user = userService.findById(username);
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/users?action=list&error=" + urlEncode("User not found"));
            return;
        }
        request.setAttribute("user", user);
        request.setAttribute("formMode", "edit");
        request.getRequestDispatcher("/users/user-form.jsp").forward(request, response);
    }

    private void showUserProfile(HttpServletRequest request, HttpServletResponse response, User currentUser) 
            throws ServletException, IOException {
        String username = request.getParameter("username");
        if (!currentUser.isStaff()) {
            if (username != null && !username.equalsIgnoreCase(currentUser.getUsername())) {
                response.sendRedirect(request.getContextPath() + "/users?action=view&username=" + urlEncode(currentUser.getUsername()) +
                        "&error=" + urlEncode("Access denied: You can only view your own profile."));
                return;
            }
            username = currentUser.getUsername();
        } else if (username == null || username.trim().isEmpty()) {
            username = currentUser.getUsername();
        }

        User user = userService.findById(username);
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/dashboard?error=" + urlEncode("User not found"));
            return;
        }
        request.setAttribute("profileUser", user);
        request.getRequestDispatcher("/users/user-profile.jsp").forward(request, response);
    }

    private void handleRegisterUser(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        String username = request.getParameter("username");
        String password = request.getParameter("password");
        String fullName = request.getParameter("fullName");
        String email = request.getParameter("email");
        String phoneNumber = request.getParameter("phoneNumber");
        String address = request.getParameter("address");
        String role = request.getParameter("role");
        String extraData = request.getParameter("extraData");

        // Server-side validation
        if (!ValidationUtil.isValidUsername(username)) {
            forwardWithError(request, response, "Invalid username. Must be 3-20 alphanumeric characters.");
            return;
        }
        if (password == null || password.trim().length() < 4) {
            forwardWithError(request, response, "Password must be at least 4 characters long.");
            return;
        }
        if (!ValidationUtil.isValidEmail(email)) {
            forwardWithError(request, response, "Please enter a valid email address.");
            return;
        }
        if (!ValidationUtil.isValidPhoneNumber(phoneNumber)) {
            forwardWithError(request, response, "Please enter a valid phone number.");
            return;
        }

        if (userService.findById(username) != null) {
            forwardWithError(request, response, "Username '" + username + "' is already taken. Please choose another.");
            return;
        }

        String id = userService.generateNextUserId();
        User newUser;
        if ("ADMIN".equalsIgnoreCase(role)) {
            newUser = new AdminUser(id, username, password, fullName, email, phoneNumber, address, "ACTIVE", 500, extraData);
        } else if ("GUEST".equalsIgnoreCase(role)) {
            newUser = new GuestUser(id, username, password, fullName, email, phoneNumber, address, "ACTIVE", 100, extraData);
        } else {
            newUser = new User(id, username, password, fullName, email, phoneNumber, address, role, "ACTIVE", 100, extraData);
        }

        boolean saved = userService.save(newUser);
        if (saved) {
            response.sendRedirect(request.getContextPath() + "/users?action=list&success=" + 
                    urlEncode("User '" + username + "' created successfully!"));
        } else {
            forwardWithError(request, response, "Failed to persist user to storage.");
        }
    }

    private void handleUpdateUser(HttpServletRequest request, HttpServletResponse response, User currentUser) 
            throws ServletException, IOException {
        String username = request.getParameter("username");
        String returnTo = request.getParameter("returnTo");
        if (!currentUser.isStaff() || username == null || username.trim().isEmpty()) {
            username = currentUser.getUsername();
        }
        username = username.trim();

        User existing = userService.findById(username);
        if (existing == null) {
            response.sendRedirect(request.getContextPath() + "/dashboard?error=" + urlEncode("User not found for update"));
            return;
        }

        String fullName = request.getParameter("fullName");
        String email = request.getParameter("email");
        String phoneNumber = request.getParameter("phoneNumber");
        String address = request.getParameter("address");
        String role = request.getParameter("role");
        String status = request.getParameter("status");
        String extraData = request.getParameter("extraData");
        String newPassword = request.getParameter("password");

        String errorRedirectBase = "profile".equalsIgnoreCase(returnTo)
                ? request.getContextPath() + "/users?action=view&username=" + urlEncode(username)
                : request.getContextPath() + "/users?action=edit&username=" + urlEncode(username);

        if (fullName == null || fullName.trim().length() < 2) {
            response.sendRedirect(errorRedirectBase + "&error=" + urlEncode("Full name must be at least 2 characters."));
            return;
        }
        if (email == null || !ValidationUtil.isValidEmail(email)) {
            response.sendRedirect(errorRedirectBase + "&error=" + urlEncode("Please enter a valid email address."));
            return;
        }
        if (phoneNumber == null || !ValidationUtil.isValidPhoneNumber(phoneNumber)) {
            response.sendRedirect(errorRedirectBase + "&error=" + urlEncode("Please enter a valid phone number (7-25 digits/characters)."));
            return;
        }
        if (newPassword != null && !newPassword.trim().isEmpty() && newPassword.trim().length() < 4) {
            response.sendRedirect(errorRedirectBase + "&error=" + urlEncode("New password must be at least 4 characters long."));
            return;
        }

        String targetRole = (currentUser.isStaff() && role != null && !role.trim().isEmpty())
                ? role.trim().toUpperCase() : existing.getRole();
        String targetStatus = (currentUser.isStaff() && status != null && !status.trim().isEmpty())
                ? status.trim().toUpperCase() : existing.getStatus();
        String targetPassword = (newPassword != null && !newPassword.trim().isEmpty())
                ? newPassword.trim() : existing.getPassword();
        String targetAddress = (address != null) ? address.trim() : existing.getAddress();
        String targetExtra = (extraData != null) ? extraData.trim() : existing.getExtraData();

        // Construct appropriate polymorphic subclass matching targetRole
        User updatedObj;
        if ("ADMIN".equalsIgnoreCase(targetRole)) {
            updatedObj = new AdminUser(existing.getId(), existing.getUsername(), targetPassword,
                    fullName.trim(), email.trim(), phoneNumber.trim(), targetAddress,
                    targetStatus, existing.getLoyaltyPoints(), targetExtra);
        } else if ("GUEST".equalsIgnoreCase(targetRole)) {
            updatedObj = new GuestUser(existing.getId(), existing.getUsername(), targetPassword,
                    fullName.trim(), email.trim(), phoneNumber.trim(), targetAddress,
                    targetStatus, existing.getLoyaltyPoints(), targetExtra);
        } else {
            updatedObj = new User(existing.getId(), existing.getUsername(), targetPassword,
                    fullName.trim(), email.trim(), phoneNumber.trim(), targetAddress,
                    targetRole, targetStatus, existing.getLoyaltyPoints(), targetExtra);
        }

        boolean updated = userService.update(updatedObj);
        if (updated) {
            // Refresh session immediately if the user updated their own account
            if (updatedObj.getUsername().equalsIgnoreCase(currentUser.getUsername())) {
                User refreshed = userService.findById(updatedObj.getUsername());
                request.getSession().setAttribute("currentUser", refreshed != null ? refreshed : updatedObj);
            }

            if (currentUser.isStaff() && !"profile".equalsIgnoreCase(returnTo)) {
                response.sendRedirect(request.getContextPath() + "/users?action=list&success=" + 
                        urlEncode("User '" + username + "' updated successfully!"));
            } else {
                response.sendRedirect(request.getContextPath() + "/users?action=view&username=" + urlEncode(username) + "&success=" + 
                        urlEncode("Profile details updated successfully!"));
            }
        } else {
            response.sendRedirect(errorRedirectBase + "&error=" + urlEncode("Failed to save profile changes."));
        }
    }

    private void handleDeleteUser(HttpServletRequest request, HttpServletResponse response, User currentUser) 
            throws IOException {
        String username = request.getParameter("username");
        if ("admin".equalsIgnoreCase(username)) {
            response.sendRedirect(request.getContextPath() + "/users?action=list&error=" + 
                    urlEncode("Security restriction: Primary administrator cannot be deleted."));
            return;
        }
        if (currentUser.getUsername().equalsIgnoreCase(username)) {
            response.sendRedirect(request.getContextPath() + "/users?action=list&error=" + 
                    urlEncode("Cannot delete your currently logged-in account."));
            return;
        }

        boolean deleted = userService.delete(username);
        if (deleted) {
            response.sendRedirect(request.getContextPath() + "/users?action=list&success=" + 
                    urlEncode("User '" + username + "' deleted successfully."));
        } else {
            response.sendRedirect(request.getContextPath() + "/users?action=list&error=" + 
                    urlEncode("Failed to delete user."));
        }
    }

    private void forwardWithError(HttpServletRequest request, HttpServletResponse response, String errorMsg) 
            throws ServletException, IOException {
        request.setAttribute("errorMessage", errorMsg);
        request.setAttribute("formMode", "create");
        request.getRequestDispatcher("/users/user-form.jsp").forward(request, response);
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
