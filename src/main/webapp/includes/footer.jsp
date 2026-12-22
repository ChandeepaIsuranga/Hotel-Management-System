<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<footer class="hotel-footer mt-auto no-print">
    <div class="container-fluid px-lg-5">
        <div class="row g-3 align-items-center">
            <div class="col-md-6 text-center text-md-start">
                <h5 class="hotel-brand text-white mb-1">Grand Horizon Luxury Resort</h5>
                <p class="text-secondary small mb-0">
                    100 Galle Face Ocean Drive, Colombo 03, Sri Lanka &bull; Tel: +94 (11) 234-5678
                </p>
            </div>
            <div class="col-md-6 text-center text-md-end">
                <div class="d-inline-flex flex-wrap gap-2 justify-content-center justify-content-md-end text-white-50 small">
                    <span class="badge bg-secondary">Luxury Accommodations</span>
                    <span class="badge bg-secondary">Instant Online Reservations</span>
                    <span class="badge bg-secondary">24/7 Guest Concierge</span>
                </div>
            </div>
        </div>
        <hr class="border-secondary my-3 opacity-25">
        <div class="row align-items-center small text-secondary">
            <div class="col-md-6 text-center text-md-start">
                &copy; 2026 Grand Horizon Luxury Resort. All rights reserved.
            </div>
            <div class="col-md-6 text-center text-md-end">
                Hotel Room Reservation &amp; Management System
            </div>
        </div>
    </div>
</footer>

<!-- Reusable Confirmation Modal -->
<div class="modal fade" id="confirmActionModal" tabindex="-1" aria-labelledby="confirmActionModalLabel" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content border-0 shadow-lg">
            <div class="modal-header bg-light">
                <h5 class="modal-title fw-bold text-dark" id="confirmActionModalLabel">
                    <i class="bi bi-exclamation-triangle-fill text-warning me-2"></i>Confirm Action
                </h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
            </div>
            <div class="modal-body py-4">
                <p id="confirmActionMessage" class="mb-0 text-secondary">Are you sure you want to proceed?</p>
            </div>
            <div class="modal-footer bg-light border-0">
                <button type="button" class="btn btn-outline-secondary btn-sm px-3" data-bs-dismiss="modal">Cancel</button>
                <a href="#" id="confirmActionProceedBtn" class="btn btn-danger btn-sm px-4 fw-semibold">Confirm &amp; Proceed</a>
            </div>
        </div>
    </div>
</div>

<!-- Bootstrap 5 Bundle with Popper -->
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/js/bootstrap.bundle.min.js"></script>
<!-- Guaranteed Global Helpers (Independent of Browser Cache) -->
<script>
window.togglePassword = function(inputId, btn) {
    var input = document.getElementById(inputId);
    if (!input) return;
    var isHidden = (input.type === 'password');
    input.type = isHidden ? 'text' : 'password';
    if (btn) {
        var icon = btn.querySelector('i');
        if (icon) {
            icon.className = isHidden ? 'bi bi-eye-slash' : 'bi bi-eye';
        }
        btn.setAttribute('aria-label', isHidden ? 'Hide password' : 'Show password');
    }
};
</script>
<!-- Application Custom Scripts (with cache-busting) -->
<script src="${pageContext.request.contextPath}/js/app.js?v=20261216"></script>
</body>
</html>
