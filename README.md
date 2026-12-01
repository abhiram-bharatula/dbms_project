# 🏥 Hospital Management System (HMS)

> **College DBMS Project**  
> **Author:** Abhiram Bharatula Sharma  
> **Architecture:** Spring Boot Backend + Oracle Database 11g + Vanilla JavaScript Frontend

---

## 1. Project Overview

The **Hospital Management System** is a complete, role-based web application built for managing hospital administration, clinical visits, and patient reception workflows.

The system supports three user roles:
1. **Administrator (Admin)**: Monitors hospital-wide statistics (patients, doctors, receptionists, appointments, revenue), manages doctors, departments, receptionists, and patients, and oversees all appointments and bills.
2. **Doctor**: Views today's and upcoming appointments, reviews patient medical histories, conducts consultations, and records clinical diagnoses, prescriptions, and notes.
3. **Receptionist**: Registers new patients, books appointments with conflict prevention (no double-booking), reschedules or cancels visits, generates bills, and prints patient invoices.

---

## 2. Technology Stack

- **Frontend**: Plain HTML5, CSS3, Vanilla JavaScript (ES6+), and Fetch API. Hosted directly by Spring Boot from `backend/src/main/resources/static/`.
- **Backend**: Java 25, Spring Boot 4.1.1, Spring MVC (RESTful endpoints), Spring Data JDBC (`JdbcClient`), Maven Wrapper (`mvnw.cmd`).
- **Database**: Oracle Database 11g Express Edition (`XE`), Oracle JDBC Driver (`ojdbc8` 19.27.0.0), SQL sequences for primary key generation.
- **Security**: Server-side session authentication (`HttpSession`), role authorization checks, parameterized SQL queries to prevent SQL injection.

---

## 3. Project Directory Structure

```text
dbms_project/
├── backend/
│   ├── mvnw / mvnw.cmd              # Maven wrapper scripts
│   ├── pom.xml                      # Maven project configuration & dependencies
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/hospital/backend/
│   │   │   │   ├── BackendApplication.java     # Spring Boot application entry point
│   │   │   │   ├── controller/                 # REST endpoints
│   │   │   │   │   ├── AuthController.java     # Login, session check, logout
│   │   │   │   │   ├── AdminController.java    # Stats, staff, dept, patient management
│   │   │   │   │   ├── DoctorController.java   # Appointments, diagnoses, prescriptions
│   │   │   │   │   ├── ReceptionistController.java # Booking, patients, billing
│   │   │   │   │   ├── PingController.java     # /api/ping (Oracle connection test)
│   │   │   │   │   └── GlobalExceptionHandler.java # Error handling
│   │   │   │   ├── dao/                        # Database queries (JdbcClient)
│   │   │   │   │   ├── AuthDao.java
│   │   │   │   │   ├── DepartmentDao.java
│   │   │   │   │   ├── DoctorDao.java
│   │   │   │   │   ├── ReceptionistDao.java
│   │   │   │   │   ├── PatientDao.java
│   │   │   │   │   ├── AppointmentDao.java
│   │   │   │   │   ├── MedicalRecordDao.java
│   │   │   │   │   ├── BillDao.java
│   │   │   │   │   └── StatsDao.java
│   │   │   │   ├── model/                      # Entity & DTO records
│   │   │   │   └── util/
│   │   │   │       └── SecurityHelper.java     # Session & role validation
│   │   │   └── resources/
│   │   │       ├── application.properties      # General configuration (port 8081)
│   │   │       ├── application-local.properties# Local DB credentials (git-ignored)
│   │   │       ├── db/
│   │   │       │   └── schema_oracle11g.sql    # Oracle 11g table & sequence schema
│   │   │       └── static/                     # Frontend Web UI
│   │   │           ├── index.html              # Role selection landing page
│   │   │           ├── login.html              # Shared login page (?role=...)
│   │   │           ├── admin-dashboard.html    # Admin management panel
│   │   │           ├── doctor-dashboard.html   # Doctor appointment panel
│   │   │           ├── receptionist-dashboard.html # Reception desk & billing panel
│   │   │           ├── admin.js, doctor.js, receptionist.js # Frontend logic
│   │   │           └── style.css               # Modern responsive styling
│   │   └── test/java/com/hospital/backend/
│   │       ├── BackendApplicationTests.java    # Context load test
│   │       └── HospitalSystemApiTests.java     # Integration tests (ping, auth, security)
├── README.md                                   # This setup & user guide
└── NEXT_STEPS.md                               # Project progress tracking
```

---

## 4. Database Schema (Oracle 11g)

The system uses 8 tables and 7 sequences in Oracle 11g:

1. **`ADMIN_HOSPITAL`**: Existing administrator table (`ADMIN_ID`, `USERNAME`, `PASSWORD`).
2. **`DEPARTMENT`**: Medical departments (`DEPT_ID`, `DEPT_NAME`, `DESCRIPTION`).
3. **`DOCTOR`**: Doctors with foreign key to department (`DOCTOR_ID`, `FULL_NAME`, `USERNAME`, `PASSWORD`, `SPECIALIZATION`, `PHONE`, `EMAIL`, `DEPT_ID`).
4. **`RECEPTIONIST`**: Front-desk staff (`RECEP_ID`, `FULL_NAME`, `USERNAME`, `PASSWORD`, `PHONE`, `EMAIL`).
5. **`PATIENT`**: Patient records (`PATIENT_ID`, `FULL_NAME`, `GENDER`, `DOB`, `PHONE`, `ADDRESS`).
6. **`APPOINTMENT`**: Booked appointments (`APPT_ID`, `PATIENT_ID`, `DOCTOR_ID`, `APPT_DATE`, `APPT_TIME`, `STATUS`, `CREATED_BY`).
7. **`MEDICAL_RECORD`**: Diagnoses & prescriptions (`RECORD_ID`, `APPT_ID`, `PATIENT_ID`, `DOCTOR_ID`, `DIAGNOSIS`, `PRESCRIPTION`, `NOTES`, `RECORD_DATE`).
8. **`BILL`**: Hospital billing invoices (`BILL_ID`, `PATIENT_ID`, `APPT_ID`, `AMOUNT`, `BILL_DATE`, `STATUS`).

*Note on Oracle 11g compatibility:* Oracle 11g does not support modern `IDENTITY` columns. All auto-increment primary keys are generated using sequences (`seq_department`, `seq_doctor`, etc.).

---

## 5. Configuration & Local Database Credentials

Database credentials live in a local properties file that is ignored by Git:
`backend/src/main/resources/application-local.properties`

```properties
spring.datasource.url=jdbc:oracle:thin:@localhost:1521:xe
spring.datasource.username=SYSTEM
spring.datasource.password=YOUR_ORACLE_PASSWORD
```

Spring Boot is configured to run on **port 8081** (in `application.properties`) because Oracle 11g XE's internal XDB HTTP listener occupies port 8080 by default.

---

## 6. How to Run the Application

### Step 1: Ensure Oracle 11g is running
Open PowerShell and verify that Oracle XE services are running:
```powershell
Get-Service -Name *Oracle*
```
If needed, start the service and listener:
```powershell
Start-Service OracleServiceXE
Start-Service OracleXETNSListener
```

### Step 2: Run the Spring Boot Backend
Navigate to the `backend` directory and start the application:
```powershell
cd c:\ABHI\MINI_PROJECT\dbms_project\backend
.\mvnw.cmd spring-boot:run
```

### Step 3: Open in Browser
Open your browser and navigate to:
👉 **[http://localhost:8081](http://localhost:8081)**

---

## 7. Initial Login Accounts for Demonstration

The schema comes with pre-configured starter accounts for all three roles:

| Role | Username | Password | Notes |
| :--- | :--- | :--- | :--- |
| **Administrator** | `admin` | `admin123` | Master administrator |
| **Doctor** | `dr_sharma` | `doc123` | Senior Cardiologist |
| **Receptionist** | `recep_priya` | `recep123` | Front-desk staff |

*(Admins can also create additional doctors and receptionists directly in the Admin Dashboard).*

---

## 8. Verifying the Database Connection

The application provides a dedicated database connection health check endpoint:
- URL: **`http://localhost:8081/api/ping`**
- It executes `SELECT 1 FROM DUAL` against Oracle 11g and returns:
  ```json
  {
    "status": "ok",
    "db": "connected",
    "select1": 1
  }
  ```
The landing page (`index.html`) also displays a live green badge verifying that the Oracle 11g database is connected.

---

## 9. Running Tests

To run the automated tests against the database:
```powershell
cd c:\ABHI\MINI_PROJECT\dbms_project\backend
.\mvnw.cmd test
```
All 9 test cases will execute:
- Database connectivity (`SELECT 1 FROM DUAL`)
- Admin, doctor, and receptionist authentication
- Role-based authorization & 403 access control
- Session invalidation on logout
- Hospital statistics aggregation

---

## 10. Key Features for Project Demonstration

1. **Role-Based Access Control**:
   - Backend prevents unauthorized access (e.g. doctors cannot delete staff, unauthenticated requests are blocked with HTTP 401/403).
2. **Conflict Prevention in Scheduling**:
   - The receptionist booking system checks existing records in `APPOINTMENT` to prevent double-booking the same doctor at the same date and time.
3. **Medical Record Integration**:
   - When a doctor completes a consultation, entering the diagnosis and prescription automatically creates an immutable `MEDICAL_RECORD` and updates the appointment status to `COMPLETED`.
4. **Billing & Printable Invoices**:
   - Receptionists can generate invoices and click "Print Invoice" to generate a clean, formatted receipt using CSS print styles.
5. **Real Database Metrics**:
   - The Admin dashboard displays real-time `COUNT(*)` and `SUM(amount)` aggregate queries directly from Oracle tables.
