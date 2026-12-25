-- =====================================================================
-- CyberSeva - Secure Online Cyber Cafe Service Platform
-- MySQL 8.0 Database Schema
-- =====================================================================
-- NOTE: For local development run:
--   mysql -u root -p < database/database.sql
--   mysql -u root -p cyberseva < database/sample_data.sql
-- =====================================================================

CREATE DATABASE IF NOT EXISTS cyberseva
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE cyberseva;

-- ---------------------------------------------------------------------
-- Optional least-privilege application account (recommended over root).
-- Replace 'CHANGE_ME_STRONG_PASSWORD' before running in production.
-- ---------------------------------------------------------------------
-- CREATE USER IF NOT EXISTS 'cyberseva_app'@'localhost' IDENTIFIED BY 'CHANGE_ME_STRONG_PASSWORD';
-- GRANT SELECT, INSERT, UPDATE, DELETE ON cyberseva.* TO 'cyberseva_app'@'localhost';
-- FLUSH PRIVILEGES;

-- Drop in reverse dependency order for clean re-initialization (dev only)
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS activity_logs;
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS acknowledgements;
DROP TABLE IF EXISTS uploaded_documents;
DROP TABLE IF EXISTS service_requests;
DROP TABLE IF EXISTS service_required_documents;
DROP TABLE IF EXISTS services;
DROP TABLE IF EXISTS cyber_cafes;
DROP TABLE IF EXISTS admins;
DROP TABLE IF EXISTS customers;
DROP TABLE IF EXISTS users;
SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
-- 1. users (core identity & authentication table)
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(150) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    mobile VARCHAR(15) NOT NULL,
    role ENUM('CUSTOMER', 'ADMIN', 'CAFE_OWNER') NOT NULL,
    status ENUM('ACTIVE', 'PENDING', 'REJECTED', 'SUSPENDED') NOT NULL DEFAULT 'ACTIVE',
    failed_login_attempts INT NOT NULL DEFAULT 0,
    lock_until TIMESTAMP NULL DEFAULT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_email UNIQUE (email),
    INDEX idx_users_role_status (role, status)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 2. customers (customer profile details)
-- ---------------------------------------------------------------------
CREATE TABLE customers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    address VARCHAR(255) NULL,
    city VARCHAR(80) NULL,
    state VARCHAR(80) NULL,
    pincode VARCHAR(10) NULL,
    date_of_birth DATE NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_customers_user_id UNIQUE (user_id),
    CONSTRAINT fk_customers_user FOREIGN KEY (user_id)
        REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 3. admins (administrator profile details)
-- ---------------------------------------------------------------------
CREATE TABLE admins (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    employee_code VARCHAR(30) NOT NULL,
    department VARCHAR(80) NOT NULL DEFAULT 'Operations & Verification',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_admins_user_id UNIQUE (user_id),
    CONSTRAINT uk_admins_employee_code UNIQUE (employee_code),
    CONSTRAINT fk_admins_user FOREIGN KEY (user_id)
        REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 4. cyber_cafes (registered cyber cafes with admin approval workflow)
-- ---------------------------------------------------------------------
CREATE TABLE cyber_cafes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_user_id BIGINT NOT NULL,
    cafe_name VARCHAR(150) NOT NULL,
    business_address VARCHAR(255) NOT NULL,
    city VARCHAR(80) NOT NULL,
    pincode VARCHAR(10) NOT NULL,
    available_services VARCHAR(500) NOT NULL,
    verification_info VARCHAR(500) NOT NULL,
    license_number VARCHAR(80) NULL,
    approval_status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    approved_by BIGINT NULL,
    approved_at TIMESTAMP NULL DEFAULT NULL,
    rejection_reason VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_cyber_cafes_owner UNIQUE (owner_user_id),
    CONSTRAINT fk_cafes_owner FOREIGN KEY (owner_user_id)
        REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_cafes_approved_by FOREIGN KEY (approved_by)
        REFERENCES admins(id) ON DELETE SET NULL,
    INDEX idx_cafes_approval_city (approval_status, city)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 5. services (admin-configurable digital assistance services)
-- ---------------------------------------------------------------------
CREATE TABLE services (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(150) NOT NULL,
    category VARCHAR(80) NOT NULL,
    description TEXT NOT NULL,
    eligibility_criteria TEXT NOT NULL,
    instructions TEXT NOT NULL,
    service_fee DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    estimated_days INT NOT NULL DEFAULT 3,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_services_code UNIQUE (code),
    CONSTRAINT fk_services_admin FOREIGN KEY (created_by)
        REFERENCES admins(id) ON DELETE SET NULL,
    INDEX idx_services_active_category (is_active, category)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 6. service_required_documents (dynamic per-service document checklist)
-- ---------------------------------------------------------------------
CREATE TABLE service_required_documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    service_id BIGINT NOT NULL,
    document_code VARCHAR(50) NOT NULL,
    document_name VARCHAR(150) NOT NULL,
    is_mandatory BOOLEAN NOT NULL DEFAULT TRUE,
    allowed_types VARCHAR(50) NOT NULL DEFAULT 'PDF,JPG,PNG',
    max_size_kb INT NOT NULL DEFAULT 2048,
    instructions VARCHAR(500) NULL,
    display_order INT NOT NULL DEFAULT 1,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_service_doc_code UNIQUE (service_id, document_code),
    CONSTRAINT fk_srd_service FOREIGN KEY (service_id)
        REFERENCES services(id) ON DELETE CASCADE,
    INDEX idx_srd_service_active (service_id, is_active, display_order)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 7. service_requests (customer requests assigned to approved cafes)
-- ---------------------------------------------------------------------
CREATE TABLE service_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_number VARCHAR(30) NOT NULL,
    customer_id BIGINT NOT NULL,
    service_id BIGINT NOT NULL,
    assigned_cafe_id BIGINT NULL,
    assigned_by BIGINT NULL,
    assigned_at TIMESTAMP NULL DEFAULT NULL,
    status ENUM('PENDING', 'UNDER_REVIEW', 'APPROVED', 'ASSIGNED', 'IN_PROGRESS', 'COMPLETED', 'REJECTED')
        NOT NULL DEFAULT 'PENDING',
    customer_notes VARCHAR(1000) NULL,
    admin_remarks VARCHAR(1000) NULL,
    cafe_remarks VARCHAR(1000) NULL,
    retention_expires_at TIMESTAMP NULL DEFAULT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL DEFAULT NULL,
    CONSTRAINT uk_requests_number UNIQUE (request_number),
    CONSTRAINT fk_requests_customer FOREIGN KEY (customer_id)
        REFERENCES customers(id) ON DELETE RESTRICT,
    CONSTRAINT fk_requests_service FOREIGN KEY (service_id)
        REFERENCES services(id) ON DELETE RESTRICT,
    CONSTRAINT fk_requests_cafe FOREIGN KEY (assigned_cafe_id)
        REFERENCES cyber_cafes(id) ON DELETE SET NULL,
    CONSTRAINT fk_requests_admin FOREIGN KEY (assigned_by)
        REFERENCES admins(id) ON DELETE SET NULL,
    INDEX idx_requests_customer (customer_id, status),
    INDEX idx_requests_cafe (assigned_cafe_id, status),
    INDEX idx_requests_status_created (status, created_at)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 8. uploaded_documents (secure metadata; files live outside web root)
-- ---------------------------------------------------------------------
CREATE TABLE uploaded_documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_id BIGINT NOT NULL,
    required_document_id BIGINT NULL,
    uploaded_by_user_id BIGINT NOT NULL,
    stored_filename VARCHAR(100) NOT NULL,
    original_filename_sanitized VARCHAR(200) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    sha256_checksum CHAR(64) NOT NULL,
    storage_relative_path VARCHAR(255) NOT NULL,
    access_expires_at TIMESTAMP NOT NULL,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMP NULL DEFAULT NULL,
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_uploaded_docs_stored UNIQUE (stored_filename),
    CONSTRAINT fk_ud_request FOREIGN KEY (request_id)
        REFERENCES service_requests(id) ON DELETE CASCADE,
    CONSTRAINT fk_ud_req_doc FOREIGN KEY (required_document_id)
        REFERENCES service_required_documents(id) ON DELETE SET NULL,
    CONSTRAINT fk_ud_user FOREIGN KEY (uploaded_by_user_id)
        REFERENCES users(id) ON DELETE RESTRICT,
    INDEX idx_ud_request (request_id, is_deleted),
    INDEX idx_ud_expires (access_expires_at, is_deleted)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 9. acknowledgements (cafe-uploaded completion proof)
-- ---------------------------------------------------------------------
CREATE TABLE acknowledgements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_id BIGINT NOT NULL,
    cafe_id BIGINT NOT NULL,
    reference_number VARCHAR(100) NOT NULL,
    stored_filename VARCHAR(100) NOT NULL,
    original_filename_sanitized VARCHAR(200) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    sha256_checksum CHAR(64) NOT NULL,
    storage_relative_path VARCHAR(255) NOT NULL,
    remarks VARCHAR(1000) NULL,
    uploaded_by_user_id BIGINT NOT NULL,
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMP NULL DEFAULT NULL,
    CONSTRAINT uk_ack_request UNIQUE (request_id),
    CONSTRAINT uk_ack_stored UNIQUE (stored_filename),
    CONSTRAINT fk_ack_request FOREIGN KEY (request_id)
        REFERENCES service_requests(id) ON DELETE CASCADE,
    CONSTRAINT fk_ack_cafe FOREIGN KEY (cafe_id)
        REFERENCES cyber_cafes(id) ON DELETE RESTRICT,
    CONSTRAINT fk_ack_user FOREIGN KEY (uploaded_by_user_id)
        REFERENCES users(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 10. notifications (in-app notifications for all roles)
-- ---------------------------------------------------------------------
CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    request_id BIGINT NULL,
    title VARCHAR(150) NOT NULL,
    message VARCHAR(600) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id)
        REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_notif_request FOREIGN KEY (request_id)
        REFERENCES service_requests(id) ON DELETE SET NULL,
    INDEX idx_notif_user_read (user_id, is_read, created_at)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 11. activity_logs (security and operational audit trail)
-- ---------------------------------------------------------------------
CREATE TABLE activity_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL,
    actor_email VARCHAR(150) NULL,
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id BIGINT NULL,
    ip_address VARCHAR(45) NULL,
    user_agent VARCHAR(255) NULL,
    details VARCHAR(1000) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_logs_user FOREIGN KEY (user_id)
        REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_logs_action_created (action, created_at),
    INDEX idx_logs_user_created (user_id, created_at)
) ENGINE=InnoDB;
