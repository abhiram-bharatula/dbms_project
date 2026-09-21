-- =====================================================================
-- Hospital Management System - Oracle 11g schema
-- Run from SQL*Plus (logged in as SYSTEM or your hospital schema user):
--   @backend/src/main/resources/db/schema_oracle11g.sql
-- 11g has no IDENTITY columns -> we use SEQUENCEs. No ON DELETE CASCADE
-- chains beyond what is needed. All ids are NUMBER, names VARCHAR2.
-- =====================================================================

-- ------------------------- TABLES ------------------------------------
-- Safe to re-run: each block below is guarded. NOTE: if you have an OLD
-- PATIENT table from earlier experiments (columns NAME/AGE/GENDER, no PK),
-- drop it first: DROP TABLE PATIENT;  (it was empty when we migrated it).

CREATE TABLE DEPARTMENT (
    dept_id       NUMBER(5)      NOT NULL,
    dept_name     VARCHAR2(60)   NOT NULL,
    description   VARCHAR2(200),
    CONSTRAINT pk_department PRIMARY KEY (dept_id),
    CONSTRAINT uq_department_name UNIQUE (dept_name)
);

CREATE TABLE DOCTOR (
    doctor_id       NUMBER(7)     NOT NULL,
    full_name       VARCHAR2(100) NOT NULL,
    username        VARCHAR2(40)  NOT NULL,
    password        VARCHAR2(100) NOT NULL,
    specialization  VARCHAR2(80),
    phone           VARCHAR2(15),
    email           VARCHAR2(100),
    dept_id         NUMBER(5)     NOT NULL,
    CONSTRAINT pk_doctor PRIMARY KEY (doctor_id),
    CONSTRAINT uq_doctor_username UNIQUE (username),
    CONSTRAINT fk_doctor_dept FOREIGN KEY (dept_id) REFERENCES DEPARTMENT (dept_id)
);

CREATE TABLE RECEPTIONIST (
    recep_id   NUMBER(7)     NOT NULL,
    full_name  VARCHAR2(100) NOT NULL,
    username   VARCHAR2(40)  NOT NULL,
    password   VARCHAR2(100) NOT NULL,
    phone      VARCHAR2(15),
    email      VARCHAR2(100),
    CONSTRAINT pk_receptionist PRIMARY KEY (recep_id),
    CONSTRAINT uq_recep_username UNIQUE (username)
);

CREATE TABLE PATIENT (
    patient_id NUMBER(7)     NOT NULL,
    full_name  VARCHAR2(100) NOT NULL,
    gender     VARCHAR2(10),
    dob        DATE,
    phone      VARCHAR2(15),
    address    VARCHAR2(200),
    CONSTRAINT pk_patient PRIMARY KEY (patient_id)
);

CREATE TABLE APPOINTMENT (
    appt_id     NUMBER(10)   NOT NULL,
    patient_id  NUMBER(7)    NOT NULL,
    doctor_id   NUMBER(7)    NOT NULL,
    appt_date   DATE         NOT NULL,
    appt_time   VARCHAR2(5),                       -- 'HH24:MI'
    status      VARCHAR2(15) DEFAULT 'BOOKED' NOT NULL,
    created_by  VARCHAR2(20),                      -- 'RECEPTIONIST' / 'ADMIN'
    CONSTRAINT pk_appointment PRIMARY KEY (appt_id),
    CONSTRAINT fk_appt_patient FOREIGN KEY (patient_id) REFERENCES PATIENT (patient_id),
    CONSTRAINT fk_appt_doctor  FOREIGN KEY (doctor_id)  REFERENCES DOCTOR (doctor_id),
    CONSTRAINT ck_appt_status CHECK (status IN ('BOOKED', 'COMPLETED', 'CANCELLED'))
);

CREATE TABLE MEDICAL_RECORD (
    record_id     NUMBER(10)    NOT NULL,
    appt_id       NUMBER(10)    NOT NULL,
    patient_id    NUMBER(7)     NOT NULL,
    doctor_id     NUMBER(7)     NOT NULL,
    diagnosis     VARCHAR2(500),
    prescription  VARCHAR2(500),
    notes         VARCHAR2(500),
    record_date   DATE DEFAULT SYSDATE NOT NULL,
    CONSTRAINT pk_medical_record PRIMARY KEY (record_id),
    CONSTRAINT fk_record_appt    FOREIGN KEY (appt_id)    REFERENCES APPOINTMENT (appt_id),
    CONSTRAINT fk_record_patient FOREIGN KEY (patient_id) REFERENCES PATIENT (patient_id),
    CONSTRAINT fk_record_doctor  FOREIGN KEY (doctor_id)  REFERENCES DOCTOR (doctor_id)
);

CREATE TABLE BILL (
    bill_id     NUMBER(10)    NOT NULL,
    patient_id  NUMBER(7)     NOT NULL,
    appt_id     NUMBER(10),
    amount      NUMBER(10, 2) NOT NULL,
    bill_date   DATE DEFAULT SYSDATE NOT NULL,
    status      VARCHAR2(10) DEFAULT 'UNPAID' NOT NULL,
    CONSTRAINT pk_bill PRIMARY KEY (bill_id),
    CONSTRAINT fk_bill_patient FOREIGN KEY (patient_id) REFERENCES PATIENT (patient_id),
    CONSTRAINT fk_bill_appt    FOREIGN KEY (appt_id)    REFERENCES APPOINTMENT (appt_id),
    CONSTRAINT ck_bill_status CHECK (status IN ('PAID', 'UNPAID'))
);

-- ------------------------- SEQUENCES ---------------------------------
-- One per table with a generated primary key (11g-compatible).

CREATE SEQUENCE seq_department     START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_doctor         START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_receptionist   START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_patient        START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_appointment    START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_medical_record START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_bill           START WITH 1 INCREMENT BY 1 NOCACHE;

-- ------------------------- SEED DATA ---------------------------------

-- Starter departments
INSERT INTO DEPARTMENT (dept_id, dept_name, description) VALUES (seq_department.NEXTVAL, 'General Medicine', 'General consultations and checkups');
INSERT INTO DEPARTMENT (dept_id, dept_name, description) VALUES (seq_department.NEXTVAL, 'Cardiology', 'Heart-related care');
INSERT INTO DEPARTMENT (dept_id, dept_name, description) VALUES (seq_department.NEXTVAL, 'Orthopedics', 'Bones and joints');
INSERT INTO DEPARTMENT (dept_id, dept_name, description) VALUES (seq_department.NEXTVAL, 'Pediatrics', 'Child healthcare');

-- One initial admin account (ADMIN_HOSPITAL has columns: ADMIN_ID, USERNAME, PASSWORD).
-- The WHERE NOT EXISTS makes this insert safe to re-run.
INSERT INTO ADMIN_HOSPITAL (admin_id, username, password)
SELECT 1, 'admin', 'admin123' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM ADMIN_HOSPITAL WHERE username = 'admin');

COMMIT;

-- ------------------------- VERIFY ------------------------------------
SELECT table_name FROM user_tables ORDER BY table_name;
SELECT dept_id, dept_name FROM DEPARTMENT;
SELECT admin_id, username FROM ADMIN_HOSPITAL WHERE username = 'admin';
