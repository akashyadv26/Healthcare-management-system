-- OpenHCMS Phase 1 Seed Data: Languages, Granular Permissions, and Default System Roles
-- NOTE: No default user accounts or passwords are seeded here. Use POST /api/v1/setup/initialize.

-- 1. Supported Languages (extensible registry)
INSERT INTO languages (code, name, native_name, is_rtl, is_active, display_order) VALUES
    ('en', 'English', 'English', FALSE, TRUE, 1),
    ('mr', 'Marathi', 'मराठी', FALSE, TRUE, 2),
    ('hi', 'Hindi', 'हिन्दी', FALSE, TRUE, 3);

-- 2. Granular Permissions (module:action)
INSERT INTO permissions (code, name, module_name, description) VALUES
    ('platform:manage', 'Manage Platform', 'platform', 'Manage platform-level configuration, organizations, and system settings'),
    ('system:health', 'View System Health', 'platform', 'View system health and operational diagnostics'),
    ('org:read', 'View Organization', 'organization', 'View organization profile and details'),
    ('org:manage', 'Manage Organization', 'organization', 'Create and update organization profile and branding'),
    ('branch:read', 'View Branches', 'branch', 'View organization branches'),
    ('branch:manage', 'Manage Branches', 'branch', 'Create, update, and deactivate branches'),
    ('user:read', 'View Users', 'user', 'View user accounts within organization scope'),
    ('user:manage', 'Manage Users', 'user', 'Create, update, and activate/deactivate users'),
    ('role:read', 'View Roles & Permissions', 'rbac', 'View roles and permission catalog'),
    ('role:manage', 'Manage Roles & Permissions', 'rbac', 'Configure custom roles and permission assignments'),
    ('settings:read', 'View Settings', 'settings', 'View organization configuration settings'),
    ('settings:manage', 'Manage Settings', 'settings', 'Update organization configuration settings'),
    ('audit:read', 'View Audit Logs', 'audit', 'View immutable security and activity audit logs'),
    ('patient:read', 'View Patients', 'patient', 'View authorized patient records'),
    ('patient:write', 'Manage Patients', 'patient', 'Register and update patient profiles'),
    ('doctor:read', 'View Doctors', 'doctor', 'View doctor profiles and schedules'),
    ('doctor:manage', 'Manage Doctors', 'doctor', 'Register and manage doctor profiles, slots, and leaves'),
    ('staff:read', 'View Staff', 'staff', 'View staff profiles'),
    ('staff:manage', 'Manage Staff', 'staff', 'Manage staff profiles and departments'),
    ('appointment:read', 'View Appointments', 'appointment', 'View appointment schedules'),
    ('appointment:write', 'Manage Appointments', 'appointment', 'Book, reschedule, cancel, and check in appointments'),
    ('consultation:read', 'View Consultations', 'consultation', 'View consultation notes'),
    ('consultation:write', 'Record Consultations', 'consultation', 'Record clinical notes, symptoms, and diagnosis'),
    ('prescription:read', 'View Prescriptions', 'prescription', 'View prescriptions'),
    ('prescription:write', 'Create Prescriptions', 'prescription', 'Create and update prescriptions'),
    ('medical_record:read', 'View Medical Records', 'medical_record', 'Access authorized patient medical records'),
    ('medical_record:write', 'Update Medical Records', 'medical_record', 'Record clinical observations and nursing notes'),
    ('lab:read', 'View Lab Requests & Results', 'laboratory', 'View lab requests and reports'),
    ('lab:request', 'Request Lab Tests', 'laboratory', 'Order diagnostic laboratory tests'),
    ('lab:manage', 'Manage Laboratory', 'laboratory', 'Process samples, enter results, and upload lab reports'),
    ('pharmacy:read', 'View Pharmacy', 'pharmacy', 'View medicine catalogue and stock'),
    ('pharmacy:manage', 'Manage Pharmacy', 'pharmacy', 'Manage medicines, batches, dispensing, and pharmacy billing'),
    ('billing:read', 'View Invoices', 'billing', 'View invoices and billing records'),
    ('billing:write', 'Manage Invoices', 'billing', 'Generate and update invoices'),
    ('payment:read', 'View Payments', 'payment', 'View payment and refund records'),
    ('payment:write', 'Manage Payments', 'payment', 'Record payments and refunds'),
    ('service:read', 'View Services', 'services', 'View healthcare services catalogue'),
    ('service:manage', 'Manage Services', 'services', 'Create and manage healthcare services'),
    ('pricing:read', 'View Pricing', 'pricing', 'View service and consultation pricing'),
    ('pricing:manage', 'Manage Pricing', 'pricing', 'Create and update pricing records'),
    ('pricing:publish', 'Publish Pricing', 'pricing', 'Publish and unpublish public price lists'),
    ('content:read', 'View Website Content', 'content', 'View website pages and announcements'),
    ('content:manage', 'Manage Website Content', 'content', 'Create and publish public website pages'),
    ('translation:manage', 'Manage Translations', 'localization', 'Create and edit draft translations'),
    ('translation:review', 'Review & Publish Translations', 'localization', 'Approve and publish reviewed translations'),
    ('report:read', 'View Reports', 'reports', 'View operational and financial dashboards and reports'),
    ('report:export', 'Export Reports', 'reports', 'Export operational and financial reports as CSV/PDF'),
    ('notification:read', 'View Notifications', 'notification', 'View in-app notifications'),
    ('notification:manage', 'Manage Notifications', 'notification', 'Configure notification templates and channels'),
    ('document:read', 'View Documents', 'document', 'Download authorized documents'),
    ('document:write', 'Upload Documents', 'document', 'Upload and manage documents'),
    ('compliance:read', 'View Compliance Checklist', 'compliance', 'View regulatory compliance checklist'),
    ('compliance:manage', 'Manage Compliance Checklist', 'compliance', 'Update regulatory compliance records'),
    ('self:profile', 'Manage Own Profile', 'patient_portal', 'View and update own patient profile'),
    ('self:appointments', 'Manage Own Appointments', 'patient_portal', 'Book and view own appointments'),
    ('self:records', 'View Own Records', 'patient_portal', 'View own prescriptions and laboratory reports'),
    ('self:bills', 'View Own Bills', 'patient_portal', 'View own invoices and payment history');

-- 3. Default System Roles (9 roles)
INSERT INTO roles (organization_id, role_scope, code, name, description, is_system, is_active) VALUES
    (NULL, 'SYSTEM', 'PLATFORM_ADMIN', 'Platform Administrator', 'Manages platform-level settings, organizations, and system health', TRUE, TRUE),
    (NULL, 'SYSTEM', 'ORG_ADMIN', 'Organization Administrator', 'Manages hospital/clinic profile, branches, users, roles, services, pricing, website, and reports', TRUE, TRUE),
    (NULL, 'SYSTEM', 'RECEPTIONIST', 'Receptionist', 'Registers patients, manages appointments, check-ins, and billing generation', TRUE, TRUE),
    (NULL, 'SYSTEM', 'DOCTOR', 'Doctor', 'Conducts consultations, writes prescriptions, accesses authorized records, requests lab tests', TRUE, TRUE),
    (NULL, 'SYSTEM', 'NURSE', 'Nurse', 'Views assigned patients and records nursing observations and records', TRUE, TRUE),
    (NULL, 'SYSTEM', 'PHARMACIST', 'Pharmacist', 'Manages medicines, batch stock, dispensing, and pharmacy billing', TRUE, TRUE),
    (NULL, 'SYSTEM', 'LAB_STAFF', 'Laboratory Staff', 'Processes lab requests, updates status, and uploads diagnostic results', TRUE, TRUE),
    (NULL, 'SYSTEM', 'ACCOUNTANT', 'Accountant', 'Manages invoices, payments, refunds, and financial reports', TRUE, TRUE),
    (NULL, 'SYSTEM', 'PATIENT', 'Patient', 'Self-service portal for profile, appointments, prescriptions, reports, and bills', TRUE, TRUE);

-- 4. Default Role-Permission Mappings
-- PLATFORM_ADMIN gets platform + governance + read-only operational catalog visibility
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.role_scope = 'SYSTEM' AND r.code = 'PLATFORM_ADMIN'
  AND p.code IN (
    'platform:manage', 'system:health', 'org:read', 'org:manage',
    'branch:read', 'user:read', 'user:manage', 'role:read', 'role:manage',
    'settings:read', 'settings:manage', 'audit:read', 'compliance:read', 'compliance:manage',
    'notification:read', 'notification:manage'
  );

-- ORG_ADMIN
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.role_scope = 'SYSTEM' AND r.code = 'ORG_ADMIN'
  AND p.code IN (
    'org:read', 'org:manage', 'branch:read', 'branch:manage',
    'user:read', 'user:manage', 'role:read', 'role:manage',
    'settings:read', 'settings:manage', 'audit:read',
    'patient:read', 'doctor:read', 'doctor:manage', 'staff:read', 'staff:manage',
    'appointment:read', 'appointment:write',
    'service:read', 'service:manage', 'pricing:read', 'pricing:manage', 'pricing:publish',
    'content:read', 'content:manage', 'translation:manage', 'translation:review',
    'report:read', 'report:export', 'billing:read', 'payment:read',
    'notification:read', 'notification:manage', 'document:read', 'document:write',
    'compliance:read', 'compliance:manage', 'lab:read', 'pharmacy:read'
  );

-- RECEPTIONIST
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.role_scope = 'SYSTEM' AND r.code = 'RECEPTIONIST'
  AND p.code IN (
    'org:read', 'branch:read', 'patient:read', 'patient:write',
    'doctor:read', 'appointment:read', 'appointment:write',
    'service:read', 'pricing:read', 'billing:read', 'billing:write',
    'payment:read', 'payment:write', 'notification:read', 'document:read'
  );

-- DOCTOR
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.role_scope = 'SYSTEM' AND r.code = 'DOCTOR'
  AND p.code IN (
    'org:read', 'branch:read', 'patient:read', 'doctor:read',
    'appointment:read', 'consultation:read', 'consultation:write',
    'prescription:read', 'prescription:write',
    'medical_record:read', 'medical_record:write',
    'lab:read', 'lab:request', 'service:read', 'pricing:read',
    'document:read', 'document:write', 'notification:read', 'report:read'
  );

-- NURSE
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.role_scope = 'SYSTEM' AND r.code = 'NURSE'
  AND p.code IN (
    'org:read', 'branch:read', 'patient:read', 'appointment:read',
    'consultation:read', 'prescription:read',
    'medical_record:read', 'medical_record:write',
    'lab:read', 'document:read', 'notification:read'
  );

-- PHARMACIST
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.role_scope = 'SYSTEM' AND r.code = 'PHARMACIST'
  AND p.code IN (
    'org:read', 'branch:read', 'prescription:read',
    'pharmacy:read', 'pharmacy:manage',
    'billing:read', 'billing:write', 'payment:read', 'payment:write',
    'notification:read'
  );

-- LAB_STAFF
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.role_scope = 'SYSTEM' AND r.code = 'LAB_STAFF'
  AND p.code IN (
    'org:read', 'branch:read', 'patient:read',
    'lab:read', 'lab:manage', 'document:read', 'document:write',
    'notification:read'
  );

-- ACCOUNTANT
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.role_scope = 'SYSTEM' AND r.code = 'ACCOUNTANT'
  AND p.code IN (
    'org:read', 'branch:read', 'service:read', 'pricing:read',
    'billing:read', 'billing:write', 'payment:read', 'payment:write',
    'report:read', 'report:export', 'notification:read'
  );

-- PATIENT
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.role_scope = 'SYSTEM' AND r.code = 'PATIENT'
  AND p.code IN (
    'self:profile', 'self:appointments', 'self:records', 'self:bills',
    'notification:read'
  );
