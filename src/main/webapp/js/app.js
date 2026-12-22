/**
 * Grand Horizon Hotel - Client-Side Application Scripts
 * Provides responsive UI behaviors, dynamic date & price calculations,
 * polymorphic room form toggling, password visibility toggles, and confirmation modals.
 */

document.addEventListener('DOMContentLoaded', function () {
    // 1. Auto-dismiss flash alerts after 5 seconds
    setTimeout(function () {
        var alerts = document.querySelectorAll('.alert-dismissible');
        alerts.forEach(function (alert) {
            if (typeof bootstrap !== 'undefined' && bootstrap.Alert) {
                var bsAlert = bootstrap.Alert.getOrCreateInstance(alert);
                if (bsAlert) {
                    bsAlert.close();
                }
            }
        });
    }, 5000);

    // 2. Dynamic Room Form Type Field Toggling
    var roomTypeSelect = document.getElementById('roomTypeSelect');
    if (roomTypeSelect) {
        function updateRoomTypeFields() {
            var selectedType = roomTypeSelect.value.toUpperCase();
            var standardFields = document.getElementById('standardFields');
            var deluxeFields = document.getElementById('deluxeFields');
            var suiteFields = document.getElementById('suiteFields');

            if (standardFields) standardFields.style.display = (selectedType === 'STANDARD') ? 'block' : 'none';
            if (deluxeFields) deluxeFields.style.display = (selectedType === 'DELUXE') ? 'block' : 'none';
            if (suiteFields) suiteFields.style.display = (selectedType === 'SUITE') ? 'block' : 'none';
        }

        roomTypeSelect.addEventListener('change', updateRoomTypeFields);
        updateRoomTypeFields();
    }

    // 3. Dynamic Reservation Stay & Price Estimation
    var checkInInput = document.getElementById('checkInDate');
    var checkOutInput = document.getElementById('checkOutDate');
    var roomSelect = document.getElementById('roomSelect');
    var guestCountInput = document.getElementById('numberOfGuests');
    var guestUsernameSelect = document.getElementById('guestUsernameSelect');
    var stayNightsDisplay = document.getElementById('stayNightsDisplay');
    var estimatedPriceDisplay = document.getElementById('estimatedPriceDisplay');

    function calculateStayEstimate() {
        if (!checkInInput || !checkOutInput || !stayNightsDisplay) return;

        var inVal = checkInInput.value;
        var outVal = checkOutInput.value;

        if (inVal && outVal) {
            var dIn = new Date(inVal);
            var dOut = new Date(outVal);
            var diffTime = dOut - dIn;
            var diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24));

            if (diffDays > 0) {
                stayNightsDisplay.textContent = diffDays + ' night(s)';
                stayNightsDisplay.classList.remove('text-danger');

                if (roomSelect && estimatedPriceDisplay) {
                    var selectedOpt = roomSelect.options[roomSelect.selectedIndex];
                    if (!selectedOpt || !selectedOpt.value) {
                        estimatedPriceDisplay.textContent = 'Select a room';
                        return;
                    }
                    var baseRate = parseFloat(selectedOpt.getAttribute('data-price') || 0);
                    var roomType = selectedOpt.getAttribute('data-type') || 'STANDARD';
                    var guests = parseInt(guestCountInput ? guestCountInput.value : 1) || 1;

                    var nightly = baseRate;
                    if (roomType === 'DELUXE' && selectedOpt.getAttribute('data-ocean') === 'true') {
                        nightly += 3500.0;
                    }
                    if (roomType === 'SUITE') {
                        nightly += 12500.0;
                    }
                    if (guests > 2) {
                        nightly += (guests - 2) * 3000.0;
                    }

                    // Apply guest loyalty discount if attribute present
                    var discountRate = 0.0;
                    if (guestUsernameSelect) {
                        if (guestUsernameSelect.tagName === 'SELECT') {
                            var gOpt = guestUsernameSelect.options[guestUsernameSelect.selectedIndex];
                            if (gOpt) discountRate = parseFloat(gOpt.getAttribute('data-discount') || 0);
                        } else {
                            discountRate = parseFloat(guestUsernameSelect.getAttribute('data-discount') || 0);
                        }
                    }

                    var total = nightly * diffDays * (1.0 - discountRate);
                    total = Math.round(total * 100) / 100;
                    estimatedPriceDisplay.textContent = 'Rs. ' + total.toLocaleString('en-US', {
                        minimumFractionDigits: 2,
                        maximumFractionDigits: 2
                    });
                }
            } else {
                stayNightsDisplay.textContent = 'Invalid Dates (Check-out must be after check-in)';
                stayNightsDisplay.classList.add('text-danger');
                if (estimatedPriceDisplay) estimatedPriceDisplay.textContent = 'Rs. 0.00';
            }
        }
    }

    if (checkInInput && checkOutInput) {
        checkInInput.addEventListener('change', calculateStayEstimate);
        checkOutInput.addEventListener('change', calculateStayEstimate);
        if (roomSelect) roomSelect.addEventListener('change', calculateStayEstimate);
        if (guestCountInput) guestCountInput.addEventListener('input', calculateStayEstimate);
        if (guestUsernameSelect && guestUsernameSelect.tagName === 'SELECT') {
            guestUsernameSelect.addEventListener('change', calculateStayEstimate);
        }
        calculateStayEstimate();
    }
});

/**
 * Toggle password field visibility
 */
function togglePassword(inputId, btn) {
    var input = document.getElementById(inputId);
    if (!input) return;
    var icon = btn ? btn.querySelector('i') : null;
    if (input.type === 'password') {
        input.type = 'text';
        if (icon) {
            icon.classList.remove('bi-eye');
            icon.classList.add('bi-eye-slash');
        }
    } else {
        input.type = 'password';
        if (icon) {
            icon.classList.remove('bi-eye-slash');
            icon.classList.add('bi-eye');
        }
    }
}

/**
 * Universal deletion / action confirmation modal helper
 */
function confirmAction(message, redirectUrl) {
    var modalEl = document.getElementById('confirmActionModal');
    if (modalEl && typeof bootstrap !== 'undefined' && bootstrap.Modal) {
        var msgEl = document.getElementById('confirmActionMessage');
        var btnEl = document.getElementById('confirmActionProceedBtn');
        if (msgEl) msgEl.textContent = message;
        if (btnEl) btnEl.setAttribute('href', redirectUrl);
        var modal = bootstrap.Modal.getOrCreateInstance(modalEl);
        modal.show();
    } else if (confirm(message)) {
        window.location.href = redirectUrl;
    }
}
