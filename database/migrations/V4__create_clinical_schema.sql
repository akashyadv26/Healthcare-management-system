-- OpenHCMS Phase 4: Core Clinical Management Schema

CREATE TABLE patients (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    user_id BIGINT NULL,
    patient_uid VARCHAR(40) NOT NULL,
    full_name VARCHAR(180) NOT NULL,
    mobile_number VARCHAR(30),
    email VARCHAR(160),
    date_of_birth DATE,
    gender VARCHAR(20),
    address TEXT,
    emergency_contact_name VARCHAR(160),
    emergency_contact_phone VARCHAR(30),
    allergies TEXT,
    existing_conditions TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP NULL,
    CONSTRAINT uq_patients_org_uid UNIQUE (organization_id, patient_uid),
    CONSTRAINT fk_patients_org FOREIGN KEY (organization_id) REFERENCES organizations (id),
    CONSTRAINT fk_patients_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE INDEX idx_patients_org_name ON patients (organization_id, full_name);
CREATE INDEX idx_patients_org_mobile ON patients (organization_id, mobile_number);
CREATE INDEX idx_patients_org_email ON patients (organization_id, email);

CREATE TABLE doctors (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    user_id BIGINT NULL,
    default_branch_id BIGINT NULL,
    full_name VARCHAR(180) NOT NULL,
    qualification VARCHAR(200),
    specialization VARCHAR(150) NOT NULL,
    registration_number VARCHAR(100),
    experience_years INT NOT NULL DEFAULT 0,
    consultation_fee DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    working_hours VARCHAR(255),
    slot_duration_minutes INT NOT NULL DEFAULT 15,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP NULL,
    CONSTRAINT fk_doctors_org FOREIGN KEY (organization_id) REFERENCES organizations (id),
    CONSTRAINT fk_doctors_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_doctors_branch FOREIGN KEY (default_branch_id) REFERENCES branches (id)
);

CREATE INDEX idx_doctors_org_spec ON doctors (organization_id, specialization);

CREATE TABLE staff (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    user_id BIGINT NULL,
    branch_id BIGINT NULL,
    employee_code VARCHAR(40) NOT NULL,
    full_name VARCHAR(180) NOT NULL,
    department VARCHAR(120),
    designation VARCHAR(120) NOT NULL,
    joining_date DATE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP NULL,
    CONSTRAINT uq_staff_org_code UNIQUE (organization_id, employee_code),
    CONSTRAINT fk_staff_org FOREIGN KEY (organization_id) REFERENCES organizations (id),
    CONSTRAINT fk_staff_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_staff_branch FOREIGN KEY (branch_id) REFERENCES branches (id)
);

CREATE TABLE appointments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    branch_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    appointment_type VARCHAR(30) NOT NULL DEFAULT 'IN_PERSON',
    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED',
    scheduled_start TIMESTAMP NOT NULL,
    scheduled_end TIMESTAMP NOT NULL,
    reason VARCHAR(500),
    notes TEXT,
    created_by_user_id BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_appt_org FOREIGN KEY (organization_id) REFERENCES organizations (id),
    CONSTRAINT fk_appt_branch FOREIGN KEY (branch_id) REFERENCES branches (id),
    CONSTRAINT fk_appt_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_appt_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id),
    CONSTRAINT chk_appt_type CHECK (appointment_type IN ('IN_PERSON', 'FOLLOW_UP', 'EMERGENCY', 'OTHER')),
    CONSTRAINT chk_appt_status CHECK (status IN ('SCHEDULED', 'CONFIRMED', 'CHECKED_IN', 'COMPLETED', 'CANCELLED', 'MISSED'))
);

CREATE INDEX idx_appt_org_doctor_time ON appointments (organization_id, doctor_id, scheduled_start, scheduled_end);
CREATE INDEX idx_appt_org_patient ON appointments (organization_id, patient_id);

CREATE TABLE consultations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    appointment_id BIGINT NULL,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    symptoms TEXT,
    diagnosis TEXT,
    clinical_notes TEXT,
    observations TEXT,
    follow_up_date DATE,
    consultation_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_consult_org FOREIGN KEY (organization_id) REFERENCES organizations (id),
    CONSTRAINT fk_consult_appt FOREIGN KEY (appointment_id) REFERENCES appointments (id),
    CONSTRAINT fk_consult_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_consult_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id)
);

CREATE TABLE prescriptions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    consultation_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    prescription_number VARCHAR(50) NOT NULL,
    general_instructions TEXT,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_rx_org_number UNIQUE (organization_id, prescription_number),
    CONSTRAINT fk_rx_org FOREIGN KEY (organization_id) REFERENCES organizations (id),
    CONSTRAINT fk_rx_consult FOREIGN KEY (consultation_id) REFERENCES consultations (id),
    CONSTRAINT fk_rx_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_rx_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id)
);

CREATE TABLE prescription_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    prescription_id BIGINT NOT NULL,
    medicine_name VARCHAR(200) NOT NULL,
    dosage VARCHAR(100) NOT NULL,
    frequency VARCHAR(100) NOT NULL,
    duration VARCHAR(100) NOT NULL,
    instructions TEXT,
    CONSTRAINT fk_rx_item_rx FOREIGN KEY (prescription_id) REFERENCES prescriptions (id) ON DELETE CASCADE
);

CREATE TABLE medical_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    consultation_id BIGINT NULL,
    recorded_by_user_id BIGINT NOT NULL,
    record_type VARCHAR(40) NOT NULL DEFAULT 'CLINICAL_NOTE',
    title VARCHAR(200) NOT NULL,
    content TEXT NOT NULL,
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_medrec_org FOREIGN KEY (organization_id) REFERENCES organizations (id),
    CONSTRAINT fk_medrec_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_medrec_consult FOREIGN KEY (consultation_id) REFERENCES consultations (id)
);

CREATE INDEX idx_medrec_org_patient ON medical_records (organization_id, patient_id);
