-- OpenHCMS Phase 3: Multilingual Services, Transparent Pricing History, Public Website & Compliance

CREATE TABLE services (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    code VARCHAR(60) NOT NULL,
    category VARCHAR(80) NOT NULL,
    default_name VARCHAR(200) NOT NULL,
    default_description TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_published BOOLEAN NOT NULL DEFAULT FALSE,
    display_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_services_org_code UNIQUE (organization_id, code),
    CONSTRAINT fk_services_organization FOREIGN KEY (organization_id) REFERENCES organizations (id)
);

CREATE INDEX idx_services_org_cat ON services (organization_id, category);

CREATE TABLE service_translations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    service_id BIGINT NOT NULL,
    language_code VARCHAR(10) NOT NULL,
    service_name VARCHAR(200) NOT NULL,
    description TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    reviewed_by_user_id BIGINT NULL,
    reviewed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_service_trans_lang UNIQUE (service_id, language_code),
    CONSTRAINT fk_service_trans_service FOREIGN KEY (service_id) REFERENCES services (id) ON DELETE CASCADE,
    CONSTRAINT fk_service_trans_lang FOREIGN KEY (language_code) REFERENCES languages (code),
    CONSTRAINT chk_service_trans_status CHECK (status IN ('DRAFT', 'PENDING_REVIEW', 'PUBLISHED'))
);

CREATE TABLE pricing (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    service_id BIGINT NOT NULL,
    branch_id BIGINT NULL,
    doctor_id BIGINT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    effective_from DATE NOT NULL,
    effective_until DATE NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_published BOOLEAN NOT NULL DEFAULT FALSE,
    notes VARCHAR(500),
    updated_by_user_id BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pricing_organization FOREIGN KEY (organization_id) REFERENCES organizations (id),
    CONSTRAINT fk_pricing_service FOREIGN KEY (service_id) REFERENCES services (id) ON DELETE CASCADE,
    CONSTRAINT fk_pricing_branch FOREIGN KEY (branch_id) REFERENCES branches (id),
    CONSTRAINT chk_pricing_amount CHECK (amount >= 0)
);

CREATE INDEX idx_pricing_org_service ON pricing (organization_id, service_id);
CREATE INDEX idx_pricing_published ON pricing (organization_id, is_published, is_active);

-- Immutable historical pricing snapshots
CREATE TABLE pricing_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pricing_id BIGINT NOT NULL,
    organization_id BIGINT NOT NULL,
    service_id BIGINT NOT NULL,
    previous_amount DECIMAL(12, 2) NULL,
    new_amount DECIMAL(12, 2) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    effective_from DATE NOT NULL,
    change_reason VARCHAR(500),
    changed_by_user_id BIGINT NULL,
    changed_by_email VARCHAR(180),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pricing_hist_pricing FOREIGN KEY (pricing_id) REFERENCES pricing (id) ON DELETE CASCADE,
    CONSTRAINT fk_pricing_hist_org FOREIGN KEY (organization_id) REFERENCES organizations (id)
);

CREATE INDEX idx_pricing_hist_pricing_id ON pricing_history (pricing_id, changed_at);

CREATE TABLE website_pages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    slug VARCHAR(120) NOT NULL,
    page_type VARCHAR(40) NOT NULL DEFAULT 'CUSTOM',
    is_published BOOLEAN NOT NULL DEFAULT FALSE,
    display_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_website_pages_org_slug UNIQUE (organization_id, slug),
    CONSTRAINT fk_website_pages_org FOREIGN KEY (organization_id) REFERENCES organizations (id),
    CONSTRAINT chk_website_page_type CHECK (page_type IN (
        'HOME', 'ABOUT', 'DEPARTMENTS', 'TREATMENTS', 'PATIENT_RIGHTS',
        'PATIENT_RESPONSIBILITIES', 'POLICIES', 'CONTACT', 'EMERGENCY', 'CUSTOM'
    ))
);

CREATE TABLE page_translations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    page_id BIGINT NOT NULL,
    language_code VARCHAR(10) NOT NULL,
    title VARCHAR(255) NOT NULL,
    body TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    reviewed_by_user_id BIGINT NULL,
    reviewed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_page_trans_lang UNIQUE (page_id, language_code),
    CONSTRAINT fk_page_trans_page FOREIGN KEY (page_id) REFERENCES website_pages (id) ON DELETE CASCADE,
    CONSTRAINT fk_page_trans_lang FOREIGN KEY (language_code) REFERENCES languages (code),
    CONSTRAINT chk_page_trans_status CHECK (status IN ('DRAFT', 'PENDING_REVIEW', 'PUBLISHED'))
);

CREATE TABLE compliance_requirements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    category VARCHAR(40) NOT NULL,
    description TEXT,
    source_citation VARCHAR(255),
    effective_date DATE,
    review_date DATE,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    evidence_notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_compliance_org FOREIGN KEY (organization_id) REFERENCES organizations (id),
    CONSTRAINT chk_compliance_category CHECK (category IN (
        'MANDATORY_REGULATORY', 'ORGANIZATION_SPECIFIC', 'OPTIONAL_PLATFORM'
    )),
    CONSTRAINT chk_compliance_status CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLIANT', 'NOT_APPLICABLE'))
);

CREATE INDEX idx_compliance_org_id ON compliance_requirements (organization_id);
