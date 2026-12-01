// Receptionist Dashboard Logic

let cachedDoctors = [];
let cachedPatients = [];

document.addEventListener('DOMContentLoaded', async () => {
    await verifyReceptionistSession();
    // Set default date to today for booking
    const todayStr = new Date().toISOString().split('T')[0];
    document.getElementById('book-appt-date').value = todayStr;
    document.getElementById('recep-appt-date-filter').value = todayStr;

    loadRecepStats();
    loadAppointments();
    loadDoctorsForBooking();
    loadPatients();
    loadBills();
});

// Verify session
async function verifyReceptionistSession() {
    try {
        const res = await fetch('/api/auth/me');
        if (!res.ok) {
            window.location.href = 'login.html?role=receptionist';
            return;
        }
        const data = await res.json();
        if (data.user.role !== 'receptionist' && data.user.role !== 'admin') {
            alert('Access denied: Receptionist role required.');
            window.location.href = 'login.html?role=receptionist';
            return;
        }
        document.getElementById('recep-display-name').textContent = data.user.fullName || data.user.username;
    } catch (err) {
        window.location.href = 'login.html?role=receptionist';
    }
}

// Logout
async function logout() {
    await fetch('/api/auth/logout', { method: 'POST' });
    window.location.href = 'index.html';
}

function showAlert(message, type = 'success') {
    const alertBox = document.getElementById('alert-banner');
    alertBox.className = 'alert ' + (type === 'success' ? 'alert-success' : 'alert-error');
    alertBox.textContent = message;
    alertBox.style.display = 'block';
    setTimeout(() => {
        alertBox.style.display = 'none';
    }, 4000);
}

function switchRecepTab(tabName) {
    document.querySelectorAll('.tab-btn').forEach(btn => btn.classList.remove('active'));
    document.querySelectorAll('.tab-content').forEach(content => content.classList.remove('active'));

    const activeBtn = Array.from(document.querySelectorAll('.tab-btn')).find(b => b.getAttribute('onclick').includes(tabName));
    if (activeBtn) activeBtn.classList.add('active');

    const content = document.getElementById('tab-' + tabName);
    if (content) content.classList.add('active');

    if (tabName === 'appointments') {
        loadAppointments();
    } else if (tabName === 'search') {
        triggerRecepSearchNow();
    } else if (tabName === 'book') {
        loadDoctorsForBooking();
        populatePatientDropdowns();
    } else if (tabName === 'patients') {
        loadPatients();
    } else if (tabName === 'billing') {
        loadBills();
    }
}

function openModal(id) {
    document.getElementById(id).classList.add('active');
}
function closeModal(id) {
    document.getElementById(id).classList.remove('active');
}

// --- STATS ---
async function loadRecepStats() {
    try {
        const res = await fetch('/api/receptionist/stats');
        if (!res.ok) return;
        const data = await res.json();
        document.getElementById('stat-recep-today-appts').textContent = data.todayAppointments;
        document.getElementById('stat-recep-patients').textContent = data.totalPatients;
        document.getElementById('stat-recep-unpaid-bills').textContent = data.unpaidBillsCount;
    } catch (err) {
        console.error(err);
    }
}

// --- APPOINTMENTS ---
async function loadAppointments() {
    const date = document.getElementById('recep-appt-date-filter').value;
    const status = document.getElementById('recep-appt-status-filter').value;

    let url = '/api/receptionist/appointments?';
    if (date) url += `date=${date}&`;
    if (status) url += `status=${status}&`;

    try {
        const res = await fetch(url);
        const list = await res.json();
        const tbody = document.querySelector('#recep-appts-table tbody');

        if (!list || list.length === 0) {
            tbody.innerHTML = '<tr><td colspan="9" style="text-align:center; color:#64748b;">No appointments found.</td></tr>';
            return;
        }

        tbody.innerHTML = list.map(a => {
            const isBooked = a.status === 'BOOKED';
            return `
                <tr>
                    <td>#${a.apptId}</td>
                    <td><strong>${escapeHtml(a.patientName)}</strong></td>
                    <td>${escapeHtml(a.patientPhone || '-')}</td>
                    <td>Dr. ${escapeHtml(a.doctorName)}</td>
                    <td>${escapeHtml(a.deptName || '-')}</td>
                    <td>${a.apptDate}</td>
                    <td>${a.apptTime}</td>
                    <td><span class="status-pill status-${a.status.toLowerCase()}">${a.status}</span></td>
                    <td>
                        ${isBooked ? `
                            <button class="btn btn-secondary btn-sm" onclick='openRescheduleModal(${JSON.stringify(a)})'>Reschedule</button>
                            <button class="btn btn-danger btn-sm" onclick="cancelAppointment(${a.apptId}, '${escapeHtml(a.patientName)}')">Cancel</button>
                        ` : '-'}
                    </td>
                </tr>
            `;
        }).join('');
    } catch (err) {
        console.error(err);
    }
}

function clearApptFilters() {
    document.getElementById('recep-appt-date-filter').value = '';
    document.getElementById('recep-appt-status-filter').value = '';
    loadAppointments();
}

function openRescheduleModal(appt) {
    document.getElementById('reschedule-appt-id').value = appt.apptId;
    document.getElementById('reschedule-patient-name').textContent = appt.patientName;
    document.getElementById('reschedule-date').value = appt.apptDate;
    document.getElementById('reschedule-time').value = appt.apptTime;
    openModal('reschedule-modal');
}

async function handleReschedule(e) {
    e.preventDefault();
    const apptId = document.getElementById('reschedule-appt-id').value;
    const body = {
        apptDate: document.getElementById('reschedule-date').value,
        apptTime: document.getElementById('reschedule-time').value
    };

    try {
        const res = await fetch(`/api/receptionist/appointments/${apptId}/reschedule`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body)
        });
        const data = await res.json();
        if (!res.ok) {
            alert('Cannot reschedule: ' + data.message);
            return;
        }
        closeModal('reschedule-modal');
        showAlert(data.message);
        loadAppointments();
        loadRecepStats();
    } catch (err) {
        alert('Server error rescheduling appointment.');
    }
}

async function cancelAppointment(id, name) {
    if (!confirm(`Cancel appointment #${id} for ${name}?`)) return;
    try {
        const res = await fetch(`/api/receptionist/appointments/${id}/cancel`, { method: 'PUT' });
        const data = await res.json();
        if (!res.ok) {
            alert('Error: ' + data.message);
            return;
        }
        showAlert('Appointment cancelled.');
        loadAppointments();
        loadRecepStats();
    } catch (err) {
        alert('Server error cancelling appointment.');
    }
}

// --- BOOK APPOINTMENT ---
async function loadDoctorsForBooking() {
    try {
        const res = await fetch('/api/receptionist/doctors');
        cachedDoctors = await res.json();
        const sel = document.getElementById('book-doctor-select');
        sel.innerHTML = '<option value="">-- Choose Doctor --</option>' +
            cachedDoctors.map(d => `<option value="${d.doctorId}">Dr. ${escapeHtml(d.fullName)} (${escapeHtml(d.deptName)} - ${escapeHtml(d.specialization || 'General')})</option>`).join('');
    } catch (err) {
        console.error(err);
    }
}

function populatePatientDropdowns() {
    const bookSel = document.getElementById('book-patient-select');
    const billSel = document.getElementById('bill-patient-select');

    const options = '<option value="">-- Choose Patient --</option>' +
        cachedPatients.map(p => `<option value="${p.patientId}">#${p.patientId} - ${escapeHtml(p.fullName)} (${escapeHtml(p.phone || 'No phone')})</option>`).join('');

    if (bookSel) bookSel.innerHTML = options;
    if (billSel) billSel.innerHTML = options;
}

async function handleBookAppointment(e) {
    e.preventDefault();
    const body = {
        patientId: parseInt(document.getElementById('book-patient-select').value),
        doctorId: parseInt(document.getElementById('book-doctor-select').value),
        apptDate: document.getElementById('book-appt-date').value,
        apptTime: document.getElementById('book-appt-time').value
    };

    try {
        const res = await fetch('/api/receptionist/appointments', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body)
        });
        const data = await res.json();
        if (!res.ok) {
            alert('Booking Failed: ' + data.message);
            return;
        }
        showAlert(`Appointment #${data.apptId} booked successfully!`);
        document.getElementById('book-appt-form').reset();
        switchRecepTab('appointments');
        loadRecepStats();
    } catch (err) {
        alert('Server error booking appointment.');
    }
}

// --- PATIENT MANAGEMENT ---
let searchTimer = null;
function searchPatients() {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(() => {
        const q = document.getElementById('recep-patient-search').value.trim();
        loadPatients(q);
    }, 300);
}

async function loadPatients(query = '') {
    try {
        const url = query ? `/api/receptionist/patients?search=${encodeURIComponent(query)}` : '/api/receptionist/patients';
        const res = await fetch(url);
        cachedPatients = await res.json();
        populatePatientDropdowns();

        const tbody = document.querySelector('#recep-patients-table tbody');
        if (!cachedPatients || cachedPatients.length === 0) {
            tbody.innerHTML = '<tr><td colspan="7" style="text-align:center; color:#64748b;">No patients found.</td></tr>';
            return;
        }

        tbody.innerHTML = cachedPatients.map(p => `
            <tr>
                <td>#${p.patientId}</td>
                <td><strong>${escapeHtml(p.fullName)}</strong></td>
                <td>${escapeHtml(p.gender || '-')}</td>
                <td>${p.dob || '-'}</td>
                <td>${escapeHtml(p.phone || '-')}</td>
                <td>${escapeHtml(p.address || '-')}</td>
                <td>
                    <button class="btn btn-secondary btn-sm" onclick='editPatient(${JSON.stringify(p)})'>Edit</button>
                    <button class="btn btn-primary btn-sm" onclick='quickBook(${p.patientId})'>Book</button>
                </td>
            </tr>
        `).join('');
    } catch (err) {
        console.error(err);
    }
}

function quickBook(patientId) {
    switchRecepTab('book');
    document.getElementById('book-patient-select').value = patientId;
}

function openAddPatientModal() {
    document.getElementById('patient-modal-title').textContent = 'Register New Patient';
    document.getElementById('pat-id').value = '';
    document.getElementById('pat-name').value = '';
    document.getElementById('pat-gender').value = 'Male';
    document.getElementById('pat-dob').value = '';
    document.getElementById('pat-phone').value = '';
    document.getElementById('pat-address').value = '';
    openModal('patient-modal');
}

function editPatient(p) {
    document.getElementById('patient-modal-title').textContent = 'Edit Patient: ' + p.fullName;
    document.getElementById('pat-id').value = p.patientId;
    document.getElementById('pat-name').value = p.fullName;
    document.getElementById('pat-gender').value = p.gender || 'Male';
    document.getElementById('pat-dob').value = p.dob || '';
    document.getElementById('pat-phone').value = p.phone || '';
    document.getElementById('pat-address').value = p.address || '';
    openModal('patient-modal');
}

async function savePatient(e) {
    e.preventDefault();
    const id = document.getElementById('pat-id').value;
    const body = {
        fullName: document.getElementById('pat-name').value.trim(),
        gender: document.getElementById('pat-gender').value,
        dob: document.getElementById('pat-dob').value || null,
        phone: document.getElementById('pat-phone').value.trim(),
        address: document.getElementById('pat-address').value.trim()
    };

    if (!body.fullName || body.fullName.length < 2) {
        alert('Validation Error: Patient full name must be at least 2 characters long.');
        return;
    }
    if (body.phone && !/^[0-9]{10}$/.test(body.phone)) {
        alert('Validation Error: Phone number must be exactly 10 digits (digits 0-9 only, e.g. 9876543210).');
        return;
    }

    try {
        const method = id ? 'PUT' : 'POST';
        const url = id ? `/api/receptionist/patients/${id}` : '/api/receptionist/patients';
        const res = await fetch(url, {
            method,
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body)
        });
        const data = await res.json();
        if (!res.ok) {
            alert('Error: ' + data.message);
            return;
        }
        closeModal('patient-modal');
        showAlert(id ? 'Patient updated!' : 'Patient registered!');
        loadPatients();
        loadRecepStats();
    } catch (err) {
        alert('Server error saving patient.');
    }
}

// --- BILLING ---
async function loadBills() {
    const status = document.getElementById('recep-bill-filter').value;
    let url = '/api/receptionist/bills?';
    if (status) url += `status=${status}`;

    try {
        const res = await fetch(url);
        const list = await res.json();
        const tbody = document.querySelector('#recep-bills-table tbody');

        if (!list || list.length === 0) {
            tbody.innerHTML = '<tr><td colspan="8" style="text-align:center; color:#64748b;">No bills found.</td></tr>';
            return;
        }

        tbody.innerHTML = list.map(b => {
            const isUnpaid = b.status === 'UNPAID';
            return `
                <tr>
                    <td>#${b.billId}</td>
                    <td><strong>${escapeHtml(b.patientName)}</strong></td>
                    <td>${escapeHtml(b.patientPhone || '-')}</td>
                    <td>${b.doctorName ? 'Dr. ' + escapeHtml(b.doctorName) : '-'}</td>
                    <td><strong>₹${Number(b.amount).toFixed(2)}</strong></td>
                    <td>${b.billDate}</td>
                    <td><span class="status-pill status-${b.status.toLowerCase()}">${b.status}</span></td>
                    <td>
                        ${isUnpaid ? `
                            <button class="btn btn-success btn-sm" onclick="markPaid(${b.billId})">Mark Paid</button>
                        ` : ''}
                        <button class="btn btn-secondary btn-sm" onclick='viewInvoice(${JSON.stringify(b)})'>View / Print</button>
                    </td>
                </tr>
            `;
        }).join('');
    } catch (err) {
        console.error(err);
    }
}

function openGenerateBillModal() {
    populatePatientDropdowns();
    document.getElementById('bill-form').reset();
    openModal('bill-modal');
}

async function handleGenerateBill(e) {
    e.preventDefault();
    const body = {
        patientId: parseInt(document.getElementById('bill-patient-select').value),
        amount: parseFloat(document.getElementById('bill-amount').value),
        status: document.getElementById('bill-initial-status').value
    };

    try {
        const res = await fetch('/api/receptionist/bills', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body)
        });
        const data = await res.json();
        if (!res.ok) {
            alert('Billing error: ' + data.message);
            return;
        }
        closeModal('bill-modal');
        showAlert(`Bill #${data.billId} generated successfully!`);
        loadBills();
        loadRecepStats();
    } catch (err) {
        alert('Server error generating bill.');
    }
}

async function markPaid(id) {
    if (!confirm(`Mark Bill #${id} as PAID?`)) return;
    try {
        const res = await fetch(`/api/receptionist/bills/${id}/pay`, { method: 'PUT' });
        const data = await res.json();
        if (!res.ok) {
            alert('Error: ' + data.message);
            return;
        }
        showAlert(data.message);
        loadBills();
        loadRecepStats();
    } catch (err) {
        alert('Server error updating bill.');
    }
}

function viewInvoice(b) {
    document.getElementById('inv-bill-id').textContent = 'BILL #' + b.billId;
    document.getElementById('inv-date').textContent = 'Date: ' + b.billDate;
    document.getElementById('inv-patient-name').textContent = b.patientName;
    document.getElementById('inv-patient-phone').textContent = b.patientPhone || 'N/A';
    document.getElementById('inv-doctor-name').textContent = b.doctorName ? 'Dr. ' + b.doctorName : 'General Consultation';

    const statusEl = document.getElementById('inv-status');
    statusEl.textContent = b.status;
    statusEl.className = 'status-pill status-' + b.status.toLowerCase();

    const formattedAmount = '₹' + Number(b.amount).toFixed(2);
    document.getElementById('inv-amount').textContent = formattedAmount;
    document.getElementById('inv-total').textContent = formattedAmount;

    openModal('invoice-modal');
}

function escapeHtml(str) {
    if (!str) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

// --- RECEPTIONIST UNIVERSAL SEARCH ---
let activeRecepSearchType = 'all';
let recepSearchTimer = null;

function setRecepSearchType(type, btnElement) {
    activeRecepSearchType = type;
    document.querySelectorAll('#tab-search .search-pill-btn').forEach(btn => btn.classList.remove('active'));
    if (btnElement) btnElement.classList.add('active');

    const label = document.getElementById('recep-search-input-label');
    const input = document.getElementById('recep-universal-search-input');

    if (type === 'patient') {
        label.textContent = '2. Enter Patient ID or Full Name / Phone:';
        input.placeholder = 'e.g. 101 or John or 9876543210...';
    } else if (type === 'doctor') {
        label.textContent = '2. Enter Doctor ID or Name / Specialization:';
        input.placeholder = 'e.g. 1 or Dr. Sharma or Cardiology...';
    } else if (type === 'appointment') {
        label.textContent = '2. Enter Appointment ID or Patient Name:';
        input.placeholder = 'e.g. 201 or Patient Name...';
    } else if (type === 'bill') {
        label.textContent = '2. Enter Bill ID or Patient Name:';
        input.placeholder = 'e.g. 501 or Patient Name...';
    } else {
        label.textContent = '2. Enter Search Term or ID:';
        input.placeholder = 'Type Patient ID, Name, Doctor Name, Phone...';
    }

    input.focus();
    triggerRecepSearchNow();
}

function triggerRecepSearchDebounced() {
    clearTimeout(recepSearchTimer);
    recepSearchTimer = setTimeout(() => {
        triggerRecepSearchNow();
    }, 300);
}

function clearRecepSearch() {
    document.getElementById('recep-universal-search-input').value = '';
    triggerRecepSearchNow();
}

async function triggerRecepSearchNow() {
    const input = document.getElementById('recep-universal-search-input');
    if (!input) return;
    const query = input.value.trim();
    const resultsContainer = document.getElementById('recep-universal-search-results');
    const statusText = document.getElementById('recep-search-status-text');
    const countBadge = document.getElementById('recep-search-count-badge');

    statusText.textContent = 'Searching...';

    try {
        const url = `/api/search?type=${encodeURIComponent(activeRecepSearchType)}&query=${encodeURIComponent(query)}`;
        const res = await fetch(url);
        if (!res.ok) {
            statusText.textContent = 'Search failed.';
            return;
        }
        const data = await res.json();

        countBadge.style.display = 'inline-block';
        countBadge.textContent = `${data.length} match${data.length === 1 ? '' : 'es'}`;
        statusText.textContent = query
            ? `Showing results for "${escapeHtml(query)}" in ${activeRecepSearchType.toUpperCase()}`
            : `Showing all records in ${activeRecepSearchType.toUpperCase()}`;

        if (data.length === 0) {
            resultsContainer.innerHTML = `
                <div style="text-align:center; padding:40px; color:var(--gray);">
                    <h4>No matching records found</h4>
                    <p style="font-size:13px; margin-top:4px;">Try searching with a different ID, Name, or select "All Records".</p>
                </div>
            `;
            return;
        }

        resultsContainer.innerHTML = data.map(item => {
            const badgeColor =
                item.entityType === 'DOCTOR' ? '#1d4ed8' :
                item.entityType === 'PATIENT' ? '#047857' :
                item.entityType === 'RECEPTIONIST' ? '#b45309' :
                item.entityType === 'APPOINTMENT' ? '#7c3aed' : '#0284c7';

            const badgeBg =
                item.entityType === 'DOCTOR' ? '#dbeafe' :
                item.entityType === 'PATIENT' ? '#d1fae5' :
                item.entityType === 'RECEPTIONIST' ? '#fef3c7' :
                item.entityType === 'APPOINTMENT' ? '#ede9fe' : '#e0f2fe';

            let actionButtons = '';
            if (item.entityType === 'PATIENT') {
                actionButtons = `
                    <button class="btn btn-secondary btn-sm" onclick='editPatient(${JSON.stringify(item.raw)})'>Edit</button>
                    <button class="btn btn-primary btn-sm" onclick='quickBook(${item.id})'>Book Appt</button>
                `;
            } else if (item.entityType === 'APPOINTMENT') {
                actionButtons = `<button class="btn btn-secondary btn-sm" onclick="switchRecepTab('appointments')">Go to Appointments</button>`;
            } else if (item.entityType === 'BILL') {
                actionButtons = `<button class="btn btn-secondary btn-sm" onclick='viewInvoice(${JSON.stringify(item.raw)})'>View Invoice</button>`;
            }

            return `
                <div class="search-result-card">
                    <div class="search-result-main">
                        <h4>
                            <span style="font-size:11px; font-weight:700; padding:2px 8px; border-radius:12px; background:${badgeBg}; color:${badgeColor};">
                                ${item.entityType}
                            </span>
                            ${escapeHtml(item.title)}
                        </h4>
                        <p><strong>Details:</strong> ${escapeHtml(item.subtitle)}</p>
                        ${item.phone && item.phone !== '-' ? `<p><strong>Phone:</strong> ${escapeHtml(item.phone)}</p>` : ''}
                        ${item.email && item.email !== '-' ? `<p><strong>Email:</strong> ${escapeHtml(item.email)}</p>` : ''}
                        ${item.address && item.address !== '-' ? `<p><strong>Address:</strong> ${escapeHtml(item.address)}</p>` : ''}
                    </div>
                    <div class="search-result-meta">
                        <span class="badge" style="background:#f1f5f9; color:#475569;">${escapeHtml(item.badge || '')}</span>
                        <div style="margin-top:6px;">
                            ${actionButtons}
                        </div>
                    </div>
                </div>
            `;
        }).join('');
    } catch (err) {
        console.error(err);
        statusText.textContent = 'Server error during search.';
    }
}
