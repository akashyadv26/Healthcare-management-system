-- OpenHCMS Phase 6: Access-Controlled Document Vault & DPDP Consent Records

CREATE TABLE documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    owner_type VARCHAR(40) NOT NULL,
    owner_id BIGINT NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    mime_type VARCHAR(120) NOT NULL,
    size_bytes BIGINT NOT NULL,
    sha256_checksum VARCHAR(64) NOT NULL,
    storage_provider VARCHAR(30) NOT NULL DEFAULT 'LOCAL',
    storage_key VARCHAR(500) NOT NULL,
    uploaded_by_user_id BIGINT NOT NULL,
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_docs_org FOREIGN KEY (organization_id) REFERENCES organizations (id)
);

CREATE INDEX idx_docs_org_owner ON documents (organization_id, owner_type, owner_id);

CREATE TABLE consent_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    purpose VARCHAR(120) NOT NULL,
    notice_version VARCHAR(40) NOT NULL,
    language_code VARCHAR(10) NOT NULL DEFAULT 'en',
    granted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    withdrawn_at TIMESTAMP NULL,
    recorded_by_user_id BIGINT NULL,
    CONSTRAINT fk_consent_org FOREIGN KEY (organization_id) REFERENCES organizations (id),
    CONSTRAINT fk_consent_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_consent_lang FOREIGN KEY (language_code) REFERENCES languages (code)
);

CREATE INDEX idx_consent_org_patient ON consent_records (organization_id, patient_id);
