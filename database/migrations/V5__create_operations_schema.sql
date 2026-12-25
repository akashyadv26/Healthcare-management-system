-- OpenHCMS Phase 5: Laboratory, Optional Pharmacy, Billing, Payments & Notifications

CREATE TABLE laboratory_tests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    code VARCHAR(60) NOT NULL,
    name VARCHAR(180) NOT NULL,
    category VARCHAR(80),
    price DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    reference_range VARCHAR(120),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_lab_tests_org_code UNIQUE (organization_id, code),
    CONSTRAINT fk_lab_tests_org FOREIGN KEY (organization_id) REFERENCES organizations (id)
);

CREATE TABLE laboratory_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    consultation_id BIGINT NULL,
    test_id BIGINT NOT NULL,
    sample_reference VARCHAR(80),
    status VARCHAR(30) NOT NULL DEFAULT 'REQUESTED',
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_lab_req_org FOREIGN KEY (organization_id) REFERENCES organizations (id),
    CONSTRAINT fk_lab_req_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_lab_req_test FOREIGN KEY (test_id) REFERENCES laboratory_tests (id),
    CONSTRAINT chk_lab_req_status CHECK (status IN ('REQUESTED', 'SAMPLE_COLLECTED', 'PROCESSING', 'COMPLETED', 'CANCELLED'))
);

CREATE TABLE laboratory_results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_id BIGINT NOT NULL,
    result_value TEXT NOT NULL,
    remarks TEXT,
    entered_by_user_id BIGINT NOT NULL,
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_lab_res_req FOREIGN KEY (request_id) REFERENCES laboratory_requests (id) ON DELETE CASCADE
);

CREATE TABLE medicines (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    code VARCHAR(60) NOT NULL,
    name VARCHAR(200) NOT NULL,
    category VARCHAR(80),
    unit VARCHAR(40) NOT NULL DEFAULT 'TABLET',
    reorder_level INT NOT NULL DEFAULT 10,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_medicines_org_code UNIQUE (organization_id, code),
    CONSTRAINT fk_medicines_org FOREIGN KEY (organization_id) REFERENCES organizations (id)
);

CREATE TABLE medicine_batches (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    medicine_id BIGINT NOT NULL,
    batch_number VARCHAR(80) NOT NULL,
    expiry_date DATE NOT NULL,
    purchase_price DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    selling_price DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    quantity_available INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_batch_medicine FOREIGN KEY (medicine_id) REFERENCES medicines (id) ON DELETE CASCADE,
    CONSTRAINT chk_batch_qty CHECK (quantity_available >= 0)
);

CREATE TABLE pharmacy_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    patient_id BIGINT NULL,
    prescription_id BIGINT NULL,
    transaction_type VARCHAR(30) NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(12, 2) NOT NULL,
    total_amount DECIMAL(12, 2) NOT NULL,
    created_by_user_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pharm_tx_org FOREIGN KEY (organization_id) REFERENCES organizations (id),
    CONSTRAINT fk_pharm_tx_batch FOREIGN KEY (batch_id) REFERENCES medicine_batches (id),
    CONSTRAINT chk_pharm_tx_type CHECK (transaction_type IN ('PURCHASE', 'DISPENSE', 'RETURN', 'ADJUSTMENT'))
);

CREATE TABLE invoices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    branch_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    invoice_number VARCHAR(60) NOT NULL,
    subtotal_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    discount_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    total_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    paid_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    balance_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    status VARCHAR(30) NOT NULL DEFAULT 'ISSUED',
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_invoices_org_num UNIQUE (organization_id, invoice_number),
    CONSTRAINT fk_invoices_org FOREIGN KEY (organization_id) REFERENCES organizations (id),
    CONSTRAINT fk_invoices_branch FOREIGN KEY (branch_id) REFERENCES branches (id),
    CONSTRAINT fk_invoices_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT chk_invoices_status CHECK (status IN ('ISSUED', 'PARTIALLY_PAID', 'PAID', 'REFUNDED', 'CANCELLED'))
);

CREATE TABLE invoice_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_id BIGINT NOT NULL,
    item_type VARCHAR(30) NOT NULL DEFAULT 'SERVICE',
    description VARCHAR(255) NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    unit_price DECIMAL(12, 2) NOT NULL,
    line_total DECIMAL(12, 2) NOT NULL,
    CONSTRAINT fk_inv_item_inv FOREIGN KEY (invoice_id) REFERENCES invoices (id) ON DELETE CASCADE
);

CREATE TABLE payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    invoice_id BIGINT NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    reference_number VARCHAR(120),
    is_refund BOOLEAN NOT NULL DEFAULT FALSE,
    recorded_by_user_id BIGINT NOT NULL,
    paid_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_payments_org FOREIGN KEY (organization_id) REFERENCES organizations (id),
    CONSTRAINT fk_payments_inv FOREIGN KEY (invoice_id) REFERENCES invoices (id),
    CONSTRAINT chk_payment_method CHECK (payment_method IN ('CASH', 'UPI', 'CARD', 'BANK_TRANSFER', 'OTHER'))
);

CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    user_id BIGINT NULL,
    channel VARCHAR(20) NOT NULL DEFAULT 'IN_APP',
    category VARCHAR(40) NOT NULL DEFAULT 'SYSTEM',
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notif_org FOREIGN KEY (organization_id) REFERENCES organizations (id),
    CONSTRAINT chk_notif_channel CHECK (channel IN ('IN_APP', 'EMAIL', 'SMS'))
);

CREATE INDEX idx_invoices_org_status ON invoices (organization_id, status);
CREATE INDEX idx_notif_org_user ON notifications (organization_id, user_id, is_read);
