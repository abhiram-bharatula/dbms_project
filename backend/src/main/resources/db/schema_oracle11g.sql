-- =====================================================================
-- Hospital Management System - Oracle 11g schema
-- Run from SQL*Plus (logged in as SYSTEM or your hospital schema user):
--   @backend/src/main/resources/db/schema_oracle11g.sql
-- 11g has no IDENTITY columns -> we use SEQUENCEs.
-- All table constraints (PRIMARY KEY, FOREIGN KEY, NOT NULL, UNIQUE, CHECK)
-- are enforced for DBMS project compliance.
-- =====================================================================

-- ------------------------- TABLES ------------------------------------

-- Preserved ADMIN_HOSPITAL table (guarded for fresh database installs)
BEGIN
  EXECUTE IMMEDIATE '
    CREATE TABLE ADMIN_HOSPITAL (
        admin_id  NUMBER(7)     NOT NULL,
        username  VARCHAR2(100) NOT NULL,
        password  VARCHAR2(100) NOT NULL,
        CONSTRAINT pk_admin_hospital PRIMARY KEY (admin_id),
        CONSTRAINT uq_admin_username UNIQUE (username),
        CONSTRAINT ck_admin_user CHECK (LENGTH(TRIM(username)) >= 3),
        CONSTRAINT ck_admin_pass CHECK (LENGTH(TRIM(password)) >= 4)
    )';
EXCEPTION
  WHEN OTHERS THEN
    IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE '
    CREATE TABLE DEPARTMENT (
        dept_id       NUMBER(5)      NOT NULL,
        dept_name     VARCHAR2(60)   NOT NULL,
        description   VARCHAR2(200),
        CONSTRAINT pk_department PRIMARY KEY (dept_id),
        CONSTRAINT uq_department_name UNIQUE (dept_name),
        CONSTRAINT ck_dept_name CHECK (LENGTH(TRIM(dept_name)) >= 2)
    )';
EXCEPTION
  WHEN OTHERS THEN
    IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE '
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
        CONSTRAINT fk_doctor_dept FOREIGN KEY (dept_id) REFERENCES DEPARTMENT (dept_id),
        CONSTRAINT ck_doc_name CHECK (LENGTH(TRIM(full_name)) >= 2),
        CONSTRAINT ck_doc_user CHECK (LENGTH(TRIM(username)) >= 3),
        CONSTRAINT ck_doc_phone CHECK (phone IS NULL OR REGEXP_LIKE(phone, ''^[0-9]{10}$'')),
        CONSTRAINT ck_doc_email CHECK (email IS NULL OR REGEXP_LIKE(email, ''^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$''))
    )';
EXCEPTION
  WHEN OTHERS THEN
    IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE '
    CREATE TABLE RECEPTIONIST (
        recep_id   NUMBER(7)     NOT NULL,
        full_name  VARCHAR2(100) NOT NULL,
        username   VARCHAR2(40)  NOT NULL,
        password   VARCHAR2(100) NOT NULL,
        phone      VARCHAR2(15),
        email      VARCHAR2(100),
        CONSTRAINT pk_receptionist PRIMARY KEY (recep_id),
        CONSTRAINT uq_recep_username UNIQUE (username),
        CONSTRAINT ck_recep_name CHECK (LENGTH(TRIM(full_name)) >= 2),
        CONSTRAINT ck_recep_user CHECK (LENGTH(TRIM(username)) >= 3),
        CONSTRAINT ck_recep_phone CHECK (phone IS NULL OR REGEXP_LIKE(phone, ''^[0-9]{10}$'')),
        CONSTRAINT ck_recep_email CHECK (email IS NULL OR REGEXP_LIKE(email, ''^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$''))
    )';
EXCEPTION
  WHEN OTHERS THEN
    IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE '
    CREATE TABLE PATIENT (
        patient_id NUMBER(7)     NOT NULL,
        full_name  VARCHAR2(100) NOT NULL,
        gender     VARCHAR2(10),
        dob        DATE,
        phone      VARCHAR2(15),
        address    VARCHAR2(200),
        CONSTRAINT pk_patient PRIMARY KEY (patient_id),
        CONSTRAINT ck_pat_name CHECK (LENGTH(TRIM(full_name)) >= 2),
        CONSTRAINT ck_pat_gender CHECK (gender IS NULL OR gender IN (''Male'', ''Female'', ''Other'')),
        CONSTRAINT ck_pat_phone CHECK (phone IS NULL OR REGEXP_LIKE(phone, ''^[0-9]{10}$''))
    )';
EXCEPTION
  WHEN OTHERS THEN
    IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE '
    CREATE TABLE APPOINTMENT (
        appt_id     NUMBER(10)   NOT NULL,
        patient_id  NUMBER(7)    NOT NULL,
        doctor_id   NUMBER(7)    NOT NULL,
        appt_date   DATE         NOT NULL,
        appt_time   VARCHAR2(5),                       -- ''HH24:MI''
        status      VARCHAR2(15) DEFAULT ''BOOKED'' NOT NULL,
        created_by  VARCHAR2(20),                      -- ''RECEPTIONIST'' / ''ADMIN''
        CONSTRAINT pk_appointment PRIMARY KEY (appt_id),
        CONSTRAINT fk_appt_patient FOREIGN KEY (patient_id) REFERENCES PATIENT (patient_id),
        CONSTRAINT fk_appt_doctor  FOREIGN KEY (doctor_id)  REFERENCES DOCTOR (doctor_id),
        CONSTRAINT ck_appt_status CHECK (status IN (''BOOKED'', ''COMPLETED'', ''CANCELLED'')),
        CONSTRAINT ck_appt_time CHECK (appt_time IS NULL OR REGEXP_LIKE(appt_time, ''^([01][0-9]|2[0-3]):[0-5][0-9]$''))
    )';
EXCEPTION
  WHEN OTHERS THEN
    IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE '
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
        CONSTRAINT fk_record_doctor  FOREIGN KEY (doctor_id)  REFERENCES DOCTOR (doctor_id),
        CONSTRAINT ck_record_diag CHECK (diagnosis IS NULL OR LENGTH(TRIM(diagnosis)) > 0)
    )';
EXCEPTION
  WHEN OTHERS THEN
    IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

BEGIN
  EXECUTE IMMEDIATE '
    CREATE TABLE BILL (
        bill_id     NUMBER(10)    NOT NULL,
        patient_id  NUMBER(7)     NOT NULL,
        appt_id     NUMBER(10),
        amount      NUMBER(10, 2) NOT NULL,
        bill_date   DATE DEFAULT SYSDATE NOT NULL,
        status      VARCHAR2(10) DEFAULT ''UNPAID'' NOT NULL,
        CONSTRAINT pk_bill PRIMARY KEY (bill_id),
        CONSTRAINT fk_bill_patient FOREIGN KEY (patient_id) REFERENCES PATIENT (patient_id),
        CONSTRAINT fk_bill_appt    FOREIGN KEY (appt_id)    REFERENCES APPOINTMENT (appt_id),
        CONSTRAINT ck_bill_status CHECK (status IN (''PAID'', ''UNPAID'')),
        CONSTRAINT ck_bill_amount CHECK (amount > 0)
    )';
EXCEPTION
  WHEN OTHERS THEN
    IF SQLCODE != -955 THEN RAISE; END IF;
END;
/

-- ------------------------- SEQUENCES ---------------------------------
DECLARE
  PROCEDURE create_seq(p_seq_name IN VARCHAR2) IS
    v_count NUMBER;
  BEGIN
    SELECT COUNT(*) INTO v_count FROM user_sequences WHERE sequence_name = UPPER(p_seq_name);
    IF v_count = 0 THEN
      EXECUTE IMMEDIATE 'CREATE SEQUENCE ' || p_seq_name || ' START WITH 1 INCREMENT BY 1 NOCACHE';
    END IF;
  END;
BEGIN
  create_seq('seq_department');
  create_seq('seq_doctor');
  create_seq('seq_receptionist');
  create_seq('seq_patient');
  create_seq('seq_appointment');
  create_seq('seq_medical_record');
  create_seq('seq_bill');
END;
/

-- ------------------------- SEED DATA ---------------------------------

-- Starter departments
INSERT INTO DEPARTMENT (dept_id, dept_name, description)
SELECT seq_department.NEXTVAL, 'General Medicine', 'General consultations and checkups' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM DEPARTMENT WHERE dept_name = 'General Medicine');

INSERT INTO DEPARTMENT (dept_id, dept_name, description)
SELECT seq_department.NEXTVAL, 'Cardiology', 'Heart-related care' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM DEPARTMENT WHERE dept_name = 'Cardiology');

INSERT INTO DEPARTMENT (dept_id, dept_name, description)
SELECT seq_department.NEXTVAL, 'Orthopedics', 'Bones and joints' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM DEPARTMENT WHERE dept_name = 'Orthopedics');

INSERT INTO DEPARTMENT (dept_id, dept_name, description)
SELECT seq_department.NEXTVAL, 'Pediatrics', 'Child healthcare' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM DEPARTMENT WHERE dept_name = 'Pediatrics');

-- Initial Administrator Account: admin / admin123
INSERT INTO ADMIN_HOSPITAL (admin_id, username, password)
SELECT 1, 'admin', 'admin123' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM ADMIN_HOSPITAL WHERE username = 'admin');

-- Starter Doctor Account: dr_sharma / doc123
INSERT INTO DOCTOR (doctor_id, full_name, username, password, specialization, phone, email, dept_id)
SELECT seq_doctor.NEXTVAL, 'Dr. Abhiram Sharma', 'dr_sharma', 'doc123', 'Senior Cardiologist', '9876543210', 'dr.sharma@hospital.com',
       (SELECT dept_id FROM DEPARTMENT WHERE dept_name = 'Cardiology')
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM DOCTOR WHERE username = 'dr_sharma');

-- Starter Receptionist Account: recep_priya / recep123
INSERT INTO RECEPTIONIST (recep_id, full_name, username, password, phone, email)
SELECT seq_receptionist.NEXTVAL, 'Priya Desk', 'recep_priya', 'recep123', '9123456780', 'priya@hospital.com'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM RECEPTIONIST WHERE username = 'recep_priya');

COMMIT;

-- ------------------------- VERIFY ------------------------------------
SELECT table_name FROM user_tables ORDER BY table_name;
SELECT admin_id, username FROM ADMIN_HOSPITAL WHERE username = 'admin';
SELECT doctor_id, full_name, username, phone FROM DOCTOR;
SELECT recep_id, full_name, username, phone FROM RECEPTIONIST;
