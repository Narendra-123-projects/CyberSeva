package com.cyberseva;

import com.cyberseva.exception.SecurityViolationException;
import com.cyberseva.exception.ValidationException;
import com.cyberseva.model.RequestStatus;
import com.cyberseva.model.Role;
import com.cyberseva.model.User;
import com.cyberseva.security.CsrfTokenUtil;
import com.cyberseva.security.InputValidator;
import com.cyberseva.security.LoginAttemptService;
import com.cyberseva.security.OutputEncoder;
import com.cyberseva.security.PasswordUtil;
import com.cyberseva.util.FileUploadUtil;
import com.cyberseva.util.RequestStatusTransition;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SecurityControlsTest {

    private static final byte[] VALID_PDF = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] VALID_PNG = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00};
    private static final byte[] VALID_JPG = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};

    @BeforeEach
    void setup() {
        System.setProperty("security.bcrypt.cost", "4"); // Fast cost for unit tests only
        LoginAttemptService.resetAll();
    }

    @Test
    void passwordHashingAndVerification() {
        String hash = PasswordUtil.hashPassword("Secure@2026");
        assertNotEquals("Secure@2026", hash);
        assertTrue(hash.startsWith("$2a$"));
        assertTrue(PasswordUtil.verifyPassword("Secure@2026", hash));
        assertFalse(PasswordUtil.verifyPassword("Wrong@2026", hash));
        assertFalse(PasswordUtil.verifyPassword("", hash));
        assertTrue(PasswordUtil.isStrongPassword("CyberSeva@123"));
        assertFalse(PasswordUtil.isStrongPassword("weakpass"));
        assertFalse(PasswordUtil.isStrongPassword("NoSpecial123"));

        User u = new User();
        u.setEmail("a@b.com");
        u.setPasswordHash(hash);
        assertFalse(u.toString().contains(hash));
    }

    @Test
    void csrfValidationEnforcesToken() {
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpSession session = mock(HttpSession.class);
        String token = CsrfTokenUtil.generateToken();

        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute(CsrfTokenUtil.SESSION_ATTR)).thenReturn(token);
        when(req.getParameter(CsrfTokenUtil.PARAM_NAME)).thenReturn(token);
        assertTrue(CsrfTokenUtil.isValid(req));

        when(req.getParameter(CsrfTokenUtil.PARAM_NAME)).thenReturn("tampered-token");
        assertFalse(CsrfTokenUtil.isValid(req));
        assertThrows(SecurityViolationException.class, () -> CsrfTokenUtil.requireValidToken(req));
    }

    @Test
    void fileUploadRejectsSpoofedMagicBytesAndDoubleExtensions(@TempDir Path tempDir) {
        byte[] fakePdf = "<?php echo 'hacked'; ?>".getBytes(StandardCharsets.UTF_8);
        assertThrows(SecurityViolationException.class, () ->
                FileUploadUtil.storeSecurely(tempDir, "aadhaar.pdf", "application/pdf",
                        new ByteArrayInputStream(fakePdf), 1024 * 1024, Set.of("PDF")));

        assertThrows(SecurityViolationException.class, () ->
                FileUploadUtil.storeSecurely(tempDir, "shell.jsp.pdf", "application/pdf",
                        new ByteArrayInputStream(VALID_PDF), 1024 * 1024, Set.of("PDF")));

        assertThrows(ValidationException.class, () ->
                FileUploadUtil.storeSecurely(tempDir, "script.svg", "image/svg+xml",
                        new ByteArrayInputStream("<svg/>".getBytes(StandardCharsets.UTF_8)), 1024 * 1024, Set.of("PDF", "PNG")));

        // Mismatched valid magic bytes (PNG bytes uploaded as .pdf)
        assertThrows(SecurityViolationException.class, () ->
                FileUploadUtil.storeSecurely(tempDir, "fake.pdf", "application/pdf",
                        new ByteArrayInputStream(VALID_PNG), 1024 * 1024, Set.of("PDF")));
    }

    @Test
    void fileUploadStoresValidFilesWithUuidOutsideWebroot(@TempDir Path tempDir) throws Exception {
        FileUploadUtil.StoredFile pdf = FileUploadUtil.storeSecurely(
                tempDir, "../../my aadhaar card.pdf", "application/pdf",
                new ByteArrayInputStream(VALID_PDF), 1024 * 1024, Set.of("PDF", "JPG", "PNG"));

        assertNotEquals("my aadhaar card.pdf", pdf.storedFilename());
        assertTrue(pdf.storedFilename().endsWith(".pdf"));
        assertFalse(pdf.relativeStoragePath().contains(".."));
        assertEquals("application/pdf", pdf.contentType());
        assertEquals(64, pdf.sha256Checksum().length());

        Path resolved = FileUploadUtil.resolveSafePath(tempDir, pdf.relativeStoragePath());
        assertTrue(Files.exists(resolved));

        FileUploadUtil.StoredFile jpg = FileUploadUtil.storeSecurely(
                tempDir, "photo.jpg", "image/jpeg",
                new ByteArrayInputStream(VALID_JPG), 1024 * 1024, Set.of("JPG", "PNG"));
        assertEquals("image/jpeg", jpg.contentType());
    }

    @Test
    void pathTraversalIsBlocked(@TempDir Path tempDir) {
        assertThrows(SecurityViolationException.class, () ->
                FileUploadUtil.resolveSafePath(tempDir, "../../Windows/System32/drivers/etc/hosts"));
        assertThrows(SecurityViolationException.class, () ->
                FileUploadUtil.resolveSafePath(tempDir, "/etc/passwd"));
        assertThrows(SecurityViolationException.class, () ->
                FileUploadUtil.resolveSafePath(tempDir, "2026/12/..\\..\\secret.txt"));
        assertThrows(SecurityViolationException.class, () ->
                FileUploadUtil.resolveSafePath(tempDir, "2026/12/file\0.pdf"));
    }

    @Test
    void xssAndLogInjectionSanitization() {
        String payload = "<script>alert('xss')</script>";
        String encoded = OutputEncoder.escapeHtml(payload);
        assertFalse(encoded.contains("<script>"));
        assertTrue(encoded.contains("&lt;script&gt;"));

        String crlf = "user@example.com\r\nADMIN LOGIN_SUCCESS";
        assertFalse(InputValidator.sanitizeForLog(crlf).contains("\n"));
        assertFalse(InputValidator.sanitizeForLog(crlf).contains("\r"));
    }

    @Test
    void statusTransitionStateMachine() {
        assertTrue(RequestStatusTransition.isAllowed(Role.ADMIN, RequestStatus.PENDING, RequestStatus.ASSIGNED));
        assertTrue(RequestStatusTransition.isAllowed(Role.CAFE_OWNER, RequestStatus.ASSIGNED, RequestStatus.IN_PROGRESS));
        assertTrue(RequestStatusTransition.isAllowed(Role.CAFE_OWNER, RequestStatus.IN_PROGRESS, RequestStatus.COMPLETED));
        assertFalse(RequestStatusTransition.isAllowed(Role.CUSTOMER, RequestStatus.PENDING, RequestStatus.COMPLETED));
        assertFalse(RequestStatusTransition.isAllowed(Role.CAFE_OWNER, RequestStatus.COMPLETED, RequestStatus.PENDING));
        assertFalse(RequestStatusTransition.isAllowed(Role.CAFE_OWNER, RequestStatus.PENDING, RequestStatus.ASSIGNED));
    }

    @Test
    void ipRateLimitingBlocksRepeatedFailures() {
        System.setProperty("security.login.ipMaxAttempts", "3");
        String ip = "198.51.100.42";
        assertFalse(LoginAttemptService.isIpBlocked(ip));
        LoginAttemptService.recordIpFailure(ip);
        LoginAttemptService.recordIpFailure(ip);
        assertFalse(LoginAttemptService.isIpBlocked(ip));
        LoginAttemptService.recordIpFailure(ip);
        assertTrue(LoginAttemptService.isIpBlocked(ip));
        LoginAttemptService.clearIp(ip);
        assertFalse(LoginAttemptService.isIpBlocked(ip));
    }
}
