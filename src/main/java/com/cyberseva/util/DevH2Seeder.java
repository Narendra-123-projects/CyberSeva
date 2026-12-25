package com.cyberseva.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * Initializes schema and demo data ONLY when running in explicit local H2 compatibility mode
 * (CYBERSEVA_DB_URL=jdbc:h2:... AND CYBERSEVA_AUTO_SEED=true).
 * Never executes against MySQL 8 production databases.
 */
public final class DevH2Seeder {
    private static final Logger LOG = LoggerFactory.getLogger(DevH2Seeder.class);

    private DevH2Seeder() {
    }

    public static void seedIfEnabled() {
        String url = AppConfig.getDbUrl();
        if (!AppConfig.isAutoSeedEnabled() || !url.startsWith("jdbc:h2:")) {
            return;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement()) {
            createTables(st);
            if (hasUsers(conn)) {
                LOG.info("Local H2 database already seeded; skipping demo inserts.");
                return;
            }
            seedDemoData(conn, st);
            LOG.info("Local H2 database initialized with CyberSeva schema and demo accounts.");
        } catch (Exception ex) {
            LOG.error("Failed to initialize local H2 demo database", ex);
        }
    }

    private static boolean hasUsers(Connection conn) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM users");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() && rs.getLong(1) > 0;
        }
    }

    private static void createTables(Statement st) throws Exception {
        st.execute("""
            CREATE TABLE IF NOT EXISTS users (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                email VARCHAR(150) NOT NULL UNIQUE,
                password_hash VARCHAR(100) NOT NULL,
                full_name VARCHAR(120) NOT NULL,
                mobile VARCHAR(15) NOT NULL,
                role VARCHAR(20) NOT NULL,
                status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
                failed_login_attempts INT NOT NULL DEFAULT 0,
                lock_until TIMESTAMP NULL,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )""");
        st.execute("""
            CREATE TABLE IF NOT EXISTS customers (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                user_id BIGINT NOT NULL UNIQUE,
                address VARCHAR(255) NULL,
                city VARCHAR(80) NULL,
                state VARCHAR(80) NULL,
                pincode VARCHAR(10) NULL,
                date_of_birth DATE NULL,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (user_id) REFERENCES users(id)
            )""");
        st.execute("""
            CREATE TABLE IF NOT EXISTS admins (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                user_id BIGINT NOT NULL UNIQUE,
                employee_code VARCHAR(30) NOT NULL UNIQUE,
                department VARCHAR(80) NOT NULL,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (user_id) REFERENCES users(id)
            )""");
        st.execute("""
            CREATE TABLE IF NOT EXISTS cyber_cafes (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                owner_user_id BIGINT NOT NULL UNIQUE,
                cafe_name VARCHAR(150) NOT NULL,
                business_address VARCHAR(255) NOT NULL,
                city VARCHAR(80) NOT NULL,
                pincode VARCHAR(10) NOT NULL,
                available_services VARCHAR(500) NOT NULL,
                verification_info VARCHAR(500) NOT NULL,
                license_number VARCHAR(80) NULL,
                approval_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                approved_by BIGINT NULL,
                approved_at TIMESTAMP NULL,
                rejection_reason VARCHAR(255) NULL,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (owner_user_id) REFERENCES users(id)
            )""");
        st.execute("""
            CREATE TABLE IF NOT EXISTS services (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                code VARCHAR(40) NOT NULL UNIQUE,
                name VARCHAR(150) NOT NULL,
                category VARCHAR(80) NOT NULL,
                description TEXT NOT NULL,
                eligibility_criteria TEXT NOT NULL,
                instructions TEXT NOT NULL,
                service_fee DECIMAL(10,2) NOT NULL DEFAULT 0.00,
                estimated_days INT NOT NULL DEFAULT 3,
                is_active BOOLEAN NOT NULL DEFAULT TRUE,
                created_by BIGINT NULL,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )""");
        st.execute("""
            CREATE TABLE IF NOT EXISTS service_required_documents (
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
                updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                UNIQUE (service_id, document_code),
                FOREIGN KEY (service_id) REFERENCES services(id)
            )""");
        st.execute("""
            CREATE TABLE IF NOT EXISTS service_requests (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                request_number VARCHAR(30) NOT NULL UNIQUE,
                customer_id BIGINT NOT NULL,
                service_id BIGINT NOT NULL,
                assigned_cafe_id BIGINT NULL,
                assigned_by BIGINT NULL,
                assigned_at TIMESTAMP NULL,
                status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                customer_notes VARCHAR(1000) NULL,
                admin_remarks VARCHAR(1000) NULL,
                cafe_remarks VARCHAR(1000) NULL,
                retention_expires_at TIMESTAMP NULL,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                completed_at TIMESTAMP NULL,
                FOREIGN KEY (customer_id) REFERENCES customers(id),
                FOREIGN KEY (service_id) REFERENCES services(id),
                FOREIGN KEY (assigned_cafe_id) REFERENCES cyber_cafes(id)
            )""");
        st.execute("""
            CREATE TABLE IF NOT EXISTS uploaded_documents (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                request_id BIGINT NOT NULL,
                required_document_id BIGINT NULL,
                uploaded_by_user_id BIGINT NOT NULL,
                stored_filename VARCHAR(100) NOT NULL UNIQUE,
                original_filename_sanitized VARCHAR(200) NOT NULL,
                content_type VARCHAR(100) NOT NULL,
                file_size_bytes BIGINT NOT NULL,
                sha256_checksum CHAR(64) NOT NULL,
                storage_relative_path VARCHAR(255) NOT NULL,
                access_expires_at TIMESTAMP NOT NULL,
                is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
                deleted_at TIMESTAMP NULL,
                uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (request_id) REFERENCES service_requests(id)
            )""");
        st.execute("""
            CREATE TABLE IF NOT EXISTS acknowledgements (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                request_id BIGINT NOT NULL UNIQUE,
                cafe_id BIGINT NOT NULL,
                reference_number VARCHAR(100) NOT NULL,
                stored_filename VARCHAR(100) NOT NULL UNIQUE,
                original_filename_sanitized VARCHAR(200) NOT NULL,
                content_type VARCHAR(100) NOT NULL,
                file_size_bytes BIGINT NOT NULL,
                sha256_checksum CHAR(64) NOT NULL,
                storage_relative_path VARCHAR(255) NOT NULL,
                remarks VARCHAR(1000) NULL,
                uploaded_by_user_id BIGINT NOT NULL,
                uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
                deleted_at TIMESTAMP NULL,
                FOREIGN KEY (request_id) REFERENCES service_requests(id)
            )""");
        st.execute("""
            CREATE TABLE IF NOT EXISTS notifications (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                user_id BIGINT NOT NULL,
                request_id BIGINT NULL,
                title VARCHAR(150) NOT NULL,
                message VARCHAR(600) NOT NULL,
                is_read BOOLEAN NOT NULL DEFAULT FALSE,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )""");
        st.execute("""
            CREATE TABLE IF NOT EXISTS activity_logs (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                user_id BIGINT NULL,
                actor_email VARCHAR(150) NULL,
                action VARCHAR(80) NOT NULL,
                entity_type VARCHAR(50) NOT NULL,
                entity_id BIGINT NULL,
                ip_address VARCHAR(45) NULL,
                user_agent VARCHAR(255) NULL,
                details VARCHAR(1000) NULL,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )""");
    }

    private static void seedDemoData(Connection conn, Statement st) throws Exception {
        // Real BCrypt cost-12 hashes matching database/sample_data.sql
        st.execute("""
            INSERT INTO users (email, password_hash, full_name, mobile, role, status) VALUES
            ('admin@cyberseva.local', '$2a$12$ZXRa3hY9zQyWIfp5GUTCMO/9UCMVquUUcZ/NOQHhktiRG0uCtVJIu', 'CyberSeva Administrator', '9000000001', 'ADMIN', 'ACTIVE'),
            ('aarav@cyberseva.local', '$2a$12$eASd8L1qUoZofNN5MykiA.hgAq78JQQHHoihyR03Wu8z.hBWSfzG2', 'Aarav Kulkarni', '9876543210', 'CUSTOMER', 'ACTIVE'),
            ('cafe@cyberseva.local',  '$2a$12$snE16C8aYHlmlTgPxB8TK.fsVbrxn.ifHM6Hm/90WO32vHEHJfk1G', 'Rohan Patil', '9123456780', 'CAFE_OWNER', 'ACTIVE')
            """);

        st.execute("INSERT INTO admins (user_id, employee_code, department) SELECT id, 'EMP-ADMIN-001', 'Operations & Verification' FROM users WHERE email = 'admin@cyberseva.local'");
        st.execute("INSERT INTO customers (user_id, address, city, state, pincode, date_of_birth) SELECT id, '42 MG Road, Camp', 'Pune', 'Maharashtra', '411001', '2002-05-14' FROM users WHERE email = 'aarav@cyberseva.local'");
        st.execute("""
            INSERT INTO cyber_cafes (owner_user_id, cafe_name, business_address, city, pincode, available_services,
                                     verification_info, license_number, approval_status, approved_by, approved_at)
            SELECT u.id, 'Shree Digital Seva Kendra', 'Shop 12, Station Road', 'Pune', '411001',
                   'MahaDBT Scholarship, PAN Card Assistance, Aadhaar Update Assistance, Online Form Filling, Scanning & Printing',
                   'Verified Shop Act License and local business utility bill', 'MH-PN-SHOP-2026-101',
                   'APPROVED', a.id, CURRENT_TIMESTAMP
            FROM users u JOIN admins a ON a.employee_code = 'EMP-ADMIN-001' WHERE u.email = 'cafe@cyberseva.local'
            """);

        st.execute("""
            INSERT INTO services (code, name, category, description, eligibility_criteria, instructions, service_fee, estimated_days, is_active, created_by)
            SELECT 'MAHADBT_SCHOLAR', 'MahaDBT Scholarship Application Assistance', 'Scholarship',
                   'Assisted document preparation and form entry support for MahaDBT scholarship portals through a verified cyber café. Note: CyberSeva does not submit directly to government portals.',
                   'Students domiciled in Maharashtra enrolled in eligible post-matric/higher education courses.',
                   'Upload clear scanned copies of all mandatory documents. Keep your registered mobile number active for OTP steps at the cyber café.',
                   100.00, 3, TRUE, a.id FROM admins a WHERE a.employee_code = 'EMP-ADMIN-001'
            """);
        st.execute("""
            INSERT INTO services (code, name, category, description, eligibility_criteria, instructions, service_fee, estimated_days, is_active, created_by)
            SELECT 'PAN_ASSIST', 'PAN Card Application Assistance', 'Identity & Tax',
                   'Assisted preparation of new PAN card or correction request forms through an approved cyber café operator.',
                   'Indian citizens and eligible applicants requiring a new PAN or correction.',
                   'Ensure name and date of birth match across identity and address proofs.',
                   120.00, 4, TRUE, a.id FROM admins a WHERE a.employee_code = 'EMP-ADMIN-001'
            """);
        st.execute("""
            INSERT INTO services (code, name, category, description, eligibility_criteria, instructions, service_fee, estimated_days, is_active, created_by)
            SELECT 'AADHAAR_UPDATE', 'Aadhaar Update Assistance', 'Identity',
                   'Document verification assistance and online demographic update request guidance via an authorized cyber café.',
                   'Existing Aadhaar holders requiring demographic/address updates.',
                   'Upload valid supporting proof matching the exact update requested.',
                   80.00, 2, TRUE, a.id FROM admins a WHERE a.employee_code = 'EMP-ADMIN-001'
            """);
        st.execute("""
            INSERT INTO services (code, name, category, description, eligibility_criteria, instructions, service_fee, estimated_days, is_active, created_by)
            SELECT 'ONLINE_FORM', 'General Online Form Filling', 'Digital Services',
                   'Assisted form filling for competitive exams, college admissions, and other verified online applications.',
                   'Open to all registered CyberSeva customers.',
                   'Mention the target portal name and deadline in the Additional Notes box.',
                   50.00, 2, TRUE, a.id FROM admins a WHERE a.employee_code = 'EMP-ADMIN-001'
            """);

        // Dynamic document requirements
        st.execute("INSERT INTO service_required_documents (service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, instructions, display_order, is_active) SELECT id, 'AADHAAR_CARD', 'Aadhaar Card', TRUE, 'PDF,JPG,PNG', 2048, 'Upload clear front and back copy.', 1, TRUE FROM services WHERE code = 'MAHADBT_SCHOLAR'");
        st.execute("INSERT INTO service_required_documents (service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, instructions, display_order, is_active) SELECT id, 'PREV_MARKSHEET', 'Previous Year Marksheet', TRUE, 'PDF,JPG,PNG', 2048, 'Latest passed academic year marksheet.', 2, TRUE FROM services WHERE code = 'MAHADBT_SCHOLAR'");
        st.execute("INSERT INTO service_required_documents (service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, instructions, display_order, is_active) SELECT id, 'INCOME_CERT', 'Income Certificate', TRUE, 'PDF', 2048, 'Valid family income certificate from competent authority.', 3, TRUE FROM services WHERE code = 'MAHADBT_SCHOLAR'");
        st.execute("INSERT INTO service_required_documents (service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, instructions, display_order, is_active) SELECT id, 'CASTE_CERT', 'Caste Certificate (if applicable)', FALSE, 'PDF,JPG,PNG', 2048, 'Upload if applying under a reserved category.', 4, TRUE FROM services WHERE code = 'MAHADBT_SCHOLAR'");
        st.execute("INSERT INTO service_required_documents (service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, instructions, display_order, is_active) SELECT id, 'BANK_PASSBOOK', 'Bank Passbook First Page', TRUE, 'PDF,JPG,PNG', 2048, 'Aadhaar-seeded student bank account clearly showing IFSC.', 5, TRUE FROM services WHERE code = 'MAHADBT_SCHOLAR'");
        st.execute("INSERT INTO service_required_documents (service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, instructions, display_order, is_active) SELECT id, 'PASSPORT_PHOTO', 'Passport-Size Photograph', TRUE, 'JPG,PNG', 512, 'Recent color photo on plain light background.', 6, TRUE FROM services WHERE code = 'MAHADBT_SCHOLAR'");

        st.execute("INSERT INTO service_required_documents (service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, instructions, display_order, is_active) SELECT id, 'ID_PROOF', 'Proof of Identity (Aadhaar/Passport/Voter ID)', TRUE, 'PDF,JPG,PNG', 2048, 'Must clearly display full name and DOB.', 1, TRUE FROM services WHERE code = 'PAN_ASSIST'");
        st.execute("INSERT INTO service_required_documents (service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, instructions, display_order, is_active) SELECT id, 'ADDRESS_PROOF', 'Proof of Address', TRUE, 'PDF,JPG,PNG', 2048, 'Utility bill, Aadhaar, or bank statement.', 2, TRUE FROM services WHERE code = 'PAN_ASSIST'");
        st.execute("INSERT INTO service_required_documents (service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, instructions, display_order, is_active) SELECT id, 'PHOTO', 'Passport-Size Photograph', TRUE, 'JPG,PNG', 512, 'Recent clear color photograph.', 3, TRUE FROM services WHERE code = 'PAN_ASSIST'");
        st.execute("INSERT INTO service_required_documents (service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, instructions, display_order, is_active) SELECT id, 'SIGNATURE', 'Scanned Signature', TRUE, 'JPG,PNG', 512, 'Black/blue ink signature on white paper.', 4, TRUE FROM services WHERE code = 'PAN_ASSIST'");

        st.execute("INSERT INTO service_required_documents (service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, instructions, display_order, is_active) SELECT id, 'AADHAAR_COPY', 'Existing Aadhaar Card Copy', TRUE, 'PDF,JPG,PNG', 2048, 'Clear scan of existing Aadhaar card.', 1, TRUE FROM services WHERE code = 'AADHAAR_UPDATE'");
        st.execute("INSERT INTO service_required_documents (service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, instructions, display_order, is_active) SELECT id, 'SUPPORTING_PROOF', 'Supporting Document for Update', TRUE, 'PDF,JPG,PNG', 2048, 'Official document supporting the requested change.', 2, TRUE FROM services WHERE code = 'AADHAAR_UPDATE'");

        st.execute("INSERT INTO service_required_documents (service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, instructions, display_order, is_active) SELECT id, 'PRIMARY_ID', 'Primary ID Proof', TRUE, 'PDF,JPG,PNG', 2048, 'Government-issued photo ID.', 1, TRUE FROM services WHERE code = 'ONLINE_FORM'");
        st.execute("INSERT INTO service_required_documents (service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, instructions, display_order, is_active) SELECT id, 'SUPPORTING_DOCS', 'Supporting Document / Notification', FALSE, 'PDF,JPG,PNG', 3072, 'Optional exam/college form guidelines or marksheet.', 2, TRUE FROM services WHERE code = 'ONLINE_FORM'");
    }
}
