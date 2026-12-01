// Doctor Dashboard Logic

let currentFilter = 'today';

document.addEventListener('DOMContentLoaded', async () => {
    await verifyDoctorSession();
    loadDoctorStats();
    loadAppointments();
});

// Verify session
async function verifyDoctorSession() {
    try {
        const res = await fetch('/api/auth/me');
        if (!res.ok) {
            window.location.href = 'login.html?role=doctor';
            return;
        }
        const data = await res.json();
        if (data.user.role !== 'doctor') {
            alert('Access denied: Doctor role required.');
            window.location.href = 'login.html?role=doctor';
            return;
        }
        document.getElementById('doctor-display-name').textContent = 'Dr. ' + (data.user.fullName || data.user.username);
    } catch (err) {
        window.location.href = 'login.html?role=doctor';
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

function openModal(id) {
    document.getElementById(id).classList.add('active');
}
function closeModal(id) {
    document.getElementById(id).classList.remove('active');
}

// Load Doctor Metrics
async function loadDoctorStats() {
    try {
        const res = await fetch('/api/doctor/stats');
        if (!res.ok) return;
        const data = await res.json();
        document.getElementById('doc-stat-today').textContent = data.todayAppointments;
        document.getElementById('doc-stat-upcoming').textContent = data.upcomingAppointments;
        document.getElementById('doc-stat-completed').textContent = data.completedAppointments;
    } catch (err) {
        console.error(err);
    }
}

// Filter buttons
function setFilter(filter) {
    currentFilter = filter;
    document.getElementById('filter-today-btn').className = 'btn btn-sm ' + (filter === 'today' ? 'btn-primary' : 'btn-secondary');
    document.getElementById('filter-upcoming-btn').className = 'btn btn-sm ' + (filter === 'upcoming' ? 'btn-primary' : 'btn-secondary');
    document.getElementById('filter-all-btn').className = 'btn btn-sm ' + (filter === 'all' ? 'btn-primary' : 'btn-secondary');
    loadAppointments();
}

// Load Appointments for Doctor
async function loadAppointments() {
    try {
        const res = await fetch(`/api/doctor/appointments?filter=${currentFilter}`);
        const list = await res.json();
        const tbody = document.querySelector('#doctor-appts-table tbody');

        if (!list || list.length === 0) {
            tbody.innerHTML = `<tr><td colspan="7" style="text-align:center; color:#64748b;">No ${currentFilter} appointments found.</td></tr>`;
            return;
        }

        tbody.innerHTML = list.map(a => {
            const isBooked = a.status === 'BOOKED';
            return `
                <tr>
                    <td>#${a.apptId}</td>
                    <td><strong>${escapeHtml(a.patientName)}</strong></td>
                    <td>${escapeHtml(a.patientPhone || '-')}</td>
                    <td>${a.apptDate}</td>
                    <td>${a.apptTime}</td>
                    <td><span class="status-pill status-${a.status.toLowerCase()}">${a.status}</span></td>
                    <td>
                        ${isBooked ? `
                            <button class="btn btn-success btn-sm" onclick='openConsultationModal(${JSON.stringify(a)})'>Diagnose</button>
                        ` : ''}
                        <button class="btn btn-secondary btn-sm" onclick="viewPatientHistory(${a.patientId}, '${escapeHtml(a.patientName)}')">History</button>
                    </td>
                </tr>
            `;
        }).join('');
    } catch (err) {
        console.error(err);
    }
}

// Open Consultation Modal
function openConsultationModal(appt) {
    document.getElementById('consult-appt-id').value = appt.apptId;
    document.getElementById('consult-patient-name').textContent = appt.patientName;
    document.getElementById('consult-appt-time').textContent = `${appt.apptDate} at ${appt.apptTime}`;
    document.getElementById('consult-diagnosis').value = '';
    document.getElementById('consult-prescription').value = '';
    document.getElementById('consult-notes').value = '';
    openModal('consultation-modal');
}

// Submit Consultation & Complete Appointment
async function submitConsultation(e) {
    e.preventDefault();
    const apptId = document.getElementById('consult-appt-id').value;
    const body = {
        diagnosis: document.getElementById('consult-diagnosis').value.trim(),
        prescription: document.getElementById('consult-prescription').value.trim(),
        notes: document.getElementById('consult-notes').value.trim()
    };

    try {
        const res = await fetch(`/api/doctor/appointments/${apptId}/record`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body)
        });
        const data = await res.json();
        if (!res.ok) {
            alert('Error: ' + data.message);
            return;
        }
        closeModal('consultation-modal');
        showAlert('Consultation completed and medical record saved!');
        loadDoctorStats();
        loadAppointments();
    } catch (err) {
        alert('Server error saving consultation.');
    }
}

// View Patient History
async function viewPatientHistory(patientId, patientName) {
    document.getElementById('history-patient-title').textContent = 'Medical History: ' + patientName;
    const container = document.getElementById('history-records-list');
    container.innerHTML = '<p style="text-align:center; color:#64748b;">Loading history records...</p>';
    openModal('history-modal');

    try {
        const res = await fetch(`/api/doctor/patients/${patientId}/records`);
        const records = await res.json();

        if (!records || records.length === 0) {
            container.innerHTML = '<p style="text-align:center; color:#64748b; padding:20px;">No prior medical consultations recorded for this patient.</p>';
            return;
        }

        container.innerHTML = records.map(r => `
            <div style="border:1px solid #e2e8f0; border-radius:8px; padding:16px; margin-bottom:12px; background:#fff;">
                <div style="display:flex; justify-content:space-between; margin-bottom:8px;">
                    <strong>Date: ${r.recordDate}</strong>
                    <span style="font-size:13px; color:#64748b;">Consulted by: Dr. ${escapeHtml(r.doctorName)}</span>
                </div>
                <div style="margin-bottom:6px;">
                    <span style="font-size:13px; font-weight:700; color:#1e293b;">Diagnosis:</span>
                    <p style="font-size:14px; color:#334155;">${escapeHtml(r.diagnosis || 'None')}</p>
                </div>
                <div style="margin-bottom:6px;">
                    <span style="font-size:13px; font-weight:700; color:#1e293b;">Prescription:</span>
                    <p style="font-size:14px; color:#334155; font-family:monospace; background:#f8fafc; padding:6px; border-radius:4px;">${escapeHtml(r.prescription || 'None')}</p>
                </div>
                ${r.notes ? `
                    <div>
                        <span style="font-size:13px; font-weight:700; color:#1e293b;">Doctor Notes:</span>
                        <p style="font-size:13px; color:#64748b;">${escapeHtml(r.notes)}</p>
                    </div>
                ` : ''}
            </div>
        `).join('');
    } catch (err) {
        container.innerHTML = '<p style="color:red; text-align:center;">Failed to load medical history.</p>';
    }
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
