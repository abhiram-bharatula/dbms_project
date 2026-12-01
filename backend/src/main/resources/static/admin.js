// Admin Dashboard Logic

let departmentsCache = [];

document.addEventListener('DOMContentLoaded', async () => {
    // Check session
    await verifyAdminSession();
    // Load initial data
    loadStats();
    loadOverviewAppointments();
    loadDepartments();
    loadDoctors();
    loadReceptionists();
    loadPatients();
    loadAdminAppointments();
    loadAdminBills();
});

// Verify session and role
async function verifyAdminSession() {
    try {
        const res = await fetch('/api/auth/me');
        if (!res.ok) {
            window.location.href = 'login.html?role=admin';
            return;
        }
        const data = await res.json();
        if (data.user.role !== 'admin') {
            alert('Access denied: Admin role required.');
            window.location.href = 'login.html?role=admin';
            return;
        }
        document.getElementById('current-user-name').textContent = data.user.fullName || data.user.username;
    } catch (err) {
        window.location.href = 'login.html?role=admin';
    }
}

// Logout
async function logout() {
    await fetch('/api/auth/logout', { method: 'POST' });
    window.location.href = 'index.html';
}

// Notification Alert
function showAlert(message, type = 'success') {
    const alertBox = document.getElementById('alert-banner');
    alertBox.className = 'alert ' + (type === 'success' ? 'alert-success' : 'alert-error');
    alertBox.textContent = message;
    alertBox.style.display = 'block';
    setTimeout(() => {
        alertBox.style.display = 'none';
    }, 4000);
}

// Tab Switching
function switchTab(tabName) {
    document.querySelectorAll('.tab-btn').forEach(btn => btn.classList.remove('active'));
    document.querySelectorAll('.tab-content').forEach(content => content.classList.remove('active'));

    const activeBtn = Array.from(document.querySelectorAll('.tab-btn')).find(b => b.getAttribute('onclick').includes(tabName));
    if (activeBtn) activeBtn.classList.add('active');

    const content = document.getElementById('tab-' + tabName);
    if (content) content.classList.add('active');

    if (tabName === 'overview') {
        loadStats();
        loadOverviewAppointments();
    } else if (tabName === 'search') {
        triggerUniversalSearchNow();
    } else if (tabName === 'doctors') {
        loadDoctors();
    } else if (tabName === 'departments') {
        loadDepartments();
    } else if (tabName === 'receptionists') {
        loadReceptionists();
    } else if (tabName === 'patients') {
        loadPatients();
    } else if (tabName === 'appointments') {
        loadAdminAppointments();
    } else if (tabName === 'billing') {
        loadAdminBills();
    }
}

// Modal helpers
function openModal(id) {
    document.getElementById(id).classList.add('active');
}
function closeModal(id) {
    document.getElementById(id).classList.remove('active');
}

// --- OVERVIEW STATS ---
async function loadStats() {
    try {
        const res = await fetch('/api/admin/stats');
        if (!res.ok) return;
        const data = await res.json();
        document.getElementById('stat-patients').textContent = data.totalPatients;
        document.getElementById('stat-doctors').textContent = data.totalDoctors;
        document.getElementById('stat-receptionists').textContent = data.totalReceptionists;
        document.getElementById('stat-appointments').textContent = data.totalAppointments;
        document.getElementById('stat-today-appointments').textContent = data.todayAppointments;
        document.getElementById('stat-revenue').textContent = '₹' + Number(data.totalBillingAmount).toLocaleString('en-IN', { minimumFractionDigits: 2 });
    } catch (err) {
        console.error('Failed to load stats', err);
    }
}

async function loadOverviewAppointments() {
    try {
        const res = await fetch('/api/admin/appointments');
        const list = await res.json();
        const tbody = document.querySelector('#overview-appts-table tbody');
        if (!list || list.length === 0) {
            tbody.innerHTML = '<tr><td colspan="7" style="text-align:center; color:#64748b;">No recent appointments found.</td></tr>';
            return;
        }
        tbody.innerHTML = list.slice(0, 5).map(a => `
            <tr>
                <td>#${a.apptId}</td>
                <td><strong>${escapeHtml(a.patientName)}</strong></td>
                <td>Dr. ${escapeHtml(a.doctorName)}</td>
                <td>${escapeHtml(a.deptName || '-')}</td>
                <td>${a.apptDate}</td>
                <td>${a.apptTime}</td>
                <td><span class="status-pill status-${a.status.toLowerCase()}">${a.status}</span></td>
            </tr>
        `).join('');
    } catch (err) {
        console.error(err);
    }
}

// --- DOCTORS ---
async function loadDoctors() {
    try {
        const res = await fetch('/api/admin/doctors');
        const list = await res.json();
        const tbody = document.querySelector('#doctors-table tbody');
        if (!list || list.length === 0) {
            tbody.innerHTML = '<tr><td colspan="8" style="text-align:center; color:#64748b;">No doctors registered yet. Click "+ Add New Doctor" above.</td></tr>';
            return;
        }
        tbody.innerHTML = list.map(d => `
            <tr>
                <td>#${d.doctorId}</td>
                <td><strong>${escapeHtml(d.fullName)}</strong></td>
                <td><code>${escapeHtml(d.username)}</code></td>
                <td>${escapeHtml(d.deptName || '-')}</td>
                <td>${escapeHtml(d.specialization || '-')}</td>
                <td>${escapeHtml(d.phone || '-')}</td>
                <td>${escapeHtml(d.email || '-')}</td>
                <td>
                    <button class="btn btn-secondary btn-sm" onclick='editDoctor(${JSON.stringify(d)})'>Edit</button>
                    <button class="btn btn-danger btn-sm" onclick="deleteDoctor(${d.doctorId}, '${escapeHtml(d.fullName)}')">Delete</button>
                </td>
            </tr>
        `).join('');
    } catch (err) {
        console.error(err);
    }
}

function openAddDoctorModal() {
    document.getElementById('doctor-modal-title').textContent = 'Add New Doctor';
    document.getElementById('doc-id').value = '';
    document.getElementById('doc-name').value = '';
    document.getElementById('doc-username').value = '';
    document.getElementById('doc-username').disabled = false;
    document.getElementById('doc-password').value = '';
    document.getElementById('doc-password').required = true;
    document.getElementById('doc-pass-help').style.display = 'none';
    document.getElementById('doc-spec').value = '';
    document.getElementById('doc-phone').value = '';
    document.getElementById('doc-email').value = '';
    populateDeptDropdown('doc-dept', '');
    openModal('doctor-modal');
}

function editDoctor(d) {
    document.getElementById('doctor-modal-title').textContent = 'Edit Doctor: ' + d.fullName;
    document.getElementById('doc-id').value = d.doctorId;
    document.getElementById('doc-name').value = d.fullName;
    document.getElementById('doc-username').value = d.username;
    document.getElementById('doc-username').disabled = false;
    document.getElementById('doc-password').value = '';
    document.getElementById('doc-password').required = false;
    document.getElementById('doc-pass-help').style.display = 'block';
    document.getElementById('doc-spec').value = d.specialization || '';
    document.getElementById('doc-phone').value = d.phone || '';
    document.getElementById('doc-email').value = d.email || '';
    populateDeptDropdown('doc-dept', d.deptId);
    openModal('doctor-modal');
}

async function saveDoctor(e) {
    e.preventDefault();
    const id = document.getElementById('doc-id').value;
    const body = {
        fullName: document.getElementById('doc-name').value.trim(),
        username: document.getElementById('doc-username').value.trim(),
        deptId: parseInt(document.getElementById('doc-dept').value),
        specialization: document.getElementById('doc-spec').value.trim(),
        phone: document.getElementById('doc-phone').value.trim(),
        email: document.getElementById('doc-email').value.trim()
    };
    const pass = document.getElementById('doc-password').value.trim();
    if (pass) body.password = pass;

    if (!body.fullName || body.fullName.length < 2) {
        alert('Validation Error: Doctor full name must be at least 2 characters long.');
        return;
    }
    if (!body.username || body.username.length < 3) {
        alert('Validation Error: Username must be at least 3 characters long.');
        return;
    }
    if (body.phone && !/^[0-9]{10}$/.test(body.phone)) {
        alert('Validation Error: Phone number must be exactly 10 digits (digits 0-9 only, e.g. 9876543210).');
        return;
    }
    if (body.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(body.email)) {
        alert('Validation Error: Please enter a valid email address.');
        return;
    }

    try {
        const method = id ? 'PUT' : 'POST';
        const url = id ? `/api/admin/doctors/${id}` : '/api/admin/doctors';
        const res = await fetch(url, {
            method,
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body)
        });
        const data = await res.json();
        if (!res.ok) {
            alert('Error: ' + (data.message || 'Failed to save doctor.'));
            return;
        }
        closeModal('doctor-modal');
        showAlert(id ? 'Doctor updated successfully!' : 'Doctor created successfully!');
        loadDoctors();
        loadStats();
    } catch (err) {
        alert('Server error saving doctor.');
    }
}

async function deleteDoctor(id, name) {
    if (!confirm(`Are you sure you want to remove doctor "${name}"? This requires no active appointments exist.`)) return;
    try {
        const res = await fetch(`/api/admin/doctors/${id}`, { method: 'DELETE' });
        const data = await res.json();
        if (!res.ok) {
            alert('Error: ' + data.message);
            return;
        }
        showAlert('Doctor removed successfully!');
        loadDoctors();
        loadStats();
    } catch (err) {
        alert('Failed to delete doctor.');
    }
}

// --- DEPARTMENTS ---
async function loadDepartments() {
    try {
        const res = await fetch('/api/admin/departments');
        departmentsCache = await res.json();
        const tbody = document.querySelector('#departments-table tbody');
        if (!departmentsCache || departmentsCache.length === 0) {
            tbody.innerHTML = '<tr><td colspan="5" style="text-align:center; color:#64748b;">No departments found.</td></tr>';
            return;
        }
        tbody.innerHTML = departmentsCache.map(dept => `
            <tr>
                <td>#${dept.deptId}</td>
                <td><strong>${escapeHtml(dept.deptName)}</strong></td>
                <td>${escapeHtml(dept.description || '-')}</td>
                <td><span class="badge" style="background:#eff6ff; color:#2563eb;">${dept.doctorCount} Doctors</span></td>
                <td>
                    <button class="btn btn-secondary btn-sm" onclick='editDept(${JSON.stringify(dept)})'>Edit</button>
                    <button class="btn btn-danger btn-sm" onclick="deleteDept(${dept.deptId}, '${escapeHtml(dept.deptName)}')">Delete</button>
                </td>
            </tr>
        `).join('');
    } catch (err) {
        console.error(err);
    }
}

function populateDeptDropdown(selectId, selectedId) {
    const sel = document.getElementById(selectId);
    sel.innerHTML = '<option value="">Select Department</option>' +
        departmentsCache.map(d => `<option value="${d.deptId}" ${d.deptId === selectedId ? 'selected' : ''}>${escapeHtml(d.deptName)}</option>`).join('');
}

function openAddDeptModal() {
    document.getElementById('dept-modal-title').textContent = 'Add Department';
    document.getElementById('dept-id').value = '';
    document.getElementById('dept-name').value = '';
    document.getElementById('dept-desc').value = '';
    openModal('dept-modal');
}

function editDept(dept) {
    document.getElementById('dept-modal-title').textContent = 'Edit Department: ' + dept.deptName;
    document.getElementById('dept-id').value = dept.deptId;
    document.getElementById('dept-name').value = dept.deptName;
    document.getElementById('dept-desc').value = dept.description || '';
    openModal('dept-modal');
}

async function saveDepartment(e) {
    e.preventDefault();
    const id = document.getElementById('dept-id').value;
    const body = {
        deptName: document.getElementById('dept-name').value.trim(),
        description: document.getElementById('dept-desc').value.trim()
    };
    try {
        const method = id ? 'PUT' : 'POST';
        const url = id ? `/api/admin/departments/${id}` : '/api/admin/departments';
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
        closeModal('dept-modal');
        showAlert(id ? 'Department updated!' : 'Department created!');
        loadDepartments();
    } catch (err) {
        alert('Server error saving department.');
    }
}

async function deleteDept(id, name) {
    if (!confirm(`Are you sure you want to delete department "${name}"?`)) return;
    try {
        const res = await fetch(`/api/admin/departments/${id}`, { method: 'DELETE' });
        const data = await res.json();
        if (!res.ok) {
            alert('Cannot delete: ' + data.message);
            return;
        }
        showAlert('Department deleted.');
        loadDepartments();
    } catch (err) {
        alert('Failed to delete department.');
    }
}

// --- RECEPTIONISTS ---
async function loadReceptionists() {
    try {
        const res = await fetch('/api/admin/receptionists');
        const list = await res.json();
        const tbody = document.querySelector('#receptionists-table tbody');
        if (!list || list.length === 0) {
            tbody.innerHTML = '<tr><td colspan="6" style="text-align:center; color:#64748b;">No receptionists added yet. Click "+ Add Receptionist" above.</td></tr>';
            return;
        }
        tbody.innerHTML = list.map(r => `
            <tr>
                <td>#${r.recepId}</td>
                <td><strong>${escapeHtml(r.fullName)}</strong></td>
                <td><code>${escapeHtml(r.username)}</code></td>
                <td>${escapeHtml(r.phone || '-')}</td>
                <td>${escapeHtml(r.email || '-')}</td>
                <td>
                    <button class="btn btn-secondary btn-sm" onclick='editRecep(${JSON.stringify(r)})'>Edit</button>
                    <button class="btn btn-danger btn-sm" onclick="deleteRecep(${r.recepId}, '${escapeHtml(r.fullName)}')">Delete</button>
                </td>
            </tr>
        `).join('');
    } catch (err) {
        console.error(err);
    }
}

function openAddRecepModal() {
    document.getElementById('recep-modal-title').textContent = 'Add Receptionist';
    document.getElementById('recep-id').value = '';
    document.getElementById('recep-name').value = '';
    document.getElementById('recep-username').value = '';
    document.getElementById('recep-password').value = '';
    document.getElementById('recep-password').required = true;
    document.getElementById('recep-pass-help').style.display = 'none';
    document.getElementById('recep-phone').value = '';
    document.getElementById('recep-email').value = '';
    openModal('recep-modal');
}

function editRecep(r) {
    document.getElementById('recep-modal-title').textContent = 'Edit Receptionist: ' + r.fullName;
    document.getElementById('recep-id').value = r.recepId;
    document.getElementById('recep-name').value = r.fullName;
    document.getElementById('recep-username').value = r.username;
    document.getElementById('recep-password').value = '';
    document.getElementById('recep-password').required = false;
    document.getElementById('recep-pass-help').style.display = 'block';
    document.getElementById('recep-phone').value = r.phone || '';
    document.getElementById('recep-email').value = r.email || '';
    openModal('recep-modal');
}

async function saveReceptionist(e) {
    e.preventDefault();
    const id = document.getElementById('recep-id').value;
    const body = {
        fullName: document.getElementById('recep-name').value.trim(),
        username: document.getElementById('recep-username').value.trim(),
        phone: document.getElementById('recep-phone').value.trim(),
        email: document.getElementById('recep-email').value.trim()
    };
    const pass = document.getElementById('recep-password').value.trim();
    if (pass) body.password = pass;

    if (!body.fullName || body.fullName.length < 2) {
        alert('Validation Error: Receptionist full name must be at least 2 characters long.');
        return;
    }
    if (!body.username || body.username.length < 3) {
        alert('Validation Error: Username must be at least 3 characters long.');
        return;
    }
    if (body.phone && !/^[0-9]{10}$/.test(body.phone)) {
        alert('Validation Error: Phone number must be exactly 10 digits (digits 0-9 only, e.g. 9876543210).');
        return;
    }
    if (body.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(body.email)) {
        alert('Validation Error: Please enter a valid email address.');
        return;
    }

    try {
        const method = id ? 'PUT' : 'POST';
        const url = id ? `/api/admin/receptionists/${id}` : '/api/admin/receptionists';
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
        closeModal('recep-modal');
        showAlert(id ? 'Receptionist updated!' : 'Receptionist registered!');
        loadReceptionists();
        loadStats();
    } catch (err) {
        alert('Server error saving receptionist.');
    }
}

async function deleteRecep(id, name) {
    if (!confirm(`Are you sure you want to remove receptionist "${name}"?`)) return;
    try {
        const res = await fetch(`/api/admin/receptionists/${id}`, { method: 'DELETE' });
        const data = await res.json();
        if (!res.ok) {
            alert('Error: ' + data.message);
            return;
        }
        showAlert('Receptionist removed.');
        loadReceptionists();
        loadStats();
    } catch (err) {
        alert('Failed to delete receptionist.');
    }
}

// --- PATIENTS ---
let searchDebounceTimeout = null;
function searchPatients() {
    clearTimeout(searchDebounceTimeout);
    searchDebounceTimeout = setTimeout(() => {
        const query = document.getElementById('patient-search-input').value.trim();
        loadPatients(query);
    }, 300);
}

async function loadPatients(query = '') {
    try {
        const url = query ? `/api/admin/patients?search=${encodeURIComponent(query)}` : '/api/admin/patients';
        const res = await fetch(url);
        const list = await res.json();
        const tbody = document.querySelector('#patients-table tbody');
        if (!list || list.length === 0) {
            tbody.innerHTML = '<tr><td colspan="7" style="text-align:center; color:#64748b;">No patients found matching query.</td></tr>';
            return;
        }
        tbody.innerHTML = list.map(p => `
            <tr>
                <td>#${p.patientId}</td>
                <td><strong>${escapeHtml(p.fullName)}</strong></td>
                <td>${escapeHtml(p.gender || '-')}</td>
                <td>${p.dob || '-'}</td>
                <td>${escapeHtml(p.phone || '-')}</td>
                <td>${escapeHtml(p.address || '-')}</td>
                <td>
                    <button class="btn btn-secondary btn-sm" onclick='editPatient(${JSON.stringify(p)})'>Edit</button>
                </td>
            </tr>
        `).join('');
    } catch (err) {
        console.error(err);
    }
}

function openAddPatientModal() {
    document.getElementById('patient-modal-title').textContent = 'Register New Patient';
    document.getElementById('patient-id').value = '';
    document.getElementById('patient-name').value = '';
    document.getElementById('patient-gender').value = 'Male';
    document.getElementById('patient-dob').value = '';
    document.getElementById('patient-phone').value = '';
    document.getElementById('patient-address').value = '';
    openModal('patient-modal');
}

function editPatient(p) {
    document.getElementById('patient-modal-title').textContent = 'Edit Patient: ' + p.fullName;
    document.getElementById('patient-id').value = p.patientId;
    document.getElementById('patient-name').value = p.fullName;
    document.getElementById('patient-gender').value = p.gender || 'Male';
    document.getElementById('patient-dob').value = p.dob || '';
    document.getElementById('patient-phone').value = p.phone || '';
    document.getElementById('patient-address').value = p.address || '';
    openModal('patient-modal');
}

async function savePatient(e) {
    e.preventDefault();
    const id = document.getElementById('patient-id').value;
    const body = {
        fullName: document.getElementById('patient-name').value.trim(),
        gender: document.getElementById('patient-gender').value,
        dob: document.getElementById('patient-dob').value || null,
        phone: document.getElementById('patient-phone').value.trim(),
        address: document.getElementById('patient-address').value.trim()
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
        const url = id ? `/api/admin/patients/${id}` : '/api/admin/patients';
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
        loadStats();
    } catch (err) {
        alert('Server error saving patient.');
    }
}

// --- APPOINTMENTS OVERVIEW ---
async function loadAdminAppointments() {
    const date = document.getElementById('admin-appt-date-filter').value;
    const status = document.getElementById('admin-appt-status-filter').value;

    let url = '/api/admin/appointments?';
    if (date) url += `date=${date}&`;
    if (status) url += `status=${status}&`;

    try {
        const res = await fetch(url);
        const list = await res.json();
        const tbody = document.querySelector('#admin-appointments-table tbody');
        if (!list || list.length === 0) {
            tbody.innerHTML = '<tr><td colspan="8" style="text-align:center; color:#64748b;">No appointments found.</td></tr>';
            return;
        }
        tbody.innerHTML = list.map(a => `
            <tr>
                <td>#${a.apptId}</td>
                <td><strong>${escapeHtml(a.patientName)}</strong></td>
                <td>Dr. ${escapeHtml(a.doctorName)}</td>
                <td>${escapeHtml(a.deptName || '-')}</td>
                <td>${a.apptDate}</td>
                <td>${a.apptTime}</td>
                <td><span class="status-pill status-${a.status.toLowerCase()}">${a.status}</span></td>
                <td>${escapeHtml(a.createdBy || 'SYSTEM')}</td>
            </tr>
        `).join('');
    } catch (err) {
        console.error(err);
    }
}

function clearAdminApptFilters() {
    document.getElementById('admin-appt-date-filter').value = '';
    document.getElementById('admin-appt-status-filter').value = '';
    loadAdminAppointments();
}

// --- BILLING OVERVIEW ---
async function loadAdminBills() {
    const status = document.getElementById('admin-bill-status-filter').value;
    const date = document.getElementById('admin-bill-date-filter').value;

    let url = '/api/admin/bills?';
    if (status) url += `status=${status}&`;
    if (date) url += `date=${date}&`;

    try {
        const res = await fetch(url);
        const list = await res.json();
        const tbody = document.querySelector('#admin-bills-table tbody');
        if (!list || list.length === 0) {
            tbody.innerHTML = '<tr><td colspan="7" style="text-align:center; color:#64748b;">No billing records found.</td></tr>';
            return;
        }
        tbody.innerHTML = list.map(b => `
            <tr>
                <td>#${b.billId}</td>
                <td><strong>${escapeHtml(b.patientName)}</strong></td>
                <td>${escapeHtml(b.patientPhone || '-')}</td>
                <td>${b.doctorName ? 'Dr. ' + escapeHtml(b.doctorName) : '-'}</td>
                <td><strong>₹${Number(b.amount).toFixed(2)}</strong></td>
                <td>${b.billDate}</td>
                <td><span class="status-pill status-${b.status.toLowerCase()}">${b.status}</span></td>
            </tr>
        `).join('');
    } catch (err) {
        console.error(err);
    }
}

function clearAdminBillFilters() {
    document.getElementById('admin-bill-status-filter').value = '';
    document.getElementById('admin-bill-date-filter').value = '';
    loadAdminBills();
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

// --- UNIVERSAL SEARCH LOGIC ---
let activeSearchType = 'all';
let searchDebounceTimer = null;

function setSearchType(type, btnElement) {
    activeSearchType = type;
    document.querySelectorAll('.search-pill-btn').forEach(btn => btn.classList.remove('active'));
    if (btnElement) btnElement.classList.add('active');

    const label = document.getElementById('search-input-label');
    const input = document.getElementById('universal-search-input');

    if (type === 'doctor') {
        label.textContent = '2. Enter Doctor ID or Name / Specialization:';
        input.placeholder = 'e.g. 1 or Dr. Sharma or Cardiologist or phone...';
    } else if (type === 'patient') {
        label.textContent = '2. Enter Patient ID or Full Name / Phone:';
        input.placeholder = 'e.g. 101 or John or 9876543210...';
    } else if (type === 'receptionist') {
        label.textContent = '2. Enter Receptionist ID or Name / Username:';
        input.placeholder = 'e.g. 1 or Priya or recep_priya or phone...';
    } else if (type === 'appointment') {
        label.textContent = '2. Enter Appointment ID or Patient / Doctor Name:';
        input.placeholder = 'e.g. 201 or Patient Name or Doctor Name...';
    } else if (type === 'bill') {
        label.textContent = '2. Enter Bill ID or Patient Name:';
        input.placeholder = 'e.g. 501 or Patient Name or status...';
    } else {
        label.textContent = '2. Enter Search Term or ID:';
        input.placeholder = 'Type Doctor ID, Patient Name, Receptionist ID, Phone...';
    }

    input.focus();
    triggerUniversalSearchNow();
}

function triggerUniversalSearchDebounced() {
    clearTimeout(searchDebounceTimer);
    searchDebounceTimer = setTimeout(() => {
        triggerUniversalSearchNow();
    }, 300);
}

function clearUniversalSearch() {
    document.getElementById('universal-search-input').value = '';
    triggerUniversalSearchNow();
}

async function triggerUniversalSearchNow() {
    const input = document.getElementById('universal-search-input');
    if (!input) return;
    const query = input.value.trim();
    const resultsContainer = document.getElementById('universal-search-results');
    const statusText = document.getElementById('search-status-text');
    const countBadge = document.getElementById('search-count-badge');

    statusText.textContent = 'Searching...';

    try {
        const url = `/api/search?type=${encodeURIComponent(activeSearchType)}&query=${encodeURIComponent(query)}`;
        const res = await fetch(url);
        if (!res.ok) {
            statusText.textContent = 'Search failed.';
            return;
        }
        const data = await res.json();

        countBadge.style.display = 'inline-block';
        countBadge.textContent = `${data.length} match${data.length === 1 ? '' : 'es'}`;
        statusText.textContent = query
            ? `Showing results for "${escapeHtml(query)}" in ${activeSearchType.toUpperCase()}`
            : `Showing all records in ${activeSearchType.toUpperCase()}`;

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
            if (item.entityType === 'DOCTOR') {
                actionButtons = `<button class="btn btn-secondary btn-sm" onclick='searchActionEditDoctor(${JSON.stringify(item.raw)})'>Edit Doctor</button>`;
            } else if (item.entityType === 'PATIENT') {
                actionButtons = `<button class="btn btn-secondary btn-sm" onclick='searchActionEditPatient(${JSON.stringify(item.raw)})'>Edit Patient</button>`;
            } else if (item.entityType === 'RECEPTIONIST') {
                actionButtons = `<button class="btn btn-secondary btn-sm" onclick='searchActionEditRecep(${JSON.stringify(item.raw)})'>Edit Receptionist</button>`;
            } else if (item.entityType === 'APPOINTMENT') {
                actionButtons = `<button class="btn btn-secondary btn-sm" onclick="switchTab('appointments')">Go to Appointments</button>`;
            } else if (item.entityType === 'BILL') {
                actionButtons = `<button class="btn btn-secondary btn-sm" onclick="switchTab('billing')">Go to Billing</button>`;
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

function searchActionEditDoctor(doc) {
    editDoctor(doc);
}
function searchActionEditPatient(patient) {
    editPatient(patient);
}
function searchActionEditRecep(recep) {
    editRecep(recep);
}
