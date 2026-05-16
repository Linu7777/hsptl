-- Hospital Management System Database Schema (Enterprise Workflow Edition)

CREATE DATABASE IF NOT EXISTS hospital_db;
USE hospital_db;

SET FOREIGN_KEY_CHECKS = 0;
DROP VIEW IF EXISTS v_operational_tasks;
DROP TABLE IF EXISTS payments;
DROP TABLE IF EXISTS invoices;
DROP TABLE IF EXISTS prescriptions;
DROP TABLE IF EXISTS lab_orders;
DROP TABLE IF EXISTS care_tasks;
DROP TABLE IF EXISTS visits;
DROP TABLE IF EXISTS medical_records;
DROP TABLE IF EXISTS appointments;
DROP TABLE IF EXISTS patients;
DROP TABLE IF EXISTS doctors;
DROP TABLE IF EXISTS departments;
DROP TABLE IF EXISTS users;
SET FOREIGN_KEY_CHECKS = 1;

-- Core identity and role table
CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'DOCTOR', 'RECEPTIONIST', 'NURSE', 'LAB_TECHNICIAN', 'PHARMACIST', 'BILLING_OFFICER') NOT NULL,
    full_name VARCHAR(120),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Hospital structure
CREATE TABLE IF NOT EXISTS departments (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    UNIQUE KEY uk_departments_name (name),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Clinical staff profiles
CREATE TABLE IF NOT EXISTS doctors (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT UNIQUE,
    name VARCHAR(100) NOT NULL,
    specialization VARCHAR(100),
    phone VARCHAR(20),
    email VARCHAR(100),
    department_id INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE SET NULL
);

-- Patient registry
CREATE TABLE IF NOT EXISTS patients (
    id INT AUTO_INCREMENT PRIMARY KEY,
    mrn VARCHAR(40) UNIQUE,
    name VARCHAR(100) NOT NULL,
    date_of_birth DATE,
    age INT,
    gender ENUM('Male', 'Female', 'Other'),
    phone VARCHAR(20),
    email VARCHAR(100),
    address TEXT,
    blood_group VARCHAR(5),
    emergency_contact_name VARCHAR(100),
    emergency_contact_phone VARCHAR(20),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Appointment desk
CREATE TABLE IF NOT EXISTS appointments (
    id INT AUTO_INCREMENT PRIMARY KEY,
    patient_id INT NOT NULL,
    doctor_id INT,
    appointment_date DATE NOT NULL,
    appointment_time TIME,
    priority ENUM('LOW', 'NORMAL', 'HIGH', 'CRITICAL') DEFAULT 'NORMAL',
    reason VARCHAR(255),
    status ENUM(
        'SCHEDULED',
        'CHECKED_IN',
        'IN_CONSULTATION',
        'AWAITING_LAB',
        'AWAITING_PHARMACY',
        'AWAITING_BILLING',
        'READY_FOR_DISCHARGE',
        'COMPLETED',
        'CANCELLED',
        'NO_SHOW'
    ) DEFAULT 'SCHEDULED',
    notes TEXT,
    created_by INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE SET NULL,
    FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL
);

-- One real-world visit per appointment
CREATE TABLE IF NOT EXISTS visits (
    id INT AUTO_INCREMENT PRIMARY KEY,
    patient_id INT NOT NULL,
    appointment_id INT UNIQUE,
    current_stage ENUM('TRIAGE', 'CONSULTATION', 'LAB_TEST', 'PHARMACY_REVIEW', 'BILLING', 'DISCHARGE', 'DISCHARGED') DEFAULT 'TRIAGE',
    status ENUM('ACTIVE', 'DISCHARGED', 'CANCELLED') DEFAULT 'ACTIVE',
    created_by INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE SET NULL,
    FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL
);

-- Cross-role synchronized work queue
CREATE TABLE IF NOT EXISTS care_tasks (
    id INT AUTO_INCREMENT PRIMARY KEY,
    visit_id INT NOT NULL,
    task_type ENUM('TRIAGE', 'CONSULTATION', 'LAB_TEST', 'PHARMACY_REVIEW', 'BILLING', 'DISCHARGE') NOT NULL,
    assigned_role ENUM('DOCTOR', 'NURSE', 'LAB_TECHNICIAN', 'PHARMACIST', 'BILLING_OFFICER', 'RECEPTIONIST') NOT NULL,
    assigned_user_id INT,
    status ENUM('PENDING', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED') DEFAULT 'PENDING',
    priority ENUM('LOW', 'NORMAL', 'HIGH', 'CRITICAL') DEFAULT 'NORMAL',
    details TEXT,
    completion_notes TEXT,
    created_by INT,
    completed_by INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    started_at TIMESTAMP NULL,
    completed_at TIMESTAMP NULL,
    FOREIGN KEY (visit_id) REFERENCES visits(id) ON DELETE CASCADE,
    FOREIGN KEY (assigned_user_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (completed_by) REFERENCES users(id) ON DELETE SET NULL
);

-- Lab operations
CREATE TABLE IF NOT EXISTS lab_orders (
    id INT AUTO_INCREMENT PRIMARY KEY,
    visit_id INT NOT NULL,
    ordered_by_user_id INT,
    test_name VARCHAR(120) NOT NULL,
    status ENUM('ORDERED', 'SAMPLE_COLLECTED', 'IN_ANALYSIS', 'RESULT_READY') DEFAULT 'ORDERED',
    result_summary TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (visit_id) REFERENCES visits(id) ON DELETE CASCADE,
    FOREIGN KEY (ordered_by_user_id) REFERENCES users(id) ON DELETE SET NULL
);

-- Pharmacy operations
CREATE TABLE IF NOT EXISTS prescriptions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    visit_id INT NOT NULL,
    prescribed_by_user_id INT,
    medication_name VARCHAR(120) NOT NULL,
    dosage VARCHAR(80),
    duration_days INT,
    instructions TEXT,
    status ENUM('PRESCRIBED', 'DISPENSED') DEFAULT 'PRESCRIBED',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    dispensed_at TIMESTAMP NULL,
    FOREIGN KEY (visit_id) REFERENCES visits(id) ON DELETE CASCADE,
    FOREIGN KEY (prescribed_by_user_id) REFERENCES users(id) ON DELETE SET NULL
);

-- Billing operations
CREATE TABLE IF NOT EXISTS invoices (
    id INT AUTO_INCREMENT PRIMARY KEY,
    visit_id INT UNIQUE,
    patient_id INT NOT NULL,
    total_amount DECIMAL(10,2) DEFAULT 0.00,
    paid_amount DECIMAL(10,2) DEFAULT 0.00,
    status ENUM('UNPAID', 'PARTIALLY_PAID', 'PAID') DEFAULT 'UNPAID',
    generated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    settled_at TIMESTAMP NULL,
    FOREIGN KEY (visit_id) REFERENCES visits(id) ON DELETE CASCADE,
    FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS payments (
    id INT AUTO_INCREMENT PRIMARY KEY,
    invoice_id INT NOT NULL,
    amount DECIMAL(10,2) NOT NULL,
    payment_method ENUM('CASH', 'CARD', 'MOBILE_MONEY', 'BANK_TRANSFER', 'INSURANCE') DEFAULT 'CASH',
    paid_by_user_id INT,
    reference_no VARCHAR(80),
    paid_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (invoice_id) REFERENCES invoices(id) ON DELETE CASCADE,
    FOREIGN KEY (paid_by_user_id) REFERENCES users(id) ON DELETE SET NULL
);

-- Clinical documentation
CREATE TABLE IF NOT EXISTS medical_records (
    id INT AUTO_INCREMENT PRIMARY KEY,
    patient_id INT,
    doctor_id INT,
    appointment_id INT,
    visit_id INT,
    diagnosis TEXT,
    prescription TEXT,
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE SET NULL,
    FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE SET NULL,
    FOREIGN KEY (visit_id) REFERENCES visits(id) ON DELETE SET NULL
);

CREATE INDEX idx_appointments_date_status ON appointments(appointment_date, status);
CREATE INDEX idx_care_tasks_role_status ON care_tasks(assigned_role, status);
CREATE INDEX idx_care_tasks_visit_type ON care_tasks(visit_id, task_type);
CREATE INDEX idx_visits_stage_status ON visits(current_stage, status);

-- Operational reporting view
CREATE OR REPLACE VIEW v_operational_tasks AS
SELECT
    t.id AS task_id,
    t.visit_id,
    v.appointment_id,
    p.id AS patient_id,
    p.mrn,
    p.name AS patient_name,
    t.task_type,
    t.assigned_role,
    t.assigned_user_id,
    au.username AS assigned_user_name,
    t.status,
    t.priority,
    t.details,
    t.completion_notes,
    t.created_at,
    t.started_at,
    t.completed_at,
    v.current_stage,
    v.status AS visit_status,
    a.status AS appointment_status
FROM care_tasks t
JOIN visits v ON v.id = t.visit_id
JOIN patients p ON p.id = v.patient_id
LEFT JOIN appointments a ON a.id = v.appointment_id
LEFT JOIN users au ON au.id = t.assigned_user_id;

-- Seed data
INSERT INTO departments (name, description) VALUES
('Cardiology', 'Heart and cardiovascular care'),
('Neurology', 'Brain and nervous system care'),
('Orthopedics', 'Bones and musculoskeletal care'),
('Emergency', 'Emergency and critical response'),
('Laboratory', 'Diagnostics and pathology'),
('Pharmacy', 'Medication and dispensing')
ON DUPLICATE KEY UPDATE name = VALUES(name);

-- Password for all seed users: admin123 (SHA-256 + Base64)
INSERT INTO users (username, password, role, full_name) VALUES
('admin', 'JAvlGPq9JyTdtvBO6x2llnRI1+gxwIyPqCKAn3THIKk=', 'ADMIN', 'System Administrator'),
('doctor1', 'JAvlGPq9JyTdtvBO6x2llnRI1+gxwIyPqCKAn3THIKk=', 'DOCTOR', 'Dr. John Smith'),
('doctor2', 'JAvlGPq9JyTdtvBO6x2llnRI1+gxwIyPqCKAn3THIKk=', 'DOCTOR', 'Dr. Sarah Johnson'),
('reception', 'JAvlGPq9JyTdtvBO6x2llnRI1+gxwIyPqCKAn3THIKk=', 'RECEPTIONIST', 'Reception Desk'),
('nurse1', 'JAvlGPq9JyTdtvBO6x2llnRI1+gxwIyPqCKAn3THIKk=', 'NURSE', 'Nurse Emily Carter'),
('labtech1', 'JAvlGPq9JyTdtvBO6x2llnRI1+gxwIyPqCKAn3THIKk=', 'LAB_TECHNICIAN', 'Lab Tech Alex Kim'),
('pharma1', 'JAvlGPq9JyTdtvBO6x2llnRI1+gxwIyPqCKAn3THIKk=', 'PHARMACIST', 'Pharmacist Maya Lee'),
('billing1', 'JAvlGPq9JyTdtvBO6x2llnRI1+gxwIyPqCKAn3THIKk=', 'BILLING_OFFICER', 'Billing Officer Noah Green')
ON DUPLICATE KEY UPDATE username = VALUES(username);

INSERT INTO doctors (user_id, name, specialization, phone, email, department_id) VALUES
((SELECT id FROM users WHERE username = 'doctor1'), 'Dr. John Smith', 'Cardiologist', '555-0201', 'john.smith@hospital.local', 1),
((SELECT id FROM users WHERE username = 'doctor2'), 'Dr. Sarah Johnson', 'Neurologist', '555-0202', 'sarah.johnson@hospital.local', 2)
ON DUPLICATE KEY UPDATE name = VALUES(name);

INSERT INTO patients (mrn, name, date_of_birth, age, gender, phone, blood_group, emergency_contact_name, emergency_contact_phone) VALUES
('MRN-1001', 'Alice Brown', '1990-04-12', 35, 'Female', '555-0101', 'A+', 'Tom Brown', '555-1001'),
('MRN-1002', 'Bob Wilson', '1981-09-03', 45, 'Male', '555-0102', 'B+', 'Emma Wilson', '555-1002'),
('MRN-1003', 'Carol Davis', '1997-01-21', 29, 'Female', '555-0103', 'O+', 'Mark Davis', '555-1003')
ON DUPLICATE KEY UPDATE name = VALUES(name);

INSERT INTO appointments (patient_id, doctor_id, appointment_date, appointment_time, priority, reason, status, created_by)
SELECT
    (SELECT id FROM patients WHERE mrn = 'MRN-1001'),
    (SELECT id FROM doctors WHERE name = 'Dr. John Smith'),
    CURDATE(),
    '09:00:00',
    'HIGH',
    'Chest pain follow-up',
    'SCHEDULED',
    (SELECT id FROM users WHERE username = 'reception')
WHERE NOT EXISTS (
    SELECT 1 FROM appointments a
    WHERE a.patient_id = (SELECT id FROM patients WHERE mrn = 'MRN-1001')
      AND a.appointment_date = CURDATE()
      AND a.reason = 'Chest pain follow-up'
);

INSERT INTO appointments (patient_id, doctor_id, appointment_date, appointment_time, priority, reason, status, created_by)
SELECT
    (SELECT id FROM patients WHERE mrn = 'MRN-1002'),
    (SELECT id FROM doctors WHERE name = 'Dr. Sarah Johnson'),
    CURDATE(),
    '10:30:00',
    'NORMAL',
    'Migraine management',
    'SCHEDULED',
    (SELECT id FROM users WHERE username = 'reception')
WHERE NOT EXISTS (
    SELECT 1 FROM appointments a
    WHERE a.patient_id = (SELECT id FROM patients WHERE mrn = 'MRN-1002')
      AND a.appointment_date = CURDATE()
      AND a.reason = 'Migraine management'
);

INSERT INTO visits (patient_id, appointment_id, current_stage, status, created_by)
SELECT
    a.patient_id,
    a.id,
    'TRIAGE',
    'ACTIVE',
    (SELECT id FROM users WHERE username = 'reception')
FROM appointments a
WHERE a.reason = 'Chest pain follow-up'
  AND NOT EXISTS (
      SELECT 1 FROM visits v WHERE v.appointment_id = a.id
  )
LIMIT 1;

INSERT INTO care_tasks (visit_id, task_type, assigned_role, status, priority, details, created_by)
SELECT
    v.id,
    'TRIAGE',
    'NURSE',
    'PENDING',
    'HIGH',
    'Initial triage and vitals assessment',
    (SELECT id FROM users WHERE username = 'reception')
FROM visits v
JOIN appointments a ON a.id = v.appointment_id
WHERE a.reason = 'Chest pain follow-up'
  AND NOT EXISTS (
      SELECT 1 FROM care_tasks t
      WHERE t.visit_id = v.id
        AND t.task_type = 'TRIAGE'
        AND t.status IN ('PENDING', 'IN_PROGRESS')
  )
LIMIT 1;
