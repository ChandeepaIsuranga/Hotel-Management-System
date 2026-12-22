<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    String successMsg = request.getParameter("success");
    if (successMsg == null || successMsg.trim().isEmpty()) {
        successMsg = (String) request.getAttribute("successMessage");
    }

    String errorMsg = request.getParameter("error");
    if (errorMsg == null || errorMsg.trim().isEmpty()) {
        errorMsg = (String) request.getAttribute("errorMessage");
    }
%>

<% if (successMsg != null && !successMsg.trim().isEmpty()) { %>
    <div class="alert alert-success alert-dismissible fade show shadow-sm d-flex align-items-center" role="alert">
        <i class="bi bi-check-circle-fill fs-5 me-2 text-success"></i>
        <div><strong>Success:</strong> <%= successMsg %></div>
        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
    </div>
<% } %>

<% if (errorMsg != null && !errorMsg.trim().isEmpty()) { %>
    <div class="alert alert-danger alert-dismissible fade show shadow-sm d-flex align-items-center" role="alert">
        <i class="bi bi-exclamation-triangle-fill fs-5 me-2 text-danger"></i>
        <div><strong>Error:</strong> <%= errorMsg %></div>
        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
    </div>
<% } %>
