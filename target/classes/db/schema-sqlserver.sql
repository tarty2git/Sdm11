-- DB build script for MS SQL Server Database
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'system_config')
BEGIN
    CREATE TABLE system_config (
        config_key VARCHAR(100) PRIMARY KEY,
        config_value VARCHAR(255) NOT NULL,
        description VARCHAR(255)
    );
END;

IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'sdm_users')
BEGIN
    CREATE TABLE sdm_users (
        id INT IDENTITY(1,1) PRIMARY KEY,
        username VARCHAR(100) NOT NULL UNIQUE,
        password VARCHAR(255) NOT NULL,
        role VARCHAR(50) NOT NULL,
        is_locked BIT DEFAULT 0,
        failed_login_attempts INT DEFAULT 0,
        password_updated_at DATETIME,
        is_enabled BIT DEFAULT 1,
        created_at DATETIME DEFAULT GETDATE()
    );
END;

IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'documents')
BEGIN
    CREATE TABLE documents (
        id INT IDENTITY(1,1) PRIMARY KEY,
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
        status VARCHAR(50) NOT NULL,
        maker_username VARCHAR(100) NOT NULL,
        checker_username VARCHAR(100),
        checker_comments VARCHAR(1000),
        submitted_at DATETIME DEFAULT GETDATE(),
        processed_status VARCHAR(50) DEFAULT 'NOT_PROCESSED'
    );
END;

IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'audit_logs')
BEGIN
    CREATE TABLE audit_logs (
        id INT IDENTITY(1,1) PRIMARY KEY,
        username VARCHAR(100) NOT NULL,
        action_type VARCHAR(100) NOT NULL,
        details VARCHAR(1000),
        timestamp DATETIME DEFAULT GETDATE()
    );
END;

-- Seed configurations
IF NOT EXISTS (SELECT * FROM system_config WHERE config_key = 'application_name')
    INSERT INTO system_config (config_key, config_value, description) VALUES ('application_name', 'Software Development Document Environment', 'The configured name of this application');
IF NOT EXISTS (SELECT * FROM system_config WHERE config_key = 'auth_mode')
    INSERT INTO system_config (config_key, config_value, description) VALUES ('auth_mode', 'DATABASE', 'Auth mode: DATABASE or LDAP');
IF NOT EXISTS (SELECT * FROM system_config WHERE config_key = 'ldap_url')
    INSERT INTO system_config (config_key, config_value, description) VALUES ('ldap_url', 'ldap://localhost:389', 'LDAP Active Directory URL');
IF NOT EXISTS (SELECT * FROM system_config WHERE config_key = 'ldap_domain')
    INSERT INTO system_config (config_key, config_value, description) VALUES ('ldap_domain', 'cth.com', 'LDAP Active Directory Domain');
IF NOT EXISTS (SELECT * FROM system_config WHERE config_key = 'pickup_folder')
    INSERT INTO system_config (config_key, config_value, description) VALUES ('pickup_folder', 'documents-pickup', 'Configurable folder for system to auto-pickup documents');
IF NOT EXISTS (SELECT * FROM system_config WHERE config_key = 'mfa_enabled')
    INSERT INTO system_config (config_key, config_value, description) VALUES ('mfa_enabled', 'false', 'Enable SMS or Email MFA (demo mode)');
IF NOT EXISTS (SELECT * FROM system_config WHERE config_key = 'notifications_enabled')
    INSERT INTO system_config (config_key, config_value, description) VALUES ('notifications_enabled', 'false', 'Enable SMS or Email notifications for approvers');

-- Default users (admin/admin123, maker/maker123, checker/checker123)
IF NOT EXISTS (SELECT * FROM sdm_users WHERE username = 'admin')
    INSERT INTO sdm_users (username, password, role, is_locked, failed_login_attempts, password_updated_at, is_enabled) VALUES ('admin', '$2a$10$tZ92r6Ysh3m2eI31KstH2uYvXkIu6F7IisR4kGZ27gX2W7g/LgU4S', 'ADMIN', 0, 0, GETDATE(), 1);
IF NOT EXISTS (SELECT * FROM sdm_users WHERE username = 'maker')
    INSERT INTO sdm_users (username, password, role, is_locked, failed_login_attempts, password_updated_at, is_enabled) VALUES ('maker', '$2a$10$tZ92r6Ysh3m2eI31KstH2uYvXkIu6F7IisR4kGZ27gX2W7g/LgU4S', 'MAKER', 0, 0, GETDATE(), 1);
IF NOT EXISTS (SELECT * FROM sdm_users WHERE username = 'checker')
    INSERT INTO sdm_users (username, password, role, is_locked, failed_login_attempts, password_updated_at, is_enabled) VALUES ('checker', '$2a$10$tZ92r6Ysh3m2eI31KstH2uYvXkIu6F7IisR4kGZ27gX2W7g/LgU4S', 'CHECKER', 0, 0, GETDATE(), 1);
