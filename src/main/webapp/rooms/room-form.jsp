<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.hotel.model.*" %>
<%
    User currentUser = (User) session.getAttribute("currentUser");
    if (currentUser == null || !currentUser.isStaff()) {
        response.sendRedirect(request.getContextPath() + "/rooms?action=list");
        return;
    }

    String formMode = (String) request.getAttribute("formMode");
    if (formMode == null) formMode = "create";
    boolean isEdit = "edit".equalsIgnoreCase(formMode);
    Room room = (Room) request.getAttribute("room");
    String pageTitle = (isEdit && room != null) ? "Edit Room #" + room.getRoomNumber() : "Add New Room";
%>

<jsp:include page="/includes/header.jsp">
    <jsp:param name="title" value="<%= pageTitle %>" />
</jsp:include>
<jsp:include page="/includes/navbar.jsp">
    <jsp:param name="active" value="rooms" />
</jsp:include>

<main class="py-4">
    <div class="container" style="max-width: 850px;">
        <!-- Breadcrumb -->
        <nav aria-label="breadcrumb">
            <ol class="breadcrumb mb-1">
                <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/dashboard">Dashboard</a></li>
                <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/rooms?action=list">Room Catalog</a></li>
                <li class="breadcrumb-item active" aria-current="page"><%= (isEdit && room != null) ? "Edit Room" : "Add Room" %></li>
            </ol>
        </nav>
        <h2 class="mb-1"><%= (isEdit && room != null) ? "Modify Room #" + room.getRoomNumber() : "Register New Room" %></h2>
        <p class="text-muted small mb-4">Configure room specifications, nightly rate in LKR, and category amenities.</p>

        <%@ include file="/includes/alerts.jsp" %>

        <div class="hotel-card">
            <div class="hotel-card-header bg-light">
                <h5 class="mb-0 text-dark">
                    <i class="bi <%= (isEdit && room != null) ? "bi-pencil-square" : "bi-door-open-fill" %> text-gold me-2"></i>
                    <%= (isEdit && room != null) ? "Update Room #" + room.getRoomNumber() : "New Room Specifications" %>
                </h5>
            </div>
            <div class="card-body p-4">
                <form action="${pageContext.request.contextPath}/rooms" method="post">
                    <input type="hidden" name="action" value='<%= isEdit ? "update" : "create" %>'>

                    <div class="row g-3">
                        <!-- Room Number -->
                        <div class="col-md-4">
                            <label class="form-label fw-semibold">Room Number <span class="text-danger">*</span></label>
                            <input type="text" name="roomNumber" class="form-control" 
                                   value='<%= (room != null) ? room.getRoomNumber() : "" %>' 
                                   <%= isEdit ? "readonly" : "required" %> 
                                   placeholder="e.g. 101, 204, 305">
                            <% if (isEdit) { %>
                                <div class="form-text">Room number cannot be changed.</div>
                            <% } %>
                        </div>

                        <!-- Room Type -->
                        <div class="col-md-4">
                            <label class="form-label fw-semibold">Room Category / Type <span class="text-danger">*</span></label>
                            <select name="roomType" id="roomTypeSelect" class="form-select" <%= isEdit ? "disabled" : "required" %>>
                                <option value="STANDARD" <%= (room != null && room.getRoomType() == RoomType.STANDARD) ? "selected" : "" %>>Standard Room</option>
                                <option value="DELUXE" <%= (room != null && room.getRoomType() == RoomType.DELUXE) ? "selected" : "" %>>Deluxe Room</option>
                                <option value="SUITE" <%= (room != null && room.getRoomType() == RoomType.SUITE) ? "selected" : "" %>>Executive Suite</option>
                            </select>
                            <% if (isEdit && room != null) { %>
                                <input type="hidden" name="roomType" value='<%= room.getRoomType().name() %>'>
                            <% } %>
                        </div>

                        <!-- Base Price Per Night -->
                        <div class="col-md-4">
                            <label class="form-label fw-semibold">Base Price / Night (Rs.) <span class="text-danger">*</span></label>
                            <input type="number" step="100" min="100" name="basePrice" class="form-control" 
                                   value='<%= (room != null) ? room.getBasePricePerNight() : "18500.00" %>' required>
                        </div>

                        <!-- Max Occupancy -->
                        <div class="col-md-4">
                            <label class="form-label fw-semibold">Max Guests / Occupancy <span class="text-danger">*</span></label>
                            <input type="number" min="1" max="10" name="maxOccupancy" class="form-control" 
                                   value='<%= (room != null) ? room.getMaxOccupancy() : "2" %>' required>
                        </div>

                        <!-- Bed Type -->
                        <div class="col-md-4">
                            <label class="form-label fw-semibold">Bed Configuration</label>
                            <input type="text" name="bedType" class="form-control" 
                                   value='<%= (room != null && room.getBedType() != null) ? room.getBedType() : "King Bed" %>' 
                                   placeholder="e.g. King Bed, Twin Beds">
                        </div>

                        <!-- Availability Status -->
                        <div class="col-md-4">
                            <label class="form-label fw-semibold">Availability</label>
                            <div class="form-check form-switch pt-2">
                                <input class="form-check-input" type="checkbox" name="isAvailable" id="isAvailCheck" 
                                       <%= (room == null || room.isAvailable()) ? "checked" : "" %>>
                                <label class="form-check-label" for="isAvailCheck">Mark Ready for Booking</label>
                            </div>
                        </div>

                        <!-- Balcony & Ocean View Features -->
                        <div class="col-md-6">
                            <div class="form-check">
                                <input class="form-check-input" type="checkbox" name="hasBalcony" id="balconyCheck" 
                                       <%= (room != null && room.isHasBalcony()) ? "checked" : "" %>>
                                <label class="form-check-label fw-semibold" for="balconyCheck">Private Balcony / Terrace</label>
                            </div>
                        </div>
                        <div class="col-md-6">
                            <div class="form-check">
                                <input class="form-check-input" type="checkbox" name="hasOceanView" id="oceanCheck" 
                                       <%= (room != null && room.isHasOceanView()) ? "checked" : "" %>>
                                <label class="form-check-label fw-semibold" for="oceanCheck">Ocean View</label>
                            </div>
                        </div>

                        <!-- Category-Specific Attributes -->
                        <div class="col-12">
                            <div class="p-3 bg-light rounded-3 border">
                                <h6 class="fw-bold text-dark mb-2">Category-Specific Amenities</h6>

                                <!-- Standard Room Fields -->
                                <div id="standardFields">
                                    <div class="form-check">
                                        <input class="form-check-input" type="checkbox" name="hasWorkDesk" id="workDeskCheck" 
                                               <%= (room == null || !(room instanceof StandardRoom) || ((StandardRoom) room).isHasWorkDesk()) ? "checked" : "" %>>
                                        <label class="form-check-label" for="workDeskCheck">Includes Dedicated Work Desk &amp; Ergonomic Chair</label>
                                    </div>
                                </div>

                                <!-- Deluxe Room Fields -->
                                <div id="deluxeFields" style="display: none;">
                                    <div class="row g-2">
                                        <div class="col-md-6">
                                            <div class="form-check">
                                                <input class="form-check-input" type="checkbox" name="hasMiniBar" id="miniBarCheck" 
                                                       <%= (room == null || !(room instanceof DeluxeRoom) || ((DeluxeRoom) room).isHasMiniBar()) ? "checked" : "" %>>
                                                <label class="form-check-label" for="miniBarCheck">Gourmet Stocked Mini-Bar</label>
                                            </div>
                                        </div>
                                        <div class="col-md-6">
                                            <div class="form-check">
                                                <input class="form-check-input" type="checkbox" name="complimentaryBreakfast" id="breakfastCheck" 
                                                       <%= (room == null || !(room instanceof DeluxeRoom) || ((DeluxeRoom) room).isComplimentaryBreakfast()) ? "checked" : "" %>>
                                                <label class="form-check-label" for="breakfastCheck">Complimentary Buffet Breakfast</label>
                                            </div>
                                        </div>
                                    </div>
                                </div>

                                <!-- Suite Room Fields -->
                                <div id="suiteFields" style="display: none;">
                                    <div class="row g-2">
                                        <div class="col-md-4">
                                            <label class="form-label small fw-semibold">Living Area (Sq Ft)</label>
                                            <input type="number" name="livingAreaSquareFeet" class="form-control form-control-sm" 
                                                   value='<%= (room instanceof SuiteRoom) ? ((SuiteRoom) room).getLivingAreaSquareFeet() : 850 %>' min="400">
                                        </div>
                                        <div class="col-md-4 pt-md-4">
                                            <div class="form-check">
                                                <input class="form-check-input" type="checkbox" name="hasJacuzzi" id="jacuzziCheck" 
                                                       <%= (room == null || !(room instanceof SuiteRoom) || ((SuiteRoom) room).isHasJacuzzi()) ? "checked" : "" %>>
                                                <label class="form-check-label" for="jacuzziCheck">Private Heated Jacuzzi</label>
                                            </div>
                                        </div>
                                        <div class="col-md-4 pt-md-4">
                                            <div class="form-check">
                                                <input class="form-check-input" type="checkbox" name="hasButlerService" id="butlerCheck" 
                                                       <%= (room == null || !(room instanceof SuiteRoom) || ((SuiteRoom) room).isHasButlerService()) ? "checked" : "" %>>
                                                <label class="form-check-label" for="butlerCheck">24/7 Butler Service</label>
                                            </div>
                                        </div>
                                    </div>
                                </div>
                            </div>
                        </div>

                        <!-- Description -->
                        <div class="col-12">
                            <label class="form-label fw-semibold">Description &amp; Highlights</label>
                            <textarea name="description" class="form-control" rows="3" 
                                      placeholder="Provide an enticing description of this room..."><%= (room != null && room.getDescription() != null) ? room.getDescription() : "" %></textarea>
                        </div>
                    </div>

                    <hr class="my-4">

                    <div class="d-flex justify-content-end gap-2">
                        <a href="${pageContext.request.contextPath}/rooms?action=list" class="btn btn-outline-secondary px-4">Cancel</a>
                        <button type="submit" class="btn btn-gold px-4">
                            <i class="bi <%= isEdit ? "bi-check-circle" : "bi-save-fill" %> me-1"></i>
                            <%= isEdit ? "Save Changes" : "Save Room to Catalog" %>
                        </button>
                    </div>
                </form>
            </div>
        </div>
    </div>
</main>

<%@ include file="/includes/footer.jsp" %>
