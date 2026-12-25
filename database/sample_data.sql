-- =====================================================================
-- CyberSeva - Sample Development Data (LOCAL DEVELOPMENT ONLY!)
-- Do NOT use these demo passwords in production.
-- All password hashes are genuine BCrypt (cost=12) hashes.
--
-- Demo Login Accounts:
--   Admin       : admin@cyberseva.local  / Admin@12345
--   Customer    : aarav@cyberseva.local  / Customer@123
--   Cafe Owner  : cafe@cyberseva.local   / CafeOwner@123   (APPROVED)
-- =====================================================================

USE cyberseva;

-- Demo Users
INSERT INTO users (email, password_hash, full_name, mobile, role, status) VALUES
('admin@cyberseva.local', '$2a$12$ZXRa3hY9zQyWIfp5GUTCMO/9UCMVquUUcZ/NOQHhktiRG0uCtVJIu', 'CyberSeva Administrator', '9000000001', 'ADMIN', 'ACTIVE'),
('aarav@cyberseva.local', '$2a$12$eASd8L1qUoZofNN5MykiA.hgAq78JQQHHoihyR03Wu8z.hBWSfzG2', 'Aarav Kulkarni', '9876543210', 'CUSTOMER', 'ACTIVE'),
('cafe@cyberseva.local',  '$2a$12$snE16C8aYHlmlTgPxB8TK.fsVbrxn.ifHM6Hm/90WO32vHEHJfk1G', 'Rohan Patil', '9123456780', 'CAFE_OWNER', 'ACTIVE');

-- Admin Profile
INSERT INTO admins (user_id, employee_code, department)
SELECT id, 'EMP-ADMIN-001', 'Operations & Verification'
FROM users WHERE email = 'admin@cyberseva.local';

-- Customer Profile
INSERT INTO customers (user_id, address, city, state, pincode, date_of_birth)
SELECT id, '42 MG Road, Camp', 'Pune', 'Maharashtra', '411001', '2002-05-14'
FROM users WHERE email = 'aarav@cyberseva.local';

-- Approved Cyber Cafe
INSERT INTO cyber_cafes (owner_user_id, cafe_name, business_address, city, pincode, available_services,
                         verification_info, license_number, approval_status, approved_by, approved_at)
SELECT u.id, 'Shree Digital Seva Kendra', 'Shop 12, Station Road', 'Pune', '411001',
       'MahaDBT Scholarship, PAN Card Assistance, Aadhaar Update Assistance, Online Form Filling, Scanning & Printing',
       'Verified Shop Act License and local business utility bill', 'MH-PN-SHOP-2026-101',
       'APPROVED', a.id, NOW()
FROM users u
JOIN admins a ON a.employee_code = 'EMP-ADMIN-001'
WHERE u.email = 'cafe@cyberseva.local';

-- Services (Admin-Configurable)
INSERT INTO services (code, name, category, description, eligibility_criteria, instructions, service_fee, estimated_days, is_active, created_by)
SELECT 'MAHADBT_SCHOLAR', 'MahaDBT Scholarship Application Assistance', 'Scholarship',
       'Assisted document preparation and form entry support for MahaDBT scholarship portals through a verified cyber café. Note: CyberSeva does not submit directly to government portals.',
       'Students domiciled in Maharashtra enrolled in eligible post-matric/higher education courses.',
       'Upload clear scanned copies of all mandatory documents. Keep your registered mobile number active for OTP steps at the cyber café.',
       100.00, 3, TRUE, a.id
FROM admins a WHERE a.employee_code = 'EMP-ADMIN-001';

INSERT INTO services (code, name, category, description, eligibility_criteria, instructions, service_fee, estimated_days, is_active, created_by)
SELECT 'PAN_ASSIST', 'PAN Card Application Assistance', 'Identity & Tax',
       'Assisted preparation of new PAN card or correction request forms through an approved cyber café operator.',
       'Indian citizens and eligible applicants requiring a new PAN or correction.',
       'Ensure name and date of birth match across identity and address proofs.',
       120.00, 4, TRUE, a.id
FROM admins a WHERE a.employee_code = 'EMP-ADMIN-001';

INSERT INTO services (code, name, category, description, eligibility_criteria, instructions, service_fee, estimated_days, is_active, created_by)
SELECT 'AADHAAR_UPDATE', 'Aadhaar Update Assistance', 'Identity',
       'Document verification assistance and online demographic update request guidance via an authorized cyber café.',
       'Existing Aadhaar holders requiring demographic/address updates.',
       'Upload valid supporting proof matching the exact update requested.',
       80.00, 2, TRUE, a.id
FROM admins a WHERE a.employee_code = 'EMP-ADMIN-001';

INSERT INTO services (code, name, category, description, eligibility_criteria, instructions, service_fee, estimated_days, is_active, created_by)
SELECT 'ONLINE_FORM', 'General Online Form Filling', 'Digital Services',
       'Assisted form filling for competitive exams, college admissions, and other verified online applications.',
       'Open to all registered CyberSeva customers.',
       'Mention the target portal name and deadline in the Additional Notes box.',
       50.00, 2, TRUE, a.id
FROM admins a WHERE a.employee_code = 'EMP-ADMIN-001';

-- Dynamic Document Requirements: MahaDBT Scholarship
INSERT INTO service_required_documents (service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, instructions, display_order, is_active)
SELECT id, 'AADHAAR_CARD', 'Aadhaar Card', TRUE, 'PDF,JPG,PNG', 2048, 'Upload clear front and back copy.', 1, TRUE FROM services WHERE code = 'MAHADBT_SCHOLAR'
UNION ALL
SELECT id, 'PREV_MARKSHEET', 'Previous Year Marksheet', TRUE, 'PDF,JPG,PNG', 2048, 'Latest passed academic year marksheet.', 2, TRUE FROM services WHERE code = 'MAHADBT_SCHOLAR'
UNION ALL
SELECT id, 'INCOME_CERT', 'Income Certificate', TRUE, 'PDF', 2048, 'Valid family income certificate from competent authority.', 3, TRUE FROM services WHERE code = 'MAHADBT_SCHOLAR'
UNION ALL
SELECT id, 'CASTE_CERT', 'Caste Certificate (if applicable)', FALSE, 'PDF,JPG,PNG', 2048, 'Upload if applying under a reserved category.', 4, TRUE FROM services WHERE code = 'MAHADBT_SCHOLAR'
UNION ALL
SELECT id, 'BANK_PASSBOOK', 'Bank Passbook First Page', TRUE, 'PDF,JPG,PNG', 2048, 'Aadhaar-seeded student bank account clearly showing IFSC.', 5, TRUE FROM services WHERE code = 'MAHADBT_SCHOLAR'
UNION ALL
SELECT id, 'PASSPORT_PHOTO', 'Passport-Size Photograph', TRUE, 'JPG,PNG', 512, 'Recent color photo on plain light background.', 6, TRUE FROM services WHERE code = 'MAHADBT_SCHOLAR';

-- Dynamic Document Requirements: PAN Card Assistance
INSERT INTO service_required_documents (service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, instructions, display_order, is_active)
SELECT id, 'ID_PROOF', 'Proof of Identity (Aadhaar/Passport/Voter ID)', TRUE, 'PDF,JPG,PNG', 2048, 'Must clearly display full name and DOB.', 1, TRUE FROM services WHERE code = 'PAN_ASSIST'
UNION ALL
SELECT id, 'ADDRESS_PROOF', 'Proof of Address', TRUE, 'PDF,JPG,PNG', 2048, 'Utility bill, Aadhaar, or bank statement.', 2, TRUE FROM services WHERE code = 'PAN_ASSIST'
UNION ALL
SELECT id, 'PHOTO', 'Passport-Size Photograph', TRUE, 'JPG,PNG', 512, 'Recent clear color photograph.', 3, TRUE FROM services WHERE code = 'PAN_ASSIST'
UNION ALL
SELECT id, 'SIGNATURE', 'Scanned Signature', TRUE, 'JPG,PNG', 512, 'Black/blue ink signature on white paper.', 4, TRUE FROM services WHERE code = 'PAN_ASSIST';

-- Dynamic Document Requirements: Aadhaar Update Assistance
INSERT INTO service_required_documents (service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, instructions, display_order, is_active)
SELECT id, 'AADHAAR_COPY', 'Existing Aadhaar Card Copy', TRUE, 'PDF,JPG,PNG', 2048, 'Clear scan of existing Aadhaar card.', 1, TRUE FROM services WHERE code = 'AADHAAR_UPDATE'
UNION ALL
SELECT id, 'SUPPORTING_PROOF', 'Supporting Document for Update', TRUE, 'PDF,JPG,PNG', 2048, 'Official document supporting the requested change.', 2, TRUE FROM services WHERE code = 'AADHAAR_UPDATE';

-- Dynamic Document Requirements: General Online Form Filling
INSERT INTO service_required_documents (service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, instructions, display_order, is_active)
SELECT id, 'PRIMARY_ID', 'Primary ID Proof', TRUE, 'PDF,JPG,PNG', 2048, 'Government-issued photo ID.', 1, TRUE FROM services WHERE code = 'ONLINE_FORM'
UNION ALL
SELECT id, 'SUPPORTING_DOCS', 'Supporting Document / Notification', FALSE, 'PDF,JPG,PNG', 3072, 'Optional exam/college form guidelines or marksheet.', 2, TRUE FROM services WHERE code = 'ONLINE_FORM';
