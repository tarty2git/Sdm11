-- DB build script for H2 Database (Default Setup)
CREATE TABLE IF NOT EXISTS system_config (
    config_key VARCHAR(100) PRIMARY KEY,
    config_value VARCHAR(255) NOT NULL,
    description VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS sdm_users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL,
    is_locked BOOLEAN DEFAULT FALSE,
    failed_login_attempts INT DEFAULT 0,
    password_updated_at TIMESTAMP,
    is_enabled BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    doc_id VARCHAR(50) NOT NULL,
    title VARCHAR(255) NOT NULL,
    phase VARCHAR(100) NOT NULL,
    description VARCHAR(1000),
    filename VARCHAR(255),
    filepath VARCHAR(1000),
    file_type VARCHAR(50),
    version_num VARCHAR(50) DEFAULT '1.0',
    doc_code VARCHAR(100),
    app_code VARCHAR(3) NOT NULL,
    status VARCHAR(50) NOT NULL, -- PENDING_APPROVAL, APPROVED, REJECTED
    maker_username VARCHAR(100) NOT NULL,
    checker_username VARCHAR(100),
    checker_comments VARCHAR(1000),
    submitted_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    processed_status VARCHAR(50) DEFAULT 'NOT_PROCESSED' -- PROCESSED, NOT_PROCESSED, PROCESSING_FAILED
);

CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL,
    action_type VARCHAR(100) NOT NULL,
    details VARCHAR(1000),
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Seed configuration
INSERT INTO system_config (config_key, config_value, description) VALUES
('application_name', 'Software Development Document Environment', 'The configured name of this application'),
('auth_mode', 'DATABASE', 'Auth mode: DATABASE or LDAP'),
('ldap_url', 'ldap://localhost:389', 'LDAP Active Directory URL'),
('ldap_domain', 'cth.com', 'LDAP Active Directory Domain'),
('pickup_folder', 'documents-pickup', 'Configurable folder for system to auto-pickup documents'),
('mfa_enabled', 'false', 'Enable SMS or Email MFA (demo mode)'),
('notifications_enabled', 'false', 'Enable SMS or Email notifications for approvers');

-- Seed default users: admin/admin123 and maker/maker123 and checker/checker123
INSERT INTO sdm_users (username, password, role, is_locked, failed_login_attempts, password_updated_at, is_enabled) VALUES
('admin', '$2a$10$tZ92r6Ysh3m2eI31KstH2uYvXkIu6F7IisR4kGZ27gX2W7g/LgU4S', 'ADMIN', false, 0, CURRENT_TIMESTAMP, true),
('maker', '$2a$10$tZ92r6Ysh3m2eI31KstH2uYvXkIu6F7IisR4kGZ27gX2W7g/LgU4S', 'MAKER', false, 0, CURRENT_TIMESTAMP, true),
('checker', '$2a$10$tZ92r6Ysh3m2eI31KstH2uYvXkIu6F7IisR4kGZ27gX2W7g/LgU4S', 'CHECKER', false, 0, CURRENT_TIMESTAMP, true);
