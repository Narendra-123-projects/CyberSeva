package com.cyberseva;

import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.exception.ResourceNotFoundException;
import com.cyberseva.exception.UnauthorizedException;
import com.cyberseva.exception.ValidationException;
import com.cyberseva.model.ApprovalStatus;
import com.cyberseva.model.RequestStatus;
import com.cyberseva.model.Role;
import com.cyberseva.model.ServiceRequiredDocument;
import com.cyberseva.model.UploadedDocument;
import com.cyberseva.security.LoginAttemptService;
import com.cyberseva.security.PasswordUtil;
import com.cyberseva.service.AcknowledgementService;
import com.cyberseva.service.AuthService;
import com.cyberseva.service.CafeService;
import com.cyberseva.service.DocumentService;
import com.cyberseva.service.NotificationService;
import com.cyberseva.service.RetentionCleanupService;
import com.cyberseva.service.ServiceCatalogService;
import com.cyberseva.service.ServiceRequestService;
import com.cyberseva.util.DatabaseConnection;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Full end-to-end integration test executing real JDBC PreparedStatements against H2 (MySQL mode).
 * Verifies authentication, SQLi protection, cafe approval workflow, dynamic checklist enforcement,
 * IDOR protection, document upload/download, acknowledgement completion, and retention purging.
 */
class CyberSevaWorkflowIntegrationTest {

    private static final byte[] VALID_PDF = "%PDF-1.4\n1 0 obj\n<< /Type /Catalog >>\nendobj\n".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] VALID_PNG = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00};

    private AuthService authService;
    private CafeService cafeService;
    private ServiceCatalogService catalogService;
    private ServiceRequestService requestService;
    private DocumentService documentService;
    private AcknowledgementService ackService;
    private NotificationService notificationService;
    private RetentionCleanupService retentionService;

    @BeforeEach
    void setUp(@TempDir Path uploadDir) throws Exception {
        System.setProperty("security.bcrypt.cost", "4");
        System.setProperty("db.url", "jdbc:h2:mem:cyberseva_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        System.setProperty("upload.baseDir", uploadDir.toString());
        System.setProperty("security.login.maxAttempts", "5");
        System.setProperty("security.login.ipMaxAttempts", "50");
        LoginAttemptService.resetAll();

        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:cyberseva_test_" + System.nanoTime() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        ds.setUser("sa");
        ds.setPassword("");
        DatabaseConnection.initialize(ds);

        createSchemaAndSeedAdmin();

        authService = new AuthService();
        cafeService = new CafeService();
        catalogService = new ServiceCatalogService();
        requestService = new ServiceRequestService();
        documentService = new DocumentService();
        ackService = new AcknowledgementService();
        notificationService = new NotificationService();
        retentionService = new RetentionCleanupService();
    }

    @Test
    void completeEndToEndWorkflowAndSecurityChecks() throws Exception {
        // 1. SQL Injection login attempt fails cleanly
        assertThrows(CyberSevaException.class, () ->
                authService.authenticate("' OR '1'='1' --", "anything", Role.ADMIN, "127.0.0.1", "JUnit"));

        // 2. Register two customers (role is always CUSTOMER)
        long cust1Id = authService.registerCustomer(
                "Aarav Kulkarni", "aarav@example.com", "9876543210",
                "Customer@123", "Customer@123", "MG Road", "Pune", "Maharashtra", "411001", "2002-05-14",
                "127.0.0.1", "JUnit");
        long cust2Id = authService.registerCustomer(
                "Priya Deshmukh", "priya@example.com", "9876543211",
                "Customer@456", "Customer@456", "FC Road", "Pune", "Maharashtra", "411004", "2003-08-22",
                "127.0.0.1", "JUnit");

        // Duplicate email rejected
        assertThrows(ValidationException.class, () ->
                authService.registerCustomer(
                        "Dup", "aarav@example.com", "9876543219",
                        "Customer@123", "Customer@123", null, null, null, null, null,
                        "127.0.0.1", "JUnit"));

        AuthService.AuthResult cust1Auth = authService.authenticate("aarav@example.com", "Customer@123", Role.CUSTOMER, "127.0.0.1", "JUnit");
        AuthService.AuthResult cust2Auth = authService.authenticate("priya@example.com", "Customer@456", Role.CUSTOMER, "127.0.0.1", "JUnit");
        assertEquals(Role.CUSTOMER, cust1Auth.user().getRole());

        // 3. Register two cyber cafes (forced PENDING)
        long cafe1Id = authService.registerCafeOwner(
                "Rohan Patil", "Shree Digital Cafe", "cafe1@example.com", "9123456780",
                "CafePass@123", "CafePass@123", "Station Road", "Pune", "411001",
                "MahaDBT, PAN, Aadhaar", "Shop Act MH-PN-101", "MH-101", "127.0.0.1", "JUnit");
        long cafe2Id = authService.registerCafeOwner(
                "Sneha Joshi", "QuickNet Hub", "cafe2@example.com", "9123456781",
                "CafePass@456", "CafePass@456", "Kothrud", "Pune", "411038",
                "Online Forms", "Shop Act MH-PN-202", "MH-202", "127.0.0.1", "JUnit");

        // Pending cafe CANNOT log in
        assertThrows(CyberSevaException.class, () ->
                authService.authenticate("cafe1@example.com", "CafePass@123", Role.CAFE_OWNER, "127.0.0.1", "JUnit"));

        // Non-admin CANNOT approve cafe
        assertThrows(UnauthorizedException.class, () ->
                cafeService.reviewCafe(Role.CAFE_OWNER, 999L, 999L, "cafe1@example.com",
                        cafe1Id, ApprovalStatus.APPROVED, null, "127.0.0.1", "JUnit"));

        // 4. Admin logs in and approves both cafes
        AuthService.AuthResult adminAuth = authService.authenticate("admin@cyberseva.local", "Admin@12345", Role.ADMIN, "127.0.0.1", "JUnit");
        cafeService.reviewCafe(Role.ADMIN, adminAuth.user().getId(), adminAuth.profileId(), "admin@cyberseva.local",
                cafe1Id, ApprovalStatus.APPROVED, null, "127.0.0.1", "JUnit");
        cafeService.reviewCafe(Role.ADMIN, adminAuth.user().getId(), adminAuth.profileId(), "admin@cyberseva.local",
                cafe2Id, ApprovalStatus.APPROVED, null, "127.0.0.1", "JUnit");

        AuthService.AuthResult cafe1Auth = authService.authenticate("cafe1@example.com", "CafePass@123", Role.CAFE_OWNER, "127.0.0.1", "JUnit");
        AuthService.AuthResult cafe2Auth = authService.authenticate("cafe2@example.com", "CafePass@456", Role.CAFE_OWNER, "127.0.0.1", "JUnit");

        // 5. Admin creates service + dynamic document checklist (1 mandatory, 1 optional)
        long svcId = catalogService.createService(
                Role.ADMIN, adminAuth.user().getId(), adminAuth.profileId(), "admin@cyberseva.local",
                "MAHADBT_SCHOLAR", "MahaDBT Scholarship Assistance", "Scholarship",
                "Assisted scholarship application", "Maharashtra domicile students", "Upload clear scans",
                "100.00", "3", "127.0.0.1", "JUnit");
        long mandatoryDocId = catalogService.addRequiredDocument(
                Role.ADMIN, adminAuth.user().getId(), "admin@cyberseva.local",
                svcId, "AADHAAR", "Aadhaar Card", true, "PDF,JPG,PNG", "2048", "Front & back", "1", "127.0.0.1", "JUnit");
        long optionalDocId = catalogService.addRequiredDocument(
                Role.ADMIN, adminAuth.user().getId(), "admin@cyberseva.local",
                svcId, "CASTE_CERT", "Caste Certificate", false, "PDF,PNG", "2048", "If applicable", "2", "127.0.0.1", "JUnit");

        List<ServiceRequiredDocument> checklist = catalogService.getRequiredDocuments(svcId, true);
        assertEquals(2, checklist.size());

        // 6. Missing mandatory document MUST be rejected
        assertThrows(ValidationException.class, () ->
                requestService.submitRequest(cust1Id, cust1Auth.user().getId(), "aarav@example.com",
                        svcId, "Missing mandatory doc", Map.of(), "127.0.0.1", "JUnit"));

        // 7. Submit valid request with mandatory PDF + optional PNG
        long requestId = requestService.submitRequest(
                cust1Id, cust1Auth.user().getId(), "aarav@example.com",
                svcId, "Scholarship FY 2026",
                Map.of(
                        mandatoryDocId, new ServiceRequestService.UploadPayload(mandatoryDocId, "aadhaar.pdf", "application/pdf", new ByteArrayInputStream(VALID_PDF)),
                        optionalDocId, new ServiceRequestService.UploadPayload(optionalDocId, "caste.png", "image/png", new ByteArrayInputStream(VALID_PNG))
                ),
                "127.0.0.1", "JUnit");

        List<UploadedDocument> uploadedDocs = documentService.listForRequest(requestId, Role.CUSTOMER, cust1Id, null);
        assertEquals(2, uploadedDocs.size());
        long docId = uploadedDocs.get(0).getId();

        // 8. IDOR: Customer 2 CANNOT access Customer 1's request or document
        assertThrows(UnauthorizedException.class, () ->
                requestService.getAuthorizedRequest(requestId, Role.CUSTOMER, cust2Id, null));
        assertThrows(UnauthorizedException.class, () ->
                documentService.authorizeAndLocate(docId, Role.CUSTOMER, cust2Auth.user().getId(), "priya@example.com", cust2Id, null, "127.0.0.1", "JUnit"));

        // 9. Admin assigns request to Cafe 1
        requestService.assignToCafe(Role.ADMIN, adminAuth.user().getId(), adminAuth.profileId(), "admin@cyberseva.local",
                requestId, cafe1Id, "Process within 48 hours", "127.0.0.1", "JUnit");

        // IDOR: Cafe 2 (unassigned) CANNOT access request or document
        assertThrows(UnauthorizedException.class, () ->
                requestService.getAuthorizedRequest(requestId, Role.CAFE_OWNER, null, cafe2Id));
        assertThrows(UnauthorizedException.class, () ->
                documentService.authorizeAndLocate(docId, Role.CAFE_OWNER, cafe2Auth.user().getId(), "cafe2@example.com", null, cafe2Id, "127.0.0.1", "JUnit"));

        // Cafe 1 CAN access document and transition ASSIGNED -> IN_PROGRESS
        DocumentService.DownloadBundle bundle = documentService.authorizeAndLocate(
                docId, Role.CAFE_OWNER, cafe1Auth.user().getId(), "cafe1@example.com", null, cafe1Id, "127.0.0.1", "JUnit");
        assertTrue(Files.exists(bundle.safeFilePath()));

        requestService.updateCafeStatus(Role.CAFE_OWNER, cafe1Auth.user().getId(), cafe1Id, "cafe1@example.com",
                requestId, RequestStatus.IN_PROGRESS, "Reviewing documents", "127.0.0.1", "JUnit");

        // 10. Cafe 1 uploads acknowledgement -> atomically marks COMPLETED and notifies Customer 1
        long ackId = ackService.uploadAcknowledgement(
                Role.CAFE_OWNER, cafe1Auth.user().getId(), cafe1Id, "cafe1@example.com",
                requestId, "ACK-MH-2026-0099", "Submitted successfully",
                "ack.pdf", "application/pdf", new ByteArrayInputStream(VALID_PDF), "127.0.0.1", "JUnit");

        assertEquals(RequestStatus.COMPLETED,
                requestService.getAuthorizedRequest(requestId, Role.CUSTOMER, cust1Id, null).getStatus());
        assertTrue(notificationService.countUnread(cust1Auth.user().getId()) >= 2);

        // Customer 2 CANNOT download Customer 1's acknowledgement (IDOR)
        assertThrows(UnauthorizedException.class, () ->
                ackService.authorizeAndLocate(ackId, Role.CUSTOMER, cust2Auth.user().getId(), "priya@example.com", cust2Id, null, "127.0.0.1", "JUnit"));

        // Customer 1 CAN download acknowledgement
        AcknowledgementService.AckDownloadBundle ackBundle = ackService.authorizeAndLocate(
                ackId, Role.CUSTOMER, cust1Auth.user().getId(), "aarav@example.com", cust1Id, null, "127.0.0.1", "JUnit");
        assertTrue(Files.exists(ackBundle.safeFilePath()));

        // 11. Simulate retention expiry and verify physical deletion + metadata preservation
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE uploaded_documents SET access_expires_at = ?")) {
            ps.setTimestamp(1, java.sql.Timestamp.valueOf(LocalDateTime.now().minusDays(1)));
            ps.executeUpdate();
        }
        int purged = retentionService.purgeExpiredDocuments(adminAuth.user().getId(), "admin@cyberseva.local", "127.0.0.1", "JUnit");
        assertEquals(2, purged);
        assertFalse(Files.exists(bundle.safeFilePath()));
        assertThrows(ResourceNotFoundException.class, () ->
                documentService.authorizeAndLocate(docId, Role.CUSTOMER, cust1Auth.user().getId(), "aarav@example.com", cust1Id, null, "127.0.0.1", "JUnit"));
    }

    @Test
    void accountLockoutAfterRepeatedWrongPasswords() {
        for (int i = 0; i < 5; i++) {
            assertThrows(CyberSevaException.class, () ->
                    authService.authenticate("admin@cyberseva.local", "WrongPass!1", Role.ADMIN, "127.0.0.1", "JUnit"));
        }
        // Even with correct password, account is now locked (HTTP 429)
        CyberSevaException locked = assertThrows(CyberSevaException.class, () ->
                authService.authenticate("admin@cyberseva.local", "Admin@12345", Role.ADMIN, "127.0.0.1", "JUnit"));
        assertEquals(429, locked.getHttpStatus());
    }

    private void createSchemaAndSeedAdmin() throws Exception {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement()) {
            st.execute("""
                CREATE TABLE users (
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
                CREATE TABLE customers (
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
                CREATE TABLE admins (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    user_id BIGINT NOT NULL UNIQUE,
                    employee_code VARCHAR(30) NOT NULL UNIQUE,
                    department VARCHAR(80) NOT NULL,
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES users(id)
                )""");
            st.execute("""
                CREATE TABLE cyber_cafes (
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
                CREATE TABLE services (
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
                    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE (service_id, document_code),
                    FOREIGN KEY (service_id) REFERENCES services(id)
                )""");
            st.execute("""
                CREATE TABLE service_requests (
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
                CREATE TABLE uploaded_documents (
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
                CREATE TABLE acknowledgements (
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
                CREATE TABLE notifications (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    user_id BIGINT NOT NULL,
                    request_id BIGINT NULL,
                    title VARCHAR(150) NOT NULL,
                    message VARCHAR(600) NOT NULL,
                    is_read BOOLEAN NOT NULL DEFAULT FALSE,
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                )""");
            st.execute("""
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
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                )""");

            String adminHash = PasswordUtil.hashPassword("Admin@12345");
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO users (email, password_hash, full_name, mobile, role, status) VALUES (?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, "admin@cyberseva.local");
                ps.setString(2, adminHash);
                ps.setString(3, "System Administrator");
                ps.setString(4, "9000000001");
                ps.setString(5, "ADMIN");
                ps.setString(6, "ACTIVE");
                ps.executeUpdate();
            }
            st.execute("INSERT INTO admins (user_id, employee_code, department) VALUES (1, 'EMP-ADMIN-001', 'Security & Ops')");
        }
    }
}
