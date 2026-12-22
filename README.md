# Grand Horizon Hotel Room Reservation System
### SE1020 – Object Oriented Programming Final Assignment
**Sri Lanka Institute of Information Technology (SLIIT)**  
**Group Size:** Exactly 3 Members  

---

## 🌟 Project Overview
The **Grand Horizon Hotel Room Reservation System** is an enterprise-grade Java Web Application built using **JSP, Servlets, and Java File Handling**. Designed to manage room bookings, guest accounts, and room inventory for a luxury resort, the project strictly fulfills all requirements in the SE1020 Project Specification without relying on third-party backend frameworks or database engines.

Data persistence is handled through structured, thread-safe, atomic file read/write operations to flat text files (`data/users.txt`, `data/rooms.txt`, and `data/reservations.txt`).

---

## 👥 Three-Member Contribution Breakdown

| Member | Assigned Module | Key Classes | Stored File | Key Responsibilities |
| :--- | :--- | :--- | :--- | :--- |
| **Member 1** | **User Management** | `Person.java`, `User.java`, `AdminUser.java`, `GuestUser.java`, `UserService.java`, `UserServlet.java` | `data/users.txt` | User registration (Create), directory search (Read), profile edit (Update), user deletion (Delete), validation |
| **Member 2** | **Room Management** | `Room.java`, `StandardRoom.java`, `DeluxeRoom.java`, `SuiteRoom.java`, `RoomService.java`, `RoomServlet.java` | `data/rooms.txt` | Add room (Create), catalog filter (Read), edit specifications (Update), delete room (Delete), polymorphic rates |
| **Member 3** | **Reservation & Integration** | `Reservation.java`, `Billable.java`, `ReservationService.java`, `ReservationServlet.java`, `DashboardServlet.java` | `data/reservations.txt` | Book room (Create), search bookings (Read), modify stay (Update), cancel booking (Delete), invoicing, dashboard |

---

## 🚀 Quick Start & Running Instructions

### 1. Run Automated Test Suite (Zero Setup Needed)
```cmd
.\run-tests.bat
```
Executes all 29 automated unit and integration tests verifying File I/O, Member 1 CRUD, Member 2 CRUD, Member 3 CRUD, Encapsulation, Inheritance, and Polymorphic billing.

### 2. Build WAR Package
```cmd
.\build.bat
```
Compiles all classes and produces `target/hotel-reservation.war`.

### 3. Deploy to Local Apache Tomcat 9.0
```cmd
.\deploy-to-tomcat.bat
```
Deploys the web application directly into Tomcat's `webapps/hotel-reservation` directory.  
Access URL: `http://localhost:8080/hotel-reservation/`

### 4. Running in IntelliJ IDEA
- Open IntelliJ IDEA &rarr; File &rarr; Open &rarr; Select project root (opened as Maven Project).
- Set up a **Tomcat Server (Local)** run configuration pointing to Apache Tomcat 9.0.
- For detailed step-by-step instructions for both Ultimate and Community editions, see:
  [`docs/INTELLIJ_SETUP_GUIDE.md`](file:///d:/Other/SLIIT/SLIIT%20Academic/Pro%20rata%20Works/OOP/Final%20Project/docs/INTELLIJ_SETUP_GUIDE.md)

---

## 📂 Project Structure

```text
Final Project/
├── build.bat                      # Standalone WAR packaging script
├── run-tests.bat                  # Automated test runner script
├── deploy-to-tomcat.bat           # 1-click local Tomcat deployment script
├── pom.xml                        # Maven configuration
├── .gitignore                     # Git ignore rules
├── Project Description.pdf        # Official SLIIT SE1020 Specification
├── data/                          # Persistent flat text data files
│   ├── users.txt                  # Member 1 data store
│   ├── rooms.txt                  # Member 2 data store
│   └── reservations.txt           # Member 3 data store
├── docs/                          # Comprehensive Academic Documentation
│   ├── FINAL_REPORT.md            # Complete 15-section Final Academic Report
│   ├── CLASS_DIAGRAMS.md          # Formal UML Class Diagrams (Mermaid)
│   ├── VIVA_PREPARATION_GUIDE.md  # Viva questions & member speaking guides
│   └── INTELLIJ_SETUP_GUIDE.md    # Detailed IntelliJ IDEA run guide
├── lib/                           # Servlet & JSP API libraries
│   ├── servlet-api.jar
│   └── jsp-api.jar
├── src/
│   ├── main/
│   │   ├── java/com/hotel/
│   │   │   ├── model/             # OOP Domain Models (Person, User, Room, Reservation)
│   │   │   ├── service/           # CRUD Services & Generic Repository<T>
│   │   │   ├── servlet/           # Controllers (User, Room, Reservation, Dashboard, Auth)
│   │   │   └── util/              # Thread-safe FileHandler, ValidationUtil
│   │   └── webapp/                # Presentation Layer (JSP, CSS, JS)
│   │       ├── css/style.css      # Luxury resort responsive theme
│   │       ├── js/app.js          # Dynamic date, price calculations, dialogs
│   │       ├── includes/          # Shared layout components (header, navbar, footer)
│   │       ├── users/             # Member 1 User Management views
│   │       ├── rooms/             # Member 2 Room Management views
│   │       ├── reservations/      # Member 3 Reservation views & Invoice
│   │       ├── dashboard.jsp      # Integrated Executive KPI Dashboard
│   │       └── login.jsp          # Viva 1-Click Role Switcher & Login
│   └── test/java/com/hotel/
│       └── SystemIntegrationTest.java # 29-Scenario Automated Verification Suite
```

---

## 🎯 Verification Highlights
- **100% Passing Automated Tests:** 29 out of 29 tests verified across all modules.
- **Git Collaborative History:** Meaningful commit history representing individual contributions from Member 1, Member 2, and Member 3.
- **Academic Rigor:** Designed strictly adhering to the SE1020 specification with full viva defense preparation materials.
