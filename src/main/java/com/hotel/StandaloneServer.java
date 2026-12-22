package com.hotel;

import com.hotel.model.*;
import com.hotel.service.*;
import com.hotel.util.ValidationUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Lightweight Embedded Server Runner.
 * Mirrors the full Servlet + JSP application with Main Guest Page, Client & Admin Login/Register,
 * Role Badges (CLIENT / ADMIN), Profile Editing, File Persistence, and Real-Time MySQL Sync.
 */
public class StandaloneServer {

    private static final int PORT = 8080;
    private static final String SESSION_COOKIE = "HOTEL_SID";
    private static final Map<String, String> SESSIONS = new ConcurrentHashMap<>();

    private static UserService userService;
    private static RoomService roomService;
    private static ReservationService reservationService;
    private static DashboardStatsService statsService;

    public static void main(String[] args) {
        try {
            userService = UserService.getInstance();
            roomService = RoomService.getInstance();
            reservationService = ReservationService.getInstance();
            statsService = new DashboardStatsService();

            HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
            System.out.println("==================================================================");
            System.out.println("  Grand Horizon Luxury Resort - Hotel Room Reservation Server");
            System.out.println("==================================================================");

            server.createContext("/", new RootHandler());
            server.createContext("/auth", new AuthHandler());
            server.createContext("/dashboard", new DashboardHandler());
            server.createContext("/users", new UsersHandler());
            server.createContext("/rooms", new RoomsHandler());
            server.createContext("/reservations", new ReservationsHandler());
            server.createContext("/css/", new StaticFileHandler());
            server.createContext("/js/", new StaticFileHandler());

            server.setExecutor(null);
            server.start();

            System.out.println(">>> Server is LIVE and RUNNING at:");
            System.out.println("    http://localhost:" + PORT + "/");
            System.out.println("==================================================================");
            System.out.println("Press Ctrl+C to stop the server.");

        } catch (IOException e) {
            System.err.println("[ERROR] Failed to start embedded server on port " + PORT + ": " + e.getMessage());
        }
    }

    // --- Session & HTTP Helpers ---

    private static String getSessionId(HttpExchange exchange) {
        List<String> cookies = exchange.getRequestHeaders().get("Cookie");
        if (cookies == null) return null;
        for (String header : cookies) {
            for (String p : header.split(";")) {
                String[] kv = p.trim().split("=", 2);
                if (kv.length == 2 && SESSION_COOKIE.equals(kv[0].trim())) {
                    return kv[1].trim();
                }
            }
        }
        return null;
    }

    private static User getLoggedInUser(HttpExchange exchange) {
        String sid = getSessionId(exchange);
        if (sid == null) return null;
        String username = SESSIONS.get(sid);
        if (username == null) return null;
        return userService.findById(username);
    }

    private static void setLoggedInUser(HttpExchange exchange, User user) {
        String sid = UUID.randomUUID().toString();
        SESSIONS.put(sid, user.getUsername());
        exchange.getResponseHeaders().add("Set-Cookie", SESSION_COOKIE + "=" + sid + "; Path=/; HttpOnly");
    }

    private static void clearSession(HttpExchange exchange) {
        String sid = getSessionId(exchange);
        if (sid != null) SESSIONS.remove(sid);
        exchange.getResponseHeaders().add("Set-Cookie", SESSION_COOKIE + "=; Path=/; Max-Age=0");
    }

    private static String roleDisplay(User u) {
        if (u == null) return "";
        return u.isAdmin() ? "ADMIN" : (u.isStaff() ? "STAFF" : "CLIENT");
    }

    private static String roleBadgeClass(User u) {
        if (u == null) return "bg-secondary";
        return u.isAdmin() ? "bg-danger" : (u.isStaff() ? "bg-primary" : "bg-success");
    }

    private static Map<String, String> parseQueryParams(String query) {
        Map<String, String> params = new HashMap<>();
        if (query == null || query.isEmpty()) return params;
        for (String pair : query.split("&")) {
            int idx = pair.indexOf("=");
            try {
                if (idx > 0) {
                    params.put(URLDecoder.decode(pair.substring(0, idx), "UTF-8"),
                               URLDecoder.decode(pair.substring(idx + 1), "UTF-8"));
                } else {
                    params.put(URLDecoder.decode(pair, "UTF-8"), "");
                }
            } catch (Exception ignored) {}
        }
        return params;
    }

    private static Map<String, String> parseFormData(HttpExchange exchange) throws IOException {
        InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8);
        BufferedReader br = new BufferedReader(isr);
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) {
            sb.append(line);
        }
        return parseQueryParams(sb.toString());
    }

    private static String urlEncode(String val) {
        if (val == null) return "";
        try {
            return URLEncoder.encode(val, "UTF-8");
        } catch (Exception e) {
            return val;
        }
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static void sendHtml(HttpExchange exchange, int statusCode, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendRedirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().set("Location", location);
        exchange.sendResponseHeaders(302, -1);
    }

    private static String getBaseLayout(String title, String activeNav, User currentUser, String bodyContent, String successMsg, String errorMsg) {
        return getBaseLayout(title, activeNav, currentUser, bodyContent, successMsg, errorMsg, true);
    }

    private static String getBaseLayout(String title, String activeNav, User currentUser, String bodyContent, String successMsg, String errorMsg, boolean wrapContainer) {
        boolean isStaff = (currentUser != null && currentUser.isStaff());
        String rDisp = roleDisplay(currentUser);
        String rBadge = roleBadgeClass(currentUser);

        StringBuilder nav = new StringBuilder();
        nav.append("<!DOCTYPE html><html lang='en'><head><meta charset='UTF-8'><meta name='viewport' content='width=device-width, initial-scale=1.0'>")
           .append("<title>").append(esc(title)).append(" | Grand Horizon Hotel</title>")
           .append("<link href='https://fonts.googleapis.com/css2?family=Inter:wght@300;400;500;600;700&family=Playfair+Display:wght@500;600;700&display=swap' rel='stylesheet'>")
           .append("<link href='https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/css/bootstrap.min.css' rel='stylesheet'>")
           .append("<link rel='stylesheet' href='https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css'>")
           .append("<link rel='stylesheet' href='/css/style.css?v=20261216'>")
           .append("</head><body>");

        if (currentUser != null || !"auth".equals(activeNav)) {
            nav.append("<nav class='navbar navbar-expand-lg navbar-dark hotel-navbar sticky-top no-print'>")
               .append("<div class='container-fluid px-lg-5'>")
               .append("<a class='navbar-brand d-flex align-items-center' href='/'>")
               .append("<i class='bi bi-buildings-fill text-gold me-2 fs-4'></i>")
               .append("<span>Grand Horizon <span class='text-gold fw-normal fs-6 d-none d-sm-inline'>Luxury Resort</span></span></a>")
               .append("<button class='navbar-toggler border-0' type='button' data-bs-toggle='collapse' data-bs-target='#hotelNav'><span class='navbar-toggler-icon'></span></button>")
               .append("<div class='collapse navbar-collapse' id='hotelNav'>");

            if (currentUser != null) {
                nav.append("<ul class='navbar-nav me-auto mb-2 mb-lg-0 ms-lg-4'>")
                   .append("<li class='nav-item'><a class='nav-link ").append("home".equals(activeNav) ? "active" : "").append("' href='/'><i class='bi bi-house-door-fill me-1'></i> Home</a></li>")
                   .append("<li class='nav-item'><a class='nav-link ").append("dashboard".equals(activeNav) ? "active" : "").append("' href='/dashboard'><i class='bi bi-speedometer2 me-1'></i> ").append(isStaff ? "Admin Dashboard" : "Client Dashboard").append("</a></li>")
                   .append("<li class='nav-item'><a class='nav-link ").append("rooms".equals(activeNav) ? "active" : "").append("' href='/rooms'><i class='bi bi-door-open-fill me-1'></i> ").append(isStaff ? "Rooms" : "Browse Rooms").append("</a></li>")
                   .append("<li class='nav-item'><a class='nav-link ").append("reservations".equals(activeNav) ? "active" : "").append("' href='/reservations'><i class='bi bi-calendar-check-fill me-1'></i> ").append(isStaff ? "Reservations" : "My Bookings").append("</a></li>");
                if (isStaff) {
                    nav.append("<li class='nav-item'><a class='nav-link ").append("users".equals(activeNav) ? "active" : "").append("' href='/users'><i class='bi bi-people-fill me-1'></i> Users</a></li>");
                } else {
                    nav.append("<li class='nav-item'><a class='nav-link ").append("users".equals(activeNav) ? "active" : "").append("' href='/users?action=view&username=").append(urlEncode(currentUser.getUsername())).append("'><i class='bi bi-person-circle me-1'></i> My Profile</a></li>");
                }
                nav.append("</ul>")
                   .append("<div class='d-flex flex-column flex-lg-row align-items-stretch align-items-lg-center gap-2 gap-lg-3 mt-2 mt-lg-0'>")
                   .append("<div class='dropdown'>")
                   .append("<button class='btn btn-sm btn-outline-light dropdown-toggle d-flex align-items-center justify-content-between w-100' type='button' data-bs-toggle='dropdown'>")
                   .append("<span><i class='bi ").append(isStaff ? "bi-shield-check text-gold" : "bi-person-badge text-gold").append(" me-1'></i>")
                   .append(esc(currentUser.getFullName())).append(" <span class='badge ").append(rBadge).append(" ms-1'>").append(rDisp).append("</span></span>")
                   .append("</button><ul class='dropdown-menu dropdown-menu-end shadow'>")
                   .append("<li><div class='dropdown-header'><div class='fw-bold text-dark'>").append(esc(currentUser.getFullName())).append("</div><div class='small text-muted'>@").append(esc(currentUser.getUsername())).append(" &bull; Account Type: <strong class='text-dark'>").append(rDisp).append("</strong></div></div></li>")
                   .append("<li><hr class='dropdown-divider'></li>")
                   .append("<li><a class='dropdown-item' href='/users?action=view&username=").append(urlEncode(currentUser.getUsername())).append("'><i class='bi bi-person-lines-fill me-2'></i> My Profile</a></li>")
                   .append("<li><a class='dropdown-item' href='/users?action=edit&username=").append(urlEncode(currentUser.getUsername())).append("'><i class='bi bi-pencil-square me-2'></i> Edit Profile Details</a></li>")
                   .append("<li><hr class='dropdown-divider'></li>")
                   .append("<li><a class='dropdown-item small' href='/auth?action=switch&user=john_doe'><span class='badge bg-success me-2'>CLIENT</span> Kasun Perera</a></li>")
                   .append("<li><a class='dropdown-item small' href='/auth?action=switch&user=admin'><span class='badge bg-danger me-2'>ADMIN</span> Nihal Jayasinghe</a></li>")
                   .append("<li><hr class='dropdown-divider'></li>")
                   .append("<li><a class='dropdown-item text-danger fw-semibold' href='/auth?action=logout'><i class='bi bi-box-arrow-right me-2'></i> Sign Out</a></li>")
                   .append("</ul></div>")
                   .append("<a href='/reservations?action=new' class='btn btn-gold btn-sm d-flex align-items-center justify-content-center'><i class='bi bi-plus-circle me-1'></i> Book Room</a>")
                   .append("</div>");
            } else {
                nav.append("<ul class='navbar-nav me-auto mb-2 mb-lg-0 ms-lg-4'>")
                   .append("<li class='nav-item'><a class='nav-link ").append("home".equals(activeNav) ? "active" : "").append("' href='/'><i class='bi bi-house-door-fill me-1'></i> Home</a></li>")
                   .append("<li class='nav-item'><a class='nav-link ").append("rooms".equals(activeNav) ? "active" : "").append("' href='/rooms'><i class='bi bi-door-open-fill me-1'></i> Rooms &amp; Suites</a></li>")
                   .append("</ul>")
                   .append("<div class='d-flex flex-column flex-lg-row gap-2 mt-2 mt-lg-0'>")
                   .append("<a href='/auth?action=login' class='btn btn-outline-light btn-sm'><i class='bi bi-box-arrow-in-right me-1'></i> Sign In</a>")
                   .append("<a href='/auth?action=register' class='btn btn-gold btn-sm'><i class='bi bi-person-plus-fill me-1'></i> Register Free</a>")
                   .append("</div>");
            }
            nav.append("</div></div></nav>");
        }

        StringBuilder alerts = new StringBuilder();
        if (successMsg != null && !successMsg.trim().isEmpty()) {
            alerts.append("<div class='alert alert-success alert-dismissible fade show shadow-sm'><i class='bi bi-check-circle-fill me-2'></i><strong>Success:</strong> ")
                  .append(esc(successMsg)).append("<button type='button' class='btn-close' data-bs-dismiss='alert'></button></div>");
        }
        if (errorMsg != null && !errorMsg.trim().isEmpty()) {
            alerts.append("<div class='alert alert-danger alert-dismissible fade show shadow-sm'><i class='bi bi-exclamation-triangle-fill me-2'></i><strong>Error:</strong> ")
                  .append(esc(errorMsg)).append("<button type='button' class='btn-close' data-bs-dismiss='alert'></button></div>");
        }

        if (wrapContainer) {
            nav.append("<main class='py-4'><div class='container-fluid px-lg-5'>")
               .append(alerts)
               .append(bodyContent)
               .append("</div></main>");
        } else {
            nav.append(bodyContent);
            if (alerts.length() > 0) {
                nav.append("<div class='container mt-3'>").append(alerts).append("</div>");
            }
        }

        nav.append("<footer class='hotel-footer mt-auto no-print'><div class='container-fluid px-lg-5 text-center'>")
           .append("<p class='text-secondary small mb-1'>Grand Horizon Luxury Resort &bull; Colombo 03, Sri Lanka &bull; Tel: +94 (11) 234-5678</p>")
           .append("<div class='small text-secondary'>&copy; 2026 Grand Horizon Luxury Resort. All rights reserved.</div>")
           .append("</div></footer>")
           .append("<div class='modal fade' id='confirmActionModal' tabindex='-1'><div class='modal-dialog modal-dialog-centered'><div class='modal-content border-0 shadow-lg'>")
           .append("<div class='modal-header bg-light'><h5 class='modal-title fw-bold'><i class='bi bi-exclamation-triangle-fill text-warning me-2'></i>Confirm Action</h5><button type='button' class='btn-close' data-bs-dismiss='modal'></button></div>")
           .append("<div class='modal-body py-4'><p id='confirmActionMessage' class='mb-0 text-secondary'></p></div>")
           .append("<div class='modal-footer bg-light border-0'><button type='button' class='btn btn-outline-secondary btn-sm' data-bs-dismiss='modal'>Cancel</button><a href='#' id='confirmActionProceedBtn' class='btn btn-danger btn-sm fw-semibold'>Confirm &amp; Proceed</a></div>")
           .append("</div></div></div>")
           .append("<script src='https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/js/bootstrap.bundle.min.js'></script>")
           .append("<script>window.togglePassword=function(id,btn){var el=document.getElementById(id);if(!el)return;var h=el.type==='password';el.type=h?'text':'password';if(btn){var i=btn.querySelector('i');if(i)i.className=h?'bi bi-eye-slash':'bi bi-eye';}};</script>")
           .append("<script src='/js/app.js?v=20261216'></script>")
           .append("</body></html>");
        return nav.toString();
    }

    // --- HTTP Handlers ---

    static class RootHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            User currentUser = getLoggedInUser(exchange);
            boolean isLoggedIn = (currentUser != null);
            boolean isStaff = (isLoggedIn && currentUser.isStaff());
            String rDisp = roleDisplay(currentUser);
            List<Room> allRooms = roomService.findAll();
            List<Room> availRooms = roomService.getAvailableRooms();
            List<Room> showcase = allRooms.stream().limit(6).collect(Collectors.toList());

            StringBuilder sb = new StringBuilder();
            sb.append("<section class='py-5 text-white' style=\"background: linear-gradient(135deg, rgba(15,23,42,0.92), rgba(30,41,59,0.85)), url('https://images.unsplash.com/photo-1566073771259-6a8506099945?auto=format&fit=crop&w=1600&q=80') center/cover; border-bottom: 3px solid #c59b27;\">")
              .append("<div class='container py-4'><div class='row align-items-center g-4'><div class='col-lg-8'>")
              .append("<span class='badge bg-gold text-white px-3 py-2 mb-3'>COLOMBO 03 &bull; OCEANFRONT LUXURY RESORT</span>")
              .append("<h1 class='display-4 fw-bold text-white mb-3'>Experience Timeless Sri Lankan Coastal Luxury</h1>")
              .append("<p class='lead text-white-50 mb-4'>Reserve oceanfront suites, deluxe rooms, and executive stays with automatic loyalty discounts.</p>")
              .append("<div class='d-flex flex-wrap gap-3'>");
            if (isLoggedIn) {
                sb.append("<a href='/dashboard' class='btn btn-gold btn-lg px-4 fw-semibold'>Go to ").append(isStaff ? "Admin" : "Client").append(" Dashboard <span class='badge bg-dark ms-2'>").append(rDisp).append("</span></a>")
                  .append("<a href='/reservations?action=new' class='btn btn-outline-light btn-lg px-4'>Book a Room</a>");
            } else {
                sb.append("<a href='/rooms' class='btn btn-gold btn-lg px-4 fw-semibold'>Explore Rooms &amp; Suites</a>")
                  .append("<a href='/auth?action=login' class='btn btn-outline-light btn-lg px-4'>Sign In</a>")
                  .append("<a href='/auth?action=register' class='btn btn-light btn-lg px-4 text-dark fw-semibold'>Register Free</a>");
            }
            sb.append("</div></div><div class='col-lg-4'><div class='p-4 rounded-4 shadow-lg bg-white text-dark'>");
            if (isLoggedIn) {
                sb.append("<div class='d-flex justify-content-between align-items-center mb-3 pb-2 border-bottom'><span class='small fw-bold text-muted'>ACTIVE SESSION</span><span class='badge ").append(roleBadgeClass(currentUser)).append("'>").append(rDisp).append(" USER</span></div>")
                  .append("<h5 class='fw-bold mb-1'>").append(esc(currentUser.getFullName())).append("</h5>")
                  .append("<p class='small text-muted mb-3'>@").append(esc(currentUser.getUsername())).append("</p>")
                  .append("<div class='d-grid gap-2'><a href='/dashboard' class='btn btn-navy btn-sm'>Open Dashboard</a><a href='/users?action=view&username=").append(urlEncode(currentUser.getUsername())).append("' class='btn btn-outline-primary btn-sm'>My Profile</a><a href='/auth?action=logout' class='btn btn-outline-danger btn-sm'>Sign Out</a></div>");
            } else {
                sb.append("<h5 class='fw-bold mb-2'>Resort Availability</h5>")
                  .append("<div class='d-flex justify-content-between py-2 border-bottom'><span class='text-muted'>Available Now</span><strong class='text-success'>").append(availRooms.size()).append(" Rooms</strong></div>")
                  .append("<div class='d-flex justify-content-between py-2 border-bottom mb-3'><span class='text-muted'>Rates From</span><strong class='text-gold'>Rs. 18,500</strong></div>")
                  .append("<div class='d-grid gap-2'><a href='/auth?action=login' class='btn btn-gold fw-semibold'>Client / Admin Login</a><a href='/auth?action=register' class='btn btn-outline-dark btn-sm'>Create New Guest Account</a></div>");
            }
            sb.append("</div></div></div></div></section>");

            sb.append("<main class='py-5'><div class='container'><div class='d-flex justify-content-between align-items-end mb-4'><div><span class='text-gold fw-bold small text-uppercase'>Accommodations</span><h2 class='mb-0'>Our Luxury Rooms &amp; Suites</h2></div><a href='/rooms' class='btn btn-outline-dark btn-sm'>View All Rooms</a></div>");
            sb.append("<div class='row g-4'>");
            for (Room r : showcase) {
                String img = "https://images.unsplash.com/photo-1590490360182-c33d57733427?auto=format&fit=crop&w=700&q=80";
                if (r instanceof DeluxeRoom) img = "https://images.unsplash.com/photo-1582719478250-c89cae4dc85b?auto=format&fit=crop&w=700&q=80";
                else if (r instanceof SuiteRoom) img = "https://images.unsplash.com/photo-1631049307264-da0ec9d70304?auto=format&fit=crop&w=700&q=80";
                sb.append("<div class='col-md-6 col-lg-4'><div class='hotel-card h-100 d-flex flex-column'><div class='room-card-image' style=\"background-image:url('").append(img).append("');\"><span class='badge ").append(r.getCategoryBadgeColor()).append(" position-absolute top-0 start-0 m-3'>").append(esc(r.getRoomType().getDisplayName())).append("</span><div class='room-price-tag'>Rs. ").append(String.format("%,.2f", r.getBasePricePerNight())).append(" / night</div></div>")
                  .append("<div class='card-body p-3 d-flex flex-column flex-grow-1'><div class='d-flex justify-content-between mb-2'><h5 class='fw-bold mb-0'>Room #").append(esc(r.getRoomNumber())).append("</h5><span class='badge ").append(r.isAvailable() ? "bg-success-subtle text-success" : "bg-danger-subtle text-danger").append("'>").append(r.isAvailable() ? "Available" : "Booked").append("</span></div>")
                  .append("<p class='small text-muted flex-grow-1'>").append(esc(r.getDescription())).append("</p>")
                  .append("<div class='d-flex gap-2 pt-2 border-top'><a href='/rooms?action=view&roomNumber=").append(urlEncode(r.getRoomNumber())).append("' class='btn btn-outline-secondary btn-sm flex-grow-1'>Details</a>");
                if (r.isAvailable()) {
                    sb.append("<a href='").append(isLoggedIn ? "/reservations?action=new&roomNumber=" + urlEncode(r.getRoomNumber()) : "/auth?action=login").append("' class='btn btn-gold btn-sm flex-grow-1'>Book Now</a>");
                }
                sb.append("</div></div></div></div>");
            }
            sb.append("</div></div></main>");
            sendHtml(exchange, 200, getBaseLayout("Welcome to Grand Horizon Luxury Resort", "home", currentUser, sb.toString(), null, null, false));
        }
    }

    static class AuthHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            Map<String, String> query = parseQueryParams(exchange.getRequestURI().getQuery());
            String action = query.getOrDefault("action", "login");

            if ("POST".equalsIgnoreCase(method)) {
                Map<String, String> form = parseFormData(exchange);
                String postAction = form.getOrDefault("action", "login");
                if ("register".equalsIgnoreCase(postAction)) {
                    String username = form.getOrDefault("username", "").trim();
                    String password = form.getOrDefault("password", "");
                    String confirm = form.getOrDefault("confirmPassword", "");
                    String fullName = form.getOrDefault("fullName", "").trim();
                    String email = form.getOrDefault("email", "").trim();
                    String phone = form.getOrDefault("phoneNumber", "").trim();
                    String address = form.getOrDefault("address", "Colombo, Sri Lanka").trim();
                    String role = form.getOrDefault("role", "GUEST").trim().toUpperCase();
                    String extra = form.getOrDefault("extraData", "").trim();

                    if (fullName.length() < 2 || !ValidationUtil.isValidUsername(username)) {
                        sendRedirect(exchange, "/auth?action=register&error=" + urlEncode("Invalid name or username (3-20 alphanumeric chars)."));
                        return;
                    }
                    if (password.length() < 4 || !password.equals(confirm)) {
                        sendRedirect(exchange, "/auth?action=register&error=" + urlEncode("Passwords must match and be at least 4 characters."));
                        return;
                    }
                    if (!ValidationUtil.isValidEmail(email) || !ValidationUtil.isValidPhoneNumber(phone)) {
                        sendRedirect(exchange, "/auth?action=register&error=" + urlEncode("Please enter a valid email and phone number."));
                        return;
                    }
                    if (userService.findById(username) != null) {
                        sendRedirect(exchange, "/auth?action=register&error=" + urlEncode("Username already taken."));
                        return;
                    }

                    String id = userService.generateNextUserId();
                    if (extra.isEmpty()) extra = "ADMIN".equals(role) ? "Management" : "NIC-PENDING";
                    User newUser = "ADMIN".equals(role)
                            ? new AdminUser(id, username, password, fullName, email, phone, address, "ACTIVE", 500, extra)
                            : ("STAFF".equals(role)
                                ? new User(id, username, password, fullName, email, phone, address, "STAFF", "ACTIVE", 200, extra)
                                : new GuestUser(id, username, password, fullName, email, phone, address, "ACTIVE", 100, extra));
                    userService.save(newUser);
                    setLoggedInUser(exchange, newUser);
                    sendRedirect(exchange, "/dashboard?success=" + urlEncode("Account created! Signed in as " + roleDisplay(newUser) + " (" + newUser.getFullName() + ")."));
                    return;
                } else {
                    String username = form.getOrDefault("username", "").trim();
                    String password = form.getOrDefault("password", "");
                    String portal = form.getOrDefault("portal", "client");
                    User user = userService.authenticate(username, password);
                    if (user == null) {
                        sendRedirect(exchange, "/auth?action=login&portal=" + portal + "&error=" + urlEncode("Invalid credentials or inactive account."));
                        return;
                    }
                    if ("admin".equalsIgnoreCase(portal) && !user.isStaff()) {
                        sendRedirect(exchange, "/auth?action=login&portal=client&error=" + urlEncode("Client account cannot access Admin tab. Use Client Portal."));
                        return;
                    }
                    setLoggedInUser(exchange, user);
                    sendRedirect(exchange, "/dashboard?success=" + urlEncode("Welcome back, " + user.getFullName() + "! Signed in as " + roleDisplay(user) + "."));
                    return;
                }
            }

            if ("logout".equalsIgnoreCase(action)) {
                clearSession(exchange);
                sendRedirect(exchange, "/auth?action=login&success=" + urlEncode("Signed out successfully."));
                return;
            }
            if ("switch".equalsIgnoreCase(action)) {
                User u = userService.findById(query.get("user"));
                if (u != null) setLoggedInUser(exchange, u);
                sendRedirect(exchange, "/dashboard");
                return;
            }
            if ("register".equalsIgnoreCase(action)) {
                StringBuilder sb = new StringBuilder();
                sb.append("<div class='container py-3' style='max-width:650px;'>")
                  .append("<div class='text-center mb-4'><h2 class='hotel-brand'>Create Your Account</h2><p class='text-muted small'>Grand Horizon Luxury Resort &bull; Client &amp; Administration Registration</p></div>")
                  .append("<div class='hotel-card p-4 shadow-lg'>")
                  .append("<ul class='nav nav-pills nav-fill bg-light p-1 rounded-3 mb-4'>")
                  .append("<li class='nav-item'><button type='button' id='regClientTab' class='nav-link fw-semibold active bg-navy text-white' onclick=\"switchReg('GUEST')\">Client / Guest Account</button></li>")
                  .append("<li class='nav-item'><button type='button' id='regAdminTab' class='nav-link fw-semibold text-dark' onclick=\"switchReg('ADMIN')\">Admin / Staff Account</button></li>")
                  .append("</ul>")
                  .append("<form method='post' action='/auth'><input type='hidden' name='action' value='register'>")
                  .append("<div class='row g-3'>")
                  .append("<div class='col-md-6'><label class='form-label fw-semibold'>Full Legal Name *</label><input type='text' name='fullName' class='form-control' required></div>")
                  .append("<div class='col-md-6'><label class='form-label fw-semibold'>Username *</label><input type='text' name='username' class='form-control' pattern='^[a-zA-Z0-9_]{3,20}$' required></div>")
                  .append("<div class='col-md-6'><label class='form-label fw-semibold'>Email Address *</label><input type='email' name='email' class='form-control' required></div>")
                  .append("<div class='col-md-6'><label class='form-label fw-semibold'>Phone Number *</label><input type='tel' name='phoneNumber' class='form-control' required></div>")
                  .append("<div class='col-md-6' id='regRoleBox' style='display:none;'><label class='form-label fw-semibold'>Role *</label><select name='role' id='regRoleSel' class='form-select'><option value='GUEST' selected>Client / Guest</option><option value='STAFF'>Hotel Staff</option><option value='ADMIN'>Administrator</option></select></div>")
                  .append("<div class='col-md-12' id='regExtraBox'><label class='form-label fw-semibold' id='regExtraLbl'>NIC or Passport Number</label><input type='text' name='extraData' class='form-control'></div>")
                  .append("<div class='col-12'><label class='form-label fw-semibold'>Address</label><input type='text' name='address' class='form-control'></div>")
                  .append("<div class='col-md-6'><label class='form-label fw-semibold'>Password *</label><div class='input-group'><input type='password' id='rPass' name='password' class='form-control' minlength='4' required><button class='btn btn-outline-secondary' type='button' onclick=\"togglePassword('rPass',this)\"><i class='bi bi-eye'></i></button></div></div>")
                  .append("<div class='col-md-6'><label class='form-label fw-semibold'>Confirm Password *</label><div class='input-group'><input type='password' id='rPass2' name='confirmPassword' class='form-control' minlength='4' required><button class='btn btn-outline-secondary' type='button' onclick=\"togglePassword('rPass2',this)\"><i class='bi bi-eye'></i></button></div></div>")
                  .append("</div><button type='submit' class='btn btn-gold w-100 py-2 mt-4 fw-semibold'>Complete Registration &amp; Enter Portal</button></form>")
                  .append("<div class='text-center mt-3 pt-2 border-top small'>Already have an account? <a href='/auth?action=login' class='fw-semibold'>Sign In</a></div>")
                  .append("</div></div>")
                  .append("<script>function switchReg(r){var ct=document.getElementById('regClientTab'),at=document.getElementById('regAdminTab'),rb=document.getElementById('regRoleBox'),rs=document.getElementById('regRoleSel'),eb=document.getElementById('regExtraBox'),el=document.getElementById('regExtraLbl');if(r==='ADMIN'){at.className='nav-link fw-semibold active bg-navy text-white';ct.className='nav-link fw-semibold text-dark';rb.style.display='block';eb.className='col-md-6';rs.value='ADMIN';el.textContent='Department / Division';}else{ct.className='nav-link fw-semibold active bg-navy text-white';at.className='nav-link fw-semibold text-dark';rb.style.display='none';eb.className='col-md-12';rs.value='GUEST';el.textContent='NIC or Passport Number';}}</script>");
                sendHtml(exchange, 200, getBaseLayout("Register", "auth", null, sb.toString(), query.get("success"), query.get("error")));
                return;
            }

            // Login Page
            String portal = query.getOrDefault("portal", "client");
            boolean isAdminTab = "admin".equalsIgnoreCase(portal);
            StringBuilder sb = new StringBuilder();
            sb.append("<div class='container py-4' style='max-width:480px;'>")
              .append("<div class='text-center mb-4'><h2 class='hotel-brand'>Grand Horizon Luxury Resort</h2><p class='text-muted small'>Guest &amp; Management Portal</p></div>")
              .append("<div class='hotel-card p-4 shadow-lg'>")
              .append("<ul class='nav nav-pills nav-fill bg-light p-1 rounded-3 mb-4'>")
              .append("<li class='nav-item'><button type='button' id='cTab' class='nav-link fw-semibold ").append(!isAdminTab ? "active bg-navy text-white" : "text-dark").append("' onclick=\"swLog('client')\">Client / Guest</button></li>")
              .append("<li class='nav-item'><button type='button' id='aTab' class='nav-link fw-semibold ").append(isAdminTab ? "active bg-navy text-white" : "text-dark").append("' onclick=\"swLog('admin')\">Admin / Staff</button></li>")
              .append("</ul>")
              .append("<form method='post' action='/auth'><input type='hidden' name='action' value='login'><input type='hidden' name='portal' id='pInput' value='").append(esc(portal)).append("'>")
              .append("<div class='mb-3'><label class='form-label fw-semibold'>Username or Email</label><input type='text' name='username' class='form-control' required></div>")
              .append("<div class='mb-4'><label class='form-label fw-semibold'>Password</label><div class='input-group'><input type='password' id='lPass' name='password' class='form-control' required><button class='btn btn-outline-secondary' type='button' onclick=\"togglePassword('lPass',this)\"><i class='bi bi-eye'></i></button></div></div>")
              .append("<button type='submit' class='btn btn-gold w-100 py-2 fw-semibold'>Sign In</button></form>")
              .append("<div class='text-center mt-3 small'>Don't have an account? <a href='/auth?action=register' class='fw-semibold'>Create New Account</a></div>")
              .append("<div class='text-center mt-2 small'><a href='/' class='text-muted text-decoration-none'><i class='bi bi-house-door me-1'></i> Back to Main Guest Page</a></div>")
              .append("<hr class='my-3'><div class='row g-2'>")
              .append("<div class='col-4'><a href='/auth?action=switch&user=john_doe' class='btn btn-outline-success btn-sm w-100'>Client Demo</a></div>")
              .append("<div class='col-4'><a href='/auth?action=switch&user=staff_frontdesk' class='btn btn-outline-primary btn-sm w-100'>Staff Demo</a></div>")
              .append("<div class='col-4'><a href='/auth?action=switch&user=admin' class='btn btn-outline-danger btn-sm w-100'>Admin Demo</a></div>")
              .append("</div></div></div>")
              .append("<script>function swLog(p){document.getElementById('pInput').value=p;document.getElementById('cTab').className='nav-link fw-semibold '+(p==='client'?'active bg-navy text-white':'text-dark');document.getElementById('aTab').className='nav-link fw-semibold '+(p==='admin'?'active bg-navy text-white':'text-dark');}</script>");
            sendHtml(exchange, 200, getBaseLayout("Sign In", "auth", null, sb.toString(), query.get("success"), query.get("error")));
        }
    }

    static class DashboardHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            User currentUser = getLoggedInUser(exchange);
            if (currentUser == null) {
                sendRedirect(exchange, "/auth?action=login");
                return;
            }
            Map<String, String> query = parseQueryParams(exchange.getRequestURI().getQuery());
            boolean isStaff = currentUser.isStaff();
            String rDisp = roleDisplay(currentUser);
            StringBuilder sb = new StringBuilder();

            if (isStaff) {
                Map<String, Object> metrics = statsService.getSystemMetrics();
                List<Reservation> recent = reservationService.findAll();
                Collections.reverse(recent);
                recent = recent.stream().limit(5).collect(Collectors.toList());

                sb.append("<div class='d-flex flex-wrap justify-content-between align-items-center mb-4 pb-3 border-bottom gap-2'>")
                  .append("<div><span class='badge ").append(roleBadgeClass(currentUser)).append(" text-white mb-2 px-3 py-1'>").append(rDisp).append(" USER &bull; Management Portal</span><h1 class='mb-1'>Resort Operations Dashboard</h1><p class='text-muted small mb-0'>Signed in as <strong>").append(esc(currentUser.getFullName())).append("</strong> (").append(rDisp).append(")</p></div>")
                  .append("<div class='d-flex flex-wrap gap-2'><a href='/reservations?action=new' class='btn btn-gold'>New Booking</a><a href='/rooms?action=new' class='btn btn-navy'>Add Room</a><a href='/users?action=new' class='btn btn-outline-primary'>Add User</a></div></div>");

                sb.append("<div class='row g-3 mb-4'>")
                  .append("<div class='col-sm-6 col-xl-3'><div class='metric-card'><div class='metric-icon'><i class='bi bi-people-fill'></i></div><div><div class='metric-value'>").append(metrics.get("totalUsers")).append("</div><div class='metric-label'>Registered Accounts</div></div></div></div>")
                  .append("<div class='col-sm-6 col-xl-3'><div class='metric-card'><div class='metric-icon'><i class='bi bi-door-open-fill'></i></div><div><div class='metric-value'>").append(metrics.get("totalRooms")).append("</div><div class='metric-label'>Hotel Rooms</div></div></div></div>")
                  .append("<div class='col-sm-6 col-xl-3'><div class='metric-card'><div class='metric-icon'><i class='bi bi-calendar-check-fill'></i></div><div><div class='metric-value'>").append(metrics.get("totalReservations")).append("</div><div class='metric-label'>Total Bookings</div></div></div></div>")
                  .append("<div class='col-sm-6 col-xl-3'><div class='metric-card'><div class='metric-icon'><i class='bi bi-cash-stack'></i></div><div><div class='metric-value text-gold'>Rs. ").append(String.format("%,.2f", ((Number) metrics.get("totalRevenue")).doubleValue())).append("</div><div class='metric-label'>Projected Revenue</div></div></div></div>")
                  .append("</div>");

                sb.append("<div class='hotel-card mb-4'><div class='hotel-card-header d-flex justify-content-between align-items-center'><h5 class='mb-0 fw-bold'>Recent Guest Reservations</h5><a href='/reservations' class='btn btn-outline-secondary btn-sm'>Manage All</a></div><div class='table-responsive'><table class='table hotel-table'><thead><tr><th>ID</th><th>Guest</th><th>Room</th><th>Dates</th><th>Total</th><th>Status</th><th class='text-end'>Invoice</th></tr></thead><tbody>");
                for (Reservation r : recent) {
                    sb.append("<tr><td><strong>").append(esc(r.getReservationId())).append("</strong></td><td>@").append(esc(r.getGuestUsername())).append("</td><td>#").append(esc(r.getRoomNumber())).append("</td><td>").append(esc(r.getCheckInDate())).append(" &rarr; ").append(esc(r.getCheckOutDate())).append("</td><td class='text-gold fw-bold'>Rs. ").append(String.format("%,.2f", r.getTotalAmount())).append("</td><td><span class='badge ").append(r.getStatus().getBadgeClass()).append("'>").append(esc(r.getStatus().getLabel())).append("</span></td>")
                      .append("<td class='text-end'><a href='/reservations?action=invoice&id=").append(urlEncode(r.getReservationId())).append("' class='btn btn-sm btn-outline-secondary'><i class='bi bi-receipt'></i></a></td></tr>");
                }
                sb.append("</tbody></table></div></div>");
            } else {
                Map<String, Object> gm = statsService.getGuestMetrics(currentUser);
                List<Reservation> myRes = reservationService.getReservationsByGuest(currentUser.getUsername());
                Collections.reverse(myRes);
                myRes = myRes.stream().limit(5).collect(Collectors.toList());

                sb.append("<div class='d-flex flex-wrap justify-content-between align-items-center mb-4 pb-3 border-bottom gap-2'>")
                  .append("<div><span class='badge bg-success text-white me-1 mb-2 px-3 py-1'>CLIENT USER</span><span class='badge bg-gold-light text-dark fw-bold mb-2 px-3 py-1'>").append(gm.get("loyaltyTier")).append(" Tier</span><h1 class='mb-1'>Welcome back, ").append(esc(currentUser.getFullName())).append("!</h1><p class='text-muted small mb-0'>Signed in as <strong>Client (@").append(esc(currentUser.getUsername())).append(")</strong></p></div>")
                  .append("<div class='d-flex flex-wrap gap-2'><a href='/reservations?action=new' class='btn btn-gold'>Book a Room</a><a href='/users?action=view&username=").append(urlEncode(currentUser.getUsername())).append("' class='btn btn-outline-secondary'>My Profile</a></div></div>");

                sb.append("<div class='row g-3 mb-4'>")
                  .append("<div class='col-sm-6 col-xl-3'><div class='metric-card'><div class='metric-icon'><i class='bi bi-calendar2-check-fill'></i></div><div><div class='metric-value'>").append(gm.get("myTotalBookings")).append("</div><div class='metric-label'>My Total Bookings</div></div></div></div>")
                  .append("<div class='col-sm-6 col-xl-3'><div class='metric-card'><div class='metric-icon'><i class='bi bi-key-fill'></i></div><div><div class='metric-value'>").append(gm.get("myActiveStays")).append("</div><div class='metric-label'>Active Stays</div></div></div></div>")
                  .append("<div class='col-sm-6 col-xl-3'><div class='metric-card'><div class='metric-icon'><i class='bi bi-stars'></i></div><div><div class='metric-value'>").append(gm.get("loyaltyPoints")).append(" pts</div><div class='metric-label'>").append(gm.get("loyaltyTier")).append(" Tier (").append(gm.get("discountPercent")).append("% Off)</div></div></div></div>")
                  .append("<div class='col-sm-6 col-xl-3'><div class='metric-card'><div class='metric-icon'><i class='bi bi-wallet2'></i></div><div><div class='metric-value text-gold'>Rs. ").append(String.format("%,.2f", ((Number) gm.get("myTotalSpent")).doubleValue())).append("</div><div class='metric-label'>My Total Spend</div></div></div></div>")
                  .append("</div>");

                sb.append("<div class='hotel-card mb-4'><div class='hotel-card-header d-flex justify-content-between align-items-center'><h5 class='mb-0 fw-bold'>My Recent Bookings</h5><a href='/reservations' class='btn btn-outline-secondary btn-sm'>View All My Bookings</a></div><div class='table-responsive'><table class='table hotel-table'><thead><tr><th>Booking ID</th><th>Room</th><th>Dates</th><th>Total</th><th>Status</th><th class='text-end'>Invoice</th></tr></thead><tbody>");
                if (myRes.isEmpty()) {
                    sb.append("<tr><td colspan='6' class='text-center py-4 text-muted'>No reservations yet. <a href='/reservations?action=new'>Book a room now</a>.</td></tr>");
                } else {
                    for (Reservation r : myRes) {
                        sb.append("<tr><td><strong>").append(esc(r.getReservationId())).append("</strong></td><td>#").append(esc(r.getRoomNumber())).append("</td><td>").append(esc(r.getCheckInDate())).append(" &rarr; ").append(esc(r.getCheckOutDate())).append("</td><td class='text-gold fw-bold'>Rs. ").append(String.format("%,.2f", r.getTotalAmount())).append("</td><td><span class='badge ").append(r.getStatus().getBadgeClass()).append("'>").append(esc(r.getStatus().getLabel())).append("</span></td>")
                          .append("<td class='text-end'><a href='/reservations?action=invoice&id=").append(urlEncode(r.getReservationId())).append("' class='btn btn-sm btn-outline-secondary'><i class='bi bi-receipt'></i></a></td></tr>");
                    }
                }
                sb.append("</tbody></table></div></div>");
            }

            sendHtml(exchange, 200, getBaseLayout(isStaff ? "Admin Dashboard" : "Client Dashboard", "dashboard", currentUser, sb.toString(), query.get("success"), query.get("error")));
        }
    }

    static class UsersHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            User currentUser = getLoggedInUser(exchange);
            if (currentUser == null) {
                sendRedirect(exchange, "/auth?action=login");
                return;
            }
            boolean isStaff = currentUser.isStaff();
            String method = exchange.getRequestMethod();
            Map<String, String> query = parseQueryParams(exchange.getRequestURI().getQuery());
            String action = query.getOrDefault("action", isStaff ? "list" : "view");

            if ("POST".equalsIgnoreCase(method)) {
                Map<String, String> form = parseFormData(exchange);
                String postAction = form.getOrDefault("action", "register");
                String returnTo = form.getOrDefault("returnTo", "");

                if ("update".equalsIgnoreCase(postAction)) {
                    String username = isStaff ? form.getOrDefault("username", currentUser.getUsername()) : currentUser.getUsername();
                    User existing = userService.findById(username);
                    if (existing == null) {
                        sendRedirect(exchange, "/dashboard?error=User+not+found");
                        return;
                    }
                    String fullName = form.getOrDefault("fullName", "").trim();
                    String email = form.getOrDefault("email", "").trim();
                    String phone = form.getOrDefault("phoneNumber", "").trim();
                    String address = form.getOrDefault("address", existing.getAddress()).trim();
                    String extra = form.getOrDefault("extraData", existing.getExtraData()).trim();
                    String np = form.getOrDefault("password", "").trim();

                    String errBase = "profile".equalsIgnoreCase(returnTo) ? "/users?action=view&username=" + urlEncode(username) : "/users?action=edit&username=" + urlEncode(username);
                    if (fullName.length() < 2 || !ValidationUtil.isValidEmail(email) || !ValidationUtil.isValidPhoneNumber(phone)) {
                        sendRedirect(exchange, errBase + "&error=" + urlEncode("Please provide valid name, email, and phone number."));
                        return;
                    }
                    if (!np.isEmpty() && np.length() < 4) {
                        sendRedirect(exchange, errBase + "&error=" + urlEncode("Password must be at least 4 characters."));
                        return;
                    }

                    String targetRole = (isStaff && !form.getOrDefault("role", "").isEmpty()) ? form.get("role").trim().toUpperCase() : existing.getRole();
                    String targetStatus = (isStaff && !form.getOrDefault("status", "").isEmpty()) ? form.get("status").trim().toUpperCase() : existing.getStatus();
                    String targetPass = np.isEmpty() ? existing.getPassword() : np;

                    User updatedObj = "ADMIN".equalsIgnoreCase(targetRole)
                            ? new AdminUser(existing.getId(), existing.getUsername(), targetPass, fullName, email, phone, address, targetStatus, existing.getLoyaltyPoints(), extra)
                            : ("GUEST".equalsIgnoreCase(targetRole)
                                ? new GuestUser(existing.getId(), existing.getUsername(), targetPass, fullName, email, phone, address, targetStatus, existing.getLoyaltyPoints(), extra)
                                : new User(existing.getId(), existing.getUsername(), targetPass, fullName, email, phone, address, targetRole, targetStatus, existing.getLoyaltyPoints(), extra));

                    userService.update(updatedObj);
                    String target = (isStaff && !"profile".equalsIgnoreCase(returnTo)) ? "/users?success=" + urlEncode("User updated successfully!") : "/users?action=view&username=" + urlEncode(username) + "&success=" + urlEncode("Profile updated successfully!");
                    sendRedirect(exchange, target);
                    return;
                } else {
                    if (!isStaff) { sendRedirect(exchange, "/dashboard?error=Access+denied"); return; }
                    String username = form.get("username");
                    String pass = form.get("password");
                    String name = form.get("fullName");
                    String email = form.get("email");
                    String phone = form.get("phoneNumber");
                    String addr = form.get("address");
                    String role = form.getOrDefault("role", "GUEST");
                    String extra = form.getOrDefault("extraData", "Standard");
                    String id = userService.generateNextUserId();
                    User u = "ADMIN".equalsIgnoreCase(role)
                            ? new AdminUser(id, username, pass, name, email, phone, addr, "ACTIVE", 500, extra)
                            : ("GUEST".equalsIgnoreCase(role)
                                ? new GuestUser(id, username, pass, name, email, phone, addr, "ACTIVE", 100, extra)
                                : new User(id, username, pass, name, email, phone, addr, role, "ACTIVE", 100, extra));
                    userService.save(u);
                    sendRedirect(exchange, "/users?success=User+" + urlEncode(username) + "+created");
                    return;
                }
            }

            if ("delete".equalsIgnoreCase(action)) {
                if (!isStaff) { sendRedirect(exchange, "/dashboard?error=Access+denied"); return; }
                String u = query.get("username");
                if (u != null && !"admin".equalsIgnoreCase(u) && !currentUser.getUsername().equalsIgnoreCase(u)) {
                    userService.delete(u);
                }
                sendRedirect(exchange, "/users?success=User+deleted");
                return;
            }

            if ("view".equalsIgnoreCase(action)) {
                String u = isStaff ? query.getOrDefault("username", currentUser.getUsername()) : currentUser.getUsername();
                User user = userService.findById(u);
                if (user == null) { sendRedirect(exchange, "/dashboard?error=User+not+found"); return; }
                String rDisp = roleDisplay(user);
                StringBuilder sb = new StringBuilder();
                sb.append("<div class='container' style='max-width: 980px;'><div class='d-flex justify-content-between align-items-center mb-4'><h2>").append(isStaff ? "Account Profile &amp; Settings" : "My Account Profile").append("</h2><a href='").append(isStaff ? "/users" : "/dashboard").append("' class='btn btn-outline-secondary btn-sm'>Back</a></div>")
                  .append("<div class='row g-4'><div class='col-lg-5'><div class='hotel-card p-4 h-100 text-center'>")
                  .append("<div class='rounded-circle bg-gold text-white fs-1 fw-bold d-inline-flex align-items-center justify-content-center mb-3' style='width:80px;height:80px;'>").append(esc(user.getFullName().substring(0, 1).toUpperCase())).append("</div>")
                  .append("<h4>").append(esc(user.getFullName())).append("</h4><div class='text-muted small mb-2'>@").append(esc(user.getUsername())).append(" &bull; ").append(esc(user.getId())).append("</div>")
                  .append("<span class='badge ").append(roleBadgeClass(user)).append("'>").append(rDisp).append(" USER</span>")
                  .append("<hr><div class='text-start small'><p class='mb-1'><strong>Email:</strong> ").append(esc(user.getEmail())).append("</p><p class='mb-1'><strong>Phone:</strong> ").append(esc(user.getPhoneNumber())).append("</p><p class='mb-1'><strong>Address:</strong> ").append(esc(user.getAddress())).append("</p><p class='mb-0'><strong>Loyalty Points:</strong> ").append(user.getLoyaltyPoints()).append(" pts</p></div>")
                  .append("</div></div>")
                  .append("<div class='col-lg-7'><div class='hotel-card p-4 h-100'><h5 class='mb-3 fw-bold'>Update Profile Details</h5><form method='post' action='/users'>")
                  .append("<input type='hidden' name='action' value='update'><input type='hidden' name='returnTo' value='profile'><input type='hidden' name='username' value='").append(esc(user.getUsername())).append("'>")
                  .append("<div class='row g-3'><div class='col-md-6'><label class='form-label fw-semibold'>Username</label><input type='text' class='form-control bg-light' value='").append(esc(user.getUsername())).append("' readonly></div>")
                  .append("<div class='col-md-6'><label class='form-label fw-semibold'>Account Type</label><input type='text' class='form-control bg-light' value='").append(rDisp).append("' readonly></div>")
                  .append("<div class='col-12'><label class='form-label fw-semibold'>Full Legal Name *</label><input type='text' name='fullName' class='form-control' value='").append(esc(user.getFullName())).append("' required></div>")
                  .append("<div class='col-md-6'><label class='form-label fw-semibold'>Email *</label><input type='email' name='email' class='form-control' value='").append(esc(user.getEmail())).append("' required></div>")
                  .append("<div class='col-md-6'><label class='form-label fw-semibold'>Phone *</label><input type='tel' name='phoneNumber' class='form-control' value='").append(esc(user.getPhoneNumber())).append("' required></div>")
                  .append("<div class='col-12'><label class='form-label fw-semibold'>Address</label><input type='text' name='address' class='form-control' value='").append(esc(user.getAddress())).append("'></div>")
                  .append("<div class='col-12'><label class='form-label fw-semibold'>NIC / Passport / Department</label><input type='text' name='extraData' class='form-control' value='").append(esc(user.getExtraData())).append("'></div>")
                  .append("<div class='col-12'><label class='form-label fw-semibold'>New Password <small class='text-muted fw-normal'>(Leave blank to keep current)</small></label><div class='input-group'><input type='password' id='profPass' name='password' class='form-control' placeholder='Min 4 characters'><button class='btn btn-outline-secondary' type='button' onclick=\"togglePassword('profPass',this)\"><i class='bi bi-eye'></i></button></div></div>")
                  .append("</div><div class='mt-4 text-end'><button type='submit' class='btn btn-gold px-4 fw-semibold'>Save Profile Changes</button></div></form></div></div></div></div>");
                sendHtml(exchange, 200, getBaseLayout("Profile", "users", currentUser, sb.toString(), query.get("success"), query.get("error")));
                return;
            }

            if ("edit".equalsIgnoreCase(action)) {
                String u = isStaff ? query.getOrDefault("username", currentUser.getUsername()) : currentUser.getUsername();
                User user = userService.findById(u);
                if (user == null) { sendRedirect(exchange, "/dashboard?error=User+not+found"); return; }
                StringBuilder sb = new StringBuilder();
                sb.append("<div class='container' style='max-width: 700px;'><h2 class='mb-3'>Edit Account</h2><div class='hotel-card p-4'><form method='post' action='/users'>")
                  .append("<input type='hidden' name='action' value='update'><input type='hidden' name='username' value='").append(esc(user.getUsername())).append("'>")
                  .append("<div class='mb-3'><label class='form-label fw-bold'>Username</label><input type='text' class='form-control bg-light' value='").append(esc(user.getUsername())).append("' readonly></div>")
                  .append("<div class='mb-3'><label class='form-label fw-bold'>New Password (Optional)</label><div class='input-group'><input type='password' id='editPass' name='password' class='form-control' placeholder='Leave blank to keep current'><button class='btn btn-outline-secondary' type='button' onclick=\"togglePassword('editPass',this)\"><i class='bi bi-eye'></i></button></div></div>")
                  .append("<div class='mb-3'><label class='form-label fw-bold'>Full Legal Name</label><input type='text' name='fullName' class='form-control' value='").append(esc(user.getFullName())).append("' required></div>")
                  .append("<div class='mb-3'><label class='form-label fw-bold'>Email</label><input type='email' name='email' class='form-control' value='").append(esc(user.getEmail())).append("' required></div>")
                  .append("<div class='mb-3'><label class='form-label fw-bold'>Phone Number</label><input type='text' name='phoneNumber' class='form-control' value='").append(esc(user.getPhoneNumber())).append("' required></div>")
                  .append("<div class='mb-3'><label class='form-label fw-bold'>Address</label><input type='text' name='address' class='form-control' value='").append(esc(user.getAddress())).append("'></div>");
                if (isStaff) {
                    sb.append("<div class='mb-3'><label class='form-label fw-bold'>Role</label><select name='role' class='form-select'><option value='GUEST' ").append("GUEST".equalsIgnoreCase(user.getRole()) ? "selected" : "").append(">Client / Guest</option><option value='STAFF' ").append("STAFF".equalsIgnoreCase(user.getRole()) ? "selected" : "").append(">Hotel Staff</option><option value='ADMIN' ").append("ADMIN".equalsIgnoreCase(user.getRole()) ? "selected" : "").append(">Administrator</option></select></div>");
                }
                sb.append("<div class='mb-3'><label class='form-label fw-bold'>NIC / Passport / Department</label><input type='text' name='extraData' class='form-control' value='").append(esc(user.getExtraData())).append("'></div>")
                  .append("<div class='d-flex justify-content-end gap-2'><a href='").append(isStaff ? "/users" : "/users?action=view").append("' class='btn btn-outline-secondary'>Cancel</a><button type='submit' class='btn btn-gold'>Save Changes</button></div></form></div></div>");
                sendHtml(exchange, 200, getBaseLayout("Edit Account", "users", currentUser, sb.toString(), query.get("success"), query.get("error")));
                return;
            }

            if (!isStaff) {
                sendRedirect(exchange, "/users?action=view&username=" + urlEncode(currentUser.getUsername()));
                return;
            }

            if ("new".equalsIgnoreCase(action) || "register".equalsIgnoreCase(action)) {
                StringBuilder formHtml = new StringBuilder();
                formHtml.append("<div class='container' style='max-width: 700px;'><h2 class='mb-3'>Register New User</h2><div class='hotel-card p-4'><form method='post' action='/users'>")
                        .append("<input type='hidden' name='action' value='register'>")
                        .append("<div class='mb-3'><label class='form-label fw-bold'>Username</label><input type='text' name='username' class='form-control' required></div>")
                        .append("<div class='mb-3'><label class='form-label fw-bold'>Password</label><div class='input-group'><input type='password' id='admRegPass' name='password' class='form-control' required minlength='4'><button class='btn btn-outline-secondary' type='button' onclick=\"togglePassword('admRegPass',this)\"><i class='bi bi-eye'></i></button></div></div>")
                        .append("<div class='mb-3'><label class='form-label fw-bold'>Full Legal Name</label><input type='text' name='fullName' class='form-control' required></div>")
                        .append("<div class='mb-3'><label class='form-label fw-bold'>Email</label><input type='email' name='email' class='form-control' required></div>")
                        .append("<div class='mb-3'><label class='form-label fw-bold'>Phone</label><input type='text' name='phoneNumber' class='form-control' required></div>")
                        .append("<div class='mb-3'><label class='form-label fw-bold'>Address</label><input type='text' name='address' class='form-control'></div>")
                        .append("<div class='mb-3'><label class='form-label fw-bold'>Role</label><select name='role' class='form-select'><option value='GUEST'>Client / Guest</option><option value='STAFF'>Hotel Staff</option><option value='ADMIN'>Administrator</option></select></div>")
                        .append("<div class='mb-3'><label class='form-label fw-bold'>NIC / Passport / Department</label><input type='text' name='extraData' class='form-control'></div>")
                        .append("<div class='d-flex justify-content-end gap-2'><a href='/users' class='btn btn-outline-secondary'>Cancel</a><button type='submit' class='btn btn-gold'>Create User</button></div></form></div></div>");
                sendHtml(exchange, 200, getBaseLayout("Register User", "users", currentUser, formHtml.toString(), query.get("success"), query.get("error")));
                return;
            }

            List<User> list = userService.searchUsers(query.get("q"), query.get("role"));
            StringBuilder sb = new StringBuilder();
            sb.append("<div class='d-flex flex-wrap justify-content-between align-items-center mb-4 gap-2'><div><h2 class='mb-0'>User Directory &amp; Accounts</h2></div>")
              .append("<a href='/users?action=new' class='btn btn-gold'><i class='bi bi-person-plus-fill me-1'></i> Register New User</a></div>");
            sb.append("<div class='hotel-card'><div class='table-responsive'><table class='table hotel-table align-middle'><thead><tr><th>Username</th><th>Full Name</th><th>Role</th><th>Status</th><th class='text-end'>Actions</th></tr></thead><tbody>");
            for (User u : list) {
                sb.append("<tr><td><strong>@").append(esc(u.getUsername())).append("</strong><div class='small text-muted'>").append(esc(u.getId())).append("</div></td>")
                  .append("<td>").append(esc(u.getFullName())).append("<div class='small text-muted'>").append(esc(u.getEmail())).append("</div></td>")
                  .append("<td><span class='badge ").append(roleBadgeClass(u)).append("'>").append(roleDisplay(u)).append("</span></td>")
                  .append("<td><span class='badge bg-success-subtle text-success'>").append(esc(u.getStatus())).append("</span></td>")
                  .append("<td class='text-end'><div class='btn-group btn-group-sm'><a href='/users?action=view&username=").append(urlEncode(u.getUsername())).append("' class='btn btn-outline-secondary'><i class='bi bi-eye'></i></a><a href='/users?action=edit&username=").append(urlEncode(u.getUsername())).append("' class='btn btn-outline-primary'><i class='bi bi-pencil'></i></a>");
                if (!"admin".equalsIgnoreCase(u.getUsername()) && !currentUser.getUsername().equalsIgnoreCase(u.getUsername())) {
                    sb.append("<button type='button' class='btn btn-outline-danger' onclick=\"confirmAction('Delete user @").append(esc(u.getUsername())).append("?','/users?action=delete&username=").append(urlEncode(u.getUsername())).append("')\"><i class='bi bi-trash'></i></button>");
                }
                sb.append("</div></td></tr>");
            }
            sb.append("</tbody></table></div></div>");
            sendHtml(exchange, 200, getBaseLayout("User Management", "users", currentUser, sb.toString(), query.get("success"), query.get("error")));
        }
    }

    static class RoomsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            User currentUser = getLoggedInUser(exchange);
            boolean isStaff = (currentUser != null && currentUser.isStaff());
            String method = exchange.getRequestMethod();
            Map<String, String> query = parseQueryParams(exchange.getRequestURI().getQuery());
            String action = query.getOrDefault("action", "list");

            if ("POST".equalsIgnoreCase(method)) {
                if (!isStaff) { sendRedirect(exchange, "/rooms?error=Access+denied"); return; }
                Map<String, String> form = parseFormData(exchange);
                String postAction = form.getOrDefault("action", "create");
                if ("update".equalsIgnoreCase(postAction)) {
                    String num = form.get("roomNumber");
                    Room existing = roomService.findById(num);
                    if (existing != null) {
                        existing.setBasePricePerNight(Double.parseDouble(form.getOrDefault("basePrice", String.valueOf(existing.getBasePricePerNight()))));
                        existing.setMaxOccupancy(Integer.parseInt(form.getOrDefault("maxOccupancy", String.valueOf(existing.getMaxOccupancy()))));
                        existing.setBedType(form.getOrDefault("bedType", existing.getBedType()));
                        existing.setHasOceanView("on".equalsIgnoreCase(form.get("hasOceanView")));
                        existing.setDescription(form.getOrDefault("description", existing.getDescription()));
                        roomService.update(existing);
                        sendRedirect(exchange, "/rooms?success=Room+updated");
                        return;
                    }
                } else {
                    String num = form.get("roomNumber");
                    RoomType rt = RoomType.fromString(form.get("roomType"));
                    double price = Double.parseDouble(form.getOrDefault("basePrice", "18500.00"));
                    int occ = Integer.parseInt(form.getOrDefault("maxOccupancy", "2"));
                    String bed = form.getOrDefault("bedType", "King Bed");
                    boolean ocean = "on".equalsIgnoreCase(form.get("hasOceanView"));
                    String desc = form.getOrDefault("description", "Comfortable room");
                    Room r = rt == RoomType.SUITE ? new SuiteRoom(num, price, occ, bed, true, ocean, true, desc, 850, true, true)
                            : (rt == RoomType.DELUXE ? new DeluxeRoom(num, price, occ, bed, true, ocean, true, desc, true, true)
                            : new StandardRoom(num, price, occ, bed, false, ocean, true, desc, true));
                    roomService.save(r);
                    sendRedirect(exchange, "/rooms?success=Room+added");
                    return;
                }
            }

            if ("delete".equalsIgnoreCase(action)) {
                if (!isStaff) { sendRedirect(exchange, "/rooms?error=Access+denied"); return; }
                roomService.delete(query.get("roomNumber"));
                sendRedirect(exchange, "/rooms?success=Room+deleted");
                return;
            }

            if ("view".equalsIgnoreCase(action)) {
                Room r = roomService.findById(query.get("roomNumber"));
                if (r == null) { sendRedirect(exchange, "/rooms?error=Room+not+found"); return; }
                StringBuilder sb = new StringBuilder();
                sb.append("<div class='container' style='max-width: 800px;'><h2 class='mb-3'>Room #").append(esc(r.getRoomNumber())).append(" Details</h2><div class='hotel-card p-4'>")
                  .append("<div class='d-flex justify-content-between align-items-center mb-3'><span class='badge ").append(r.getCategoryBadgeColor()).append(" fs-6'>").append(esc(r.getRoomType().getDisplayName())).append("</span><strong class='text-gold fs-4'>Rs. ").append(String.format("%,.2f", r.getBasePricePerNight())).append(" / night</strong></div>")
                  .append("<p class='lead'>").append(esc(r.getDescription())).append("</p><ul>");
                for (String am : r.getIncludedAmenities()) sb.append("<li>").append(esc(am)).append("</li>");
                sb.append("</ul><div class='d-flex justify-content-end gap-2 mt-4'><a href='/rooms' class='btn btn-outline-secondary'>Back</a>");
                if (isStaff) sb.append("<a href='/rooms?action=edit&roomNumber=").append(urlEncode(r.getRoomNumber())).append("' class='btn btn-outline-primary'>Edit</a>");
                if (r.isAvailable()) sb.append("<a href='/reservations?action=new&roomNumber=").append(urlEncode(r.getRoomNumber())).append("' class='btn btn-gold'>Book Room</a>");
                sb.append("</div></div></div>");
                sendHtml(exchange, 200, getBaseLayout("Room Details", "rooms", currentUser, sb.toString(), null, null));
                return;
            }

            if (("new".equalsIgnoreCase(action) || "add".equalsIgnoreCase(action) || "edit".equalsIgnoreCase(action)) && !isStaff) {
                sendRedirect(exchange, currentUser == null ? "/auth?action=login" : "/rooms?error=Access+denied");
                return;
            }

            if ("new".equalsIgnoreCase(action) || "add".equalsIgnoreCase(action)) {
                StringBuilder formHtml = new StringBuilder();
                formHtml.append("<div class='container' style='max-width: 700px;'><h2 class='mb-3'>Add New Room</h2><div class='hotel-card p-4'><form method='post' action='/rooms'>")
                        .append("<input type='hidden' name='action' value='create'><div class='row g-3'>")
                        .append("<div class='col-md-6'><label class='form-label fw-bold'>Room Number</label><input type='text' name='roomNumber' class='form-control' required></div>")
                        .append("<div class='col-md-6'><label class='form-label fw-bold'>Room Type</label><select name='roomType' class='form-select'><option value='STANDARD'>Standard</option><option value='DELUXE'>Deluxe</option><option value='SUITE'>Executive Suite</option></select></div>")
                        .append("<div class='col-md-6'><label class='form-label fw-bold'>Price / Night (Rs.)</label><input type='number' step='100' name='basePrice' class='form-control' value='18500.00' required></div>")
                        .append("<div class='col-md-6'><label class='form-label fw-bold'>Max Occupancy</label><input type='number' name='maxOccupancy' class='form-control' value='2' min='1' max='6'></div>")
                        .append("<div class='col-md-6'><label class='form-label fw-bold'>Bed Type</label><input type='text' name='bedType' class='form-control' value='King Bed'></div>")
                        .append("<div class='col-12'><label class='form-label fw-bold'>Description</label><textarea name='description' class='form-control' rows='2'></textarea></div>")
                        .append("<div class='d-flex justify-content-end gap-2'><a href='/rooms' class='btn btn-outline-secondary'>Cancel</a><button type='submit' class='btn btn-gold'>Save Room</button></div></div></form></div></div>");
                sendHtml(exchange, 200, getBaseLayout("Add Room", "rooms", currentUser, formHtml.toString(), null, null));
                return;
            }

            List<Room> rooms = roomService.findAll();
            StringBuilder sb = new StringBuilder();
            sb.append("<div class='d-flex flex-wrap justify-content-between align-items-center mb-4 gap-2'><div><h2 class='mb-0'>Hotel Rooms &amp; Suites Catalog</h2></div>");
            if (isStaff) sb.append("<a href='/rooms?action=new' class='btn btn-gold'><i class='bi bi-plus-lg me-1'></i> Add New Room</a>");
            sb.append("</div><div class='row g-4'>");
            for (Room r : rooms) {
                sb.append("<div class='col-md-6 col-lg-3'><div class='hotel-card p-3 h-100 d-flex flex-column'>")
                  .append("<div class='d-flex justify-content-between align-items-center mb-2'><span class='badge ").append(r.getCategoryBadgeColor()).append("'>").append(esc(r.getRoomType().getDisplayName())).append("</span><strong class='text-gold'>Rs. ").append(String.format("%,.2f", r.getBasePricePerNight())).append("/night</strong></div>")
                  .append("<h5 class='fw-bold mb-1'>Room #").append(esc(r.getRoomNumber())).append("</h5>")
                  .append("<p class='small text-secondary flex-grow-1 text-truncate'>").append(esc(r.getDescription())).append("</p>")
                  .append("<div class='d-flex gap-1 mt-auto'><a href='/rooms?action=view&roomNumber=").append(urlEncode(r.getRoomNumber())).append("' class='btn btn-outline-secondary btn-sm'>Details</a>");
                if (isStaff) {
                    sb.append("<button type='button' class='btn btn-outline-danger btn-sm' onclick=\"confirmAction('Delete room #").append(esc(r.getRoomNumber())).append("?','/rooms?action=delete&roomNumber=").append(urlEncode(r.getRoomNumber())).append("')\"><i class='bi bi-trash'></i></button>");
                }
                if (r.isAvailable()) {
                    sb.append("<a href='/reservations?action=new&roomNumber=").append(urlEncode(r.getRoomNumber())).append("' class='btn btn-gold btn-sm flex-grow-1'>Book Now</a>");
                } else {
                    sb.append("<span class='badge bg-danger flex-grow-1 py-2 text-center'>Occupied</span>");
                }
                sb.append("</div></div></div>");
            }
            sb.append("</div>");
            sendHtml(exchange, 200, getBaseLayout("Rooms", "rooms", currentUser, sb.toString(), query.get("success"), query.get("error")));
        }
    }

    static class ReservationsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            User currentUser = getLoggedInUser(exchange);
            if (currentUser == null) { sendRedirect(exchange, "/auth?action=login&error=" + urlEncode("Please sign in to view or create bookings.")); return; }
            boolean isStaff = currentUser.isStaff();
            String method = exchange.getRequestMethod();
            Map<String, String> query = parseQueryParams(exchange.getRequestURI().getQuery());
            String action = query.getOrDefault("action", "list");

            if ("POST".equalsIgnoreCase(method)) {
                Map<String, String> form = parseFormData(exchange);
                String postAction = form.getOrDefault("action", "create");
                if ("update".equalsIgnoreCase(postAction)) {
                    String resId = form.get("reservationId");
                    Reservation existing = reservationService.findById(resId);
                    if (existing != null && (isStaff || currentUser.getUsername().equalsIgnoreCase(existing.getGuestUsername()))) {
                        existing.setRoomNumber(form.get("roomNumber"));
                        existing.setCheckInDate(form.get("checkInDate"));
                        existing.setCheckOutDate(form.get("checkOutDate"));
                        existing.setNumberOfGuests(Integer.parseInt(form.getOrDefault("numberOfGuests", "1")));
                        if (isStaff) existing.setStatus(ReservationStatus.fromString(form.get("status")));
                        existing.setSpecialRequests(form.getOrDefault("specialRequests", "None"));
                        existing.setTotalAmount(reservationService.calculateReservationCost(existing.getRoomNumber(), existing.getGuestUsername(), existing.getCheckInDate(), existing.getCheckOutDate(), existing.getNumberOfGuests()));
                        reservationService.update(existing);
                        sendRedirect(exchange, "/reservations?success=Reservation+updated");
                        return;
                    }
                } else {
                    String guest = isStaff ? form.get("guestUsername") : currentUser.getUsername();
                    String room = form.get("roomNumber");
                    String checkIn = form.get("checkInDate");
                    String checkOut = form.get("checkOutDate");
                    int guests = Integer.parseInt(form.getOrDefault("numberOfGuests", "1"));
                    String req = form.getOrDefault("specialRequests", "None");
                    double total = reservationService.calculateReservationCost(room, guest, checkIn, checkOut, guests);
                    String id = reservationService.generateNextReservationId();
                    reservationService.save(new Reservation(id, guest, room, checkIn, checkOut, guests, ReservationStatus.CONFIRMED, total, req, LocalDate.now().toString()));
                    sendRedirect(exchange, "/reservations?success=" + urlEncode("Reservation #" + id + " confirmed!"));
                    return;
                }
            }

            if ("checkin".equalsIgnoreCase(action) || "checkout".equalsIgnoreCase(action)) {
                if (!isStaff) { sendRedirect(exchange, "/reservations?error=Access+denied"); return; }
                reservationService.updateStatus(query.get("id"), "checkin".equalsIgnoreCase(action) ? ReservationStatus.CHECKED_IN : ReservationStatus.CHECKED_OUT);
                sendRedirect(exchange, "/reservations?success=Status+updated");
                return;
            }
            if ("cancel".equalsIgnoreCase(action)) {
                Reservation res = reservationService.findById(query.get("id"));
                if (res != null && (isStaff || currentUser.getUsername().equalsIgnoreCase(res.getGuestUsername()))) {
                    reservationService.updateStatus(res.getReservationId(), ReservationStatus.CANCELLED);
                }
                sendRedirect(exchange, "/reservations?success=Reservation+Cancelled");
                return;
            }
            if ("delete".equalsIgnoreCase(action)) {
                if (!isStaff) { sendRedirect(exchange, "/reservations?error=Access+denied"); return; }
                reservationService.delete(query.get("id"));
                sendRedirect(exchange, "/reservations?success=Reservation+Deleted");
                return;
            }

            if ("invoice".equalsIgnoreCase(action)) {
                Reservation res = reservationService.findById(query.get("id"));
                if (res == null || (!isStaff && !currentUser.getUsername().equalsIgnoreCase(res.getGuestUsername()))) {
                    sendRedirect(exchange, "/reservations?error=Reservation+not+found+or+access+denied");
                    return;
                }
                Room room = roomService.findById(res.getRoomNumber());
                User guest = userService.findById(res.getGuestUsername());
                StringBuilder sb = new StringBuilder();
                sb.append("<div class='container' style='max-width: 850px;'><div class='d-flex justify-content-between mb-3 no-print'><a href='/reservations' class='btn btn-outline-secondary btn-sm'>Back</a><button class='btn btn-gold btn-sm' onclick='window.print()'>Print Invoice</button></div>")
                  .append("<div class='hotel-card p-5'><h2>Grand Horizon Luxury Resort</h2><p class='text-muted'>Tax Invoice #").append(esc(res.getReservationId())).append("</p><hr>")
                  .append("<p><strong>Guest:</strong> ").append(esc(guest != null ? guest.getFullName() : res.getGuestUsername())).append(" &bull; <strong>Room:</strong> #").append(esc(res.getRoomNumber())).append(" (").append(esc(room != null ? room.getRoomType().getDisplayName() : "Room")).append(")</p>")
                  .append("<p><strong>Stay:</strong> ").append(esc(res.getCheckInDate())).append(" to ").append(esc(res.getCheckOutDate())).append(" (").append(res.calculateNights()).append(" Nights)</p>")
                  .append("<h3 class='text-gold mt-3'>Grand Total: Rs. ").append(String.format("%,.2f", res.getTotalAmount())).append("</h3></div></div>");
                sendHtml(exchange, 200, getBaseLayout("Invoice", "reservations", currentUser, sb.toString(), null, null));
                return;
            }

            if ("new".equalsIgnoreCase(action)) {
                String preRoom = query.getOrDefault("roomNumber", "");
                StringBuilder formHtml = new StringBuilder();
                formHtml.append("<div class='container' style='max-width: 750px;'><h2 class='mb-3'>New Room Reservation</h2><div class='hotel-card p-4'><form method='post' action='/reservations'>")
                        .append("<input type='hidden' name='action' value='create'><div class='row g-3'>");
                if (isStaff) {
                    formHtml.append("<div class='col-md-6'><label class='form-label fw-bold'>Guest</label><select name='guestUsername' class='form-select' required>");
                    for (User u : userService.findAll()) {
                        if ("GUEST".equalsIgnoreCase(u.getRole())) {
                            formHtml.append("<option value='").append(esc(u.getUsername())).append("'>").append(esc(u.getFullName())).append(" (@").append(esc(u.getUsername())).append(")</option>");
                        }
                    }
                    formHtml.append("</select></div>");
                } else {
                    formHtml.append("<div class='col-md-6'><label class='form-label fw-bold'>Guest Account</label><input type='text' class='form-control bg-light' value='").append(esc(currentUser.getFullName())).append(" (@").append(esc(currentUser.getUsername())).append(")' readonly><input type='hidden' name='guestUsername' value='").append(esc(currentUser.getUsername())).append("'></div>");
                }
                formHtml.append("<div class='col-md-6'><label class='form-label fw-bold'>Room</label><select name='roomNumber' id='roomSelect' class='form-select' required>");
                for (Room rm : roomService.findAll()) {
                    boolean sel = rm.getRoomNumber().equals(preRoom);
                    formHtml.append("<option value='").append(esc(rm.getRoomNumber())).append("' data-price='").append(rm.getBasePricePerNight()).append("' ").append(sel ? "selected" : "").append(!sel && !rm.isAvailable() ? " disabled" : "").append(">Room #").append(esc(rm.getRoomNumber())).append(" - Rs. ").append(String.format("%,.2f", rm.getBasePricePerNight())).append(!rm.isAvailable() ? " [Occupied]" : "").append("</option>");
                }
                formHtml.append("</select></div>")
                        .append("<div class='col-md-6'><label class='form-label fw-bold'>Check-In</label><input type='date' name='checkInDate' id='checkInDate' class='form-control' value='").append(LocalDate.now()).append("' required></div>")
                        .append("<div class='col-md-6'><label class='form-label fw-bold'>Check-Out</label><input type='date' name='checkOutDate' id='checkOutDate' class='form-control' value='").append(LocalDate.now().plusDays(2)).append("' required></div>")
                        .append("<div class='col-md-6'><label class='form-label fw-bold'>Guests</label><input type='number' name='numberOfGuests' id='numberOfGuests' class='form-control' value='2' min='1' max='6'></div>")
                        .append("<div class='col-md-6'><div class='p-3 bg-light rounded border text-end'><span class='small text-muted d-block'>Estimated Total:</span><strong id='estimatedPriceDisplay' class='fs-5 text-gold'>Calculating...</strong><span id='stayNightsDisplay' class='d-none'></span></div></div>")
                        .append("<div class='col-12'><label class='form-label fw-bold'>Special Requests</label><input type='text' name='specialRequests' class='form-control'></div>")
                        .append("<div class='d-flex justify-content-end gap-2'><a href='/reservations' class='btn btn-outline-secondary'>Cancel</a><button type='submit' class='btn btn-gold'>Confirm Booking</button></div></div></form></div></div>");
                sendHtml(exchange, 200, getBaseLayout("New Booking", "reservations", currentUser, formHtml.toString(), null, null));
                return;
            }

            List<Reservation> list = isStaff ? reservationService.findAll() : reservationService.getReservationsByGuest(currentUser.getUsername());
            Collections.reverse(list);
            StringBuilder sb = new StringBuilder();
            sb.append("<div class='d-flex flex-wrap justify-content-between align-items-center mb-4 gap-2'><div><h2 class='mb-0'>").append(isStaff ? "Guest Bookings & Stays" : "My Reservations & Stays").append("</h2></div>")
              .append("<a href='/reservations?action=new' class='btn btn-gold'>").append(isStaff ? "Create New Reservation" : "Book New Room").append("</a></div>");
            sb.append("<div class='hotel-card'><div class='table-responsive'><table class='table hotel-table align-middle'><thead><tr><th>ID</th>");
            if (isStaff) sb.append("<th>Guest</th>");
            sb.append("<th>Room</th><th>Dates</th><th>Total</th><th>Status</th><th class='text-end'>Actions</th></tr></thead><tbody>");
            for (Reservation r : list) {
                sb.append("<tr><td><strong>").append(esc(r.getReservationId())).append("</strong></td>");
                if (isStaff) sb.append("<td>@").append(esc(r.getGuestUsername())).append("</td>");
                sb.append("<td>Room #").append(esc(r.getRoomNumber())).append("</td><td>").append(esc(r.getCheckInDate())).append(" &rarr; ").append(esc(r.getCheckOutDate())).append("</td><td class='text-gold fw-bold'>Rs. ").append(String.format("%,.2f", r.getTotalAmount())).append("</td><td><span class='badge ").append(r.getStatus().getBadgeClass()).append("'>").append(esc(r.getStatus().getLabel())).append("</span></td>")
                  .append("<td class='text-end'><div class='btn-group btn-group-sm'><a href='/reservations?action=invoice&id=").append(urlEncode(r.getReservationId())).append("' class='btn btn-outline-secondary'><i class='bi bi-receipt'></i></a>");
                if (isStaff && r.canCheckIn()) sb.append("<a href='/reservations?action=checkin&id=").append(urlEncode(r.getReservationId())).append("' class='btn btn-outline-success'><i class='bi bi-box-arrow-in-right'></i></a>");
                if (isStaff && r.canCheckOut()) sb.append("<a href='/reservations?action=checkout&id=").append(urlEncode(r.getReservationId())).append("' class='btn btn-outline-info'><i class='bi bi-box-arrow-right'></i></a>");
                if (r.canCancel()) sb.append("<button type='button' class='btn btn-outline-warning text-dark' onclick=\"confirmAction('Cancel #").append(esc(r.getReservationId())).append("?','/reservations?action=cancel&id=").append(urlEncode(r.getReservationId())).append("')\"><i class='bi bi-x-circle'></i></button>");
                if (isStaff) sb.append("<button type='button' class='btn btn-outline-danger' onclick=\"confirmAction('Delete #").append(esc(r.getReservationId())).append("?','/reservations?action=delete&id=").append(urlEncode(r.getReservationId())).append("')\"><i class='bi bi-trash'></i></button>");
                sb.append("</div></td></tr>");
            }
            sb.append("</tbody></table></div></div>");
            sendHtml(exchange, 200, getBaseLayout(isStaff ? "Reservations" : "My Bookings", "reservations", currentUser, sb.toString(), query.get("success"), query.get("error")));
        }
    }

    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            Path filePath = Paths.get("src", "main", "webapp", path.startsWith("/") ? path.substring(1) : path);
            if (Files.exists(filePath) && !Files.isDirectory(filePath)) {
                String contentType = "text/plain";
                if (path.endsWith(".css")) contentType = "text/css";
                else if (path.endsWith(".js")) contentType = "application/javascript";
                byte[] bytes = Files.readAllBytes(filePath);
                exchange.getResponseHeaders().set("Content-Type", contentType);
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            } else {
                exchange.sendResponseHeaders(404, -1);
            }
        }
    }
}
