# CyberSeva – Learning Guide, Code Explanation & Checkmarx AppSec Interview Prep

## 1. How a Request Flows End-to-End

1. **Browser → Filter Chain**:
   - `CharacterEncodingFilter`: forces UTF-8 so input validation and output encoding stay consistent.
   - `SecurityHeadersFilter`: attaches `Content-Security-Policy` (no `'unsafe-inline'`), `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy`, `Permissions-Policy`, optional HSTS, and `Cache-Control: no-store`.
   - `AuthenticationFilter`: checks `HttpSession` for `authUserId` & `authUserRole` on protected URLs (`/customer/*`, `/admin/*`, `/cafe/*`, `/documents/*`, `/acknowledgements/*`, `/notifications`, `/profile`).
   - `AuthorizationFilter`: enforces role-to-URL-prefix RBAC (`/customer/*` → `CUSTOMER`, `/admin/*` → `ADMIN`, `/cafe/*` → `CAFE_OWNER`).
   - `CsrfFilter`: creates/attaches a 256-bit `SecureRandom` CSRF token per session and validates it on `POST/PUT/DELETE/PATCH` with `MessageDigest.isEqual`. For `multipart/form-data` forms without `X-CSRF-Token` header, it marks `cs.csrf.deferToServlet=true` and the `@MultipartConfig` servlet calls `CsrfTokenUtil.requireValidToken(req)` right after the container parses multipart parts.
2. **Filter → Servlet (Controller)**: extracts parameters, delegates business logic to Service classes, catches domain exceptions safely (no stack traces), sets flash messages or forwards to JSPs.
3. **Servlet → Service Layer**: enforces authorization, IDOR ownership checks, business rules, dynamic checklist validation, file magic-byte validation, state-machine transitions, and JDBC transactions (`setAutoCommit(false)` / `commit()` / `rollback()`).
4. **Service → DAO Layer**: executes 100% parameterized JDBC `PreparedStatement` queries through HikariCP (`DatabaseConnection.getConnection()`) against MySQL 8.
5. **DAO → JSP View**: controllers pass model objects as request attributes; JSPs render all untrusted values using `<c:out value="${...}"/>`.

## 2. Key Classes & Methods Reference

| Package | Class | Responsibility |
|---------|-------|----------------|
| `util` | `AppConfig` | Loads DB credentials, upload dir, retention days, cookie security, BCrypt cost from env vars / JVM props / external file (no hardcoded passwords). |
| `util` | `DatabaseConnection` | Manages HikariCP connection pool (`getConnection()`, `initialize(DataSource)` for H2 tests, `shutdown()`). |
| `util` | `FileUploadUtil` | Secure file storage: extension allowlist, double-extension check, **magic-byte signature inspection**, UUID filenames, SHA-256 hash, path normalization + symlink check (`resolveSafePath`). |
| `util` | `RequestStatusTransition` | Server-side state machine enforcing allowed `RequestStatus` transitions per `Role`. |
| `security` | `PasswordUtil` | BCrypt hashing (cost 12 default), verification, password complexity checks. |
| `security` | `CsrfTokenUtil` | 256-bit SecureRandom token generation, rotation, constant-time validation (`MessageDigest.isEqual`). |
| `security` | `LoginAttemptService` | Sliding-window in-memory IP brute-force limiter complementing DB account lockout. |
| `security` | `InputValidator` | Allowlist regex validation for emails, Indian mobile numbers, PIN codes, service/doc codes, IDs, amounts, allowed file types, and CRLF log sanitization. |
| `security` | `OutputEncoder` | HTML entity encoding and Content-Disposition filename sanitization. |
| `security` | `SessionUtil` | Session fixation defense (`invalidate()` old session + create fresh session + rotate CSRF token). |
| `service` | `AuthService` | Login with timing-safe dummy check, generic error messages, account lockout (5 fails / 15 min), transactional Customer & Café Owner registration (hardcoded role/status server-side). |
| `service` | `CafeService` | Admin-only approval/rejection of cafés; owners can never modify `approval_status`. |
| `service` | `ServiceCatalogService` | Dynamic DB-backed service catalog and `service_required_documents` CRUD. |
| `service` | `ServiceRequestService` | Mandatory document check from MySQL, atomic request + document insert, file rollback cleanup on DB failure, strict `assertRequestAccess` (IDOR guard), approved-café-only assignment, retention window enforcement. |
| `service` | `DocumentService` | Authorized supplemental uploads and downloads with ownership, retention-expiry, deletion, and canonical path checks + audit logging. |
| `service` | `AcknowledgementService` | Atomic acknowledgement upload + `COMPLETED` status transition + customer notification + document expiry tightening. |
| `service` | `RetentionCleanupService` | Physically removes expired files from disk while keeping audit metadata (`is_deleted=TRUE`). |

## 3. OWASP Top 10 Mapping & Mitigations

| Vulnerability | Affected Modules | How CyberSeva Prevents It |
|---------------|------------------|---------------------------|
| **A01: Broken Access Control & IDOR** | All protected routes, `/requests/view`, `/documents/download`, `/acknowledgements/download`, `/admin/cafes` | `AuthorizationFilter` enforces URL-prefix RBAC. `ServiceRequestService.assertRequestAccess()` re-verifies ownership (`customerId`) or assignment (`assignedCafeId`) on every record & file access. Role and `approval_status` are excluded from registration & profile `UPDATE` SQL. |
| **A02: Cryptographic Failures** | Auth, Password Storage, Session, Document Integrity | BCrypt salted hashing (`cost=12`), `User.toString()` omits `passwordHash`, SHA-256 checksums for stored documents, `HttpOnly` + `SameSite=Lax` + configurable `Secure` cookies, HSTS on HTTPS. |
| **A03: Injection (SQLi, XSS, Log Injection)** | DAOs, JSPs, JS, Activity Logs | 100% JDBC `PreparedStatement` with positional `?`. All JSPs use `<c:out>`. `app.js` uses `textContent` (no `innerHTML`). Strict CSP without `'unsafe-inline'`. `InputValidator.sanitizeForLog()` strips `\r\n` to prevent CRLF log forging. |
| **A04: Insecure Design** | Workflow transitions, File upload, Retention | `RequestStatusTransition` enforces legal state transitions server-side. Only `APPROVED` cafés can be assigned requests. Mandatory documents are validated from DB (never trusted from client). Expired documents are purged physically. |
| **A05: Security Misconfiguration** | `web.xml`, `AppConfig`, Error Pages, MySQL | No stack traces exposed (`403/404/500.jsp`). Least-privilege MySQL user SQL included. Config externalized to env vars/JVM props. Upload directory placed outside `webapp`. |
| **A07: Identification & Authentication Failures** | `AuthenticationServlet`, `AuthService`, `SessionUtil` | Session ID regenerated on login (prevents fixation). 20-min idle timeout. POST-only CSRF-protected logout invalidates session. Account lockout (5 fails / 15 min) + IP rate limit + generic `"Invalid email or password."` + dummy BCrypt check. |
| **A08/A09: Integrity & Logging** | `ActivityLogService`, `FileUploadUtil` | Security events (`LOGIN_FAILED`, `LOGIN_LOCKED`, `CSRF_BLOCKED`, `ACCESS_DENIED`, `DOCUMENT_ACCESS_DENIED`, `RETENTION_PURGE`) logged with user, IP, timestamp, and sanitized details — never passwords. |
| **CSRF** | All state-changing forms | `CsrfFilter` + `CsrfTokenUtil` using 256-bit `SecureRandom` token, constant-time `MessageDigest.isEqual`, and `SameSite=Lax` cookies. |
| **Path Traversal & Malicious Upload** | `DocumentUploadServlet`, `DocumentDownloadServlet`, `AcknowledgementServlet` | Strict extension allowlist, intermediate dangerous double-extension block (`shell.jsp.pdf`), magic-byte content check (`%PDF-`, `FF D8 FF`, `89 50 4E 47`), random UUID filenames, `normalize()` + `toRealPath(LinkOption.NOFOLLOW_LINKS)` containment check, `Content-Disposition: attachment`, `X-Content-Type-Options: nosniff`. |

## 4. Checkmarx-Style Secure Code Review Questions & Answers

1. **Q: Why does `CsrfFilter` defer validation for multipart requests without an `X-CSRF-Token` header?**
   *A:* In Jakarta Servlet 6, calling `request.getParameter("_csrf")` inside a Filter before a `@MultipartConfig` Servlet processes the multipart body returns `null` (or consumes the input stream). Deferring to `CsrfTokenUtil.requireValidToken(req)` as the first line inside `doPost` ensures the hidden `_csrf` part is parsed by the container and strictly validated before any business logic or file I/O executes.
2. **Q: In `UserDao.updateProfile()`, why isn't `role` or `status` updated even if passed in the form?**
   *A:* To prevent **mass assignment / vertical privilege escalation**. The SQL query hardcodes only `SET full_name = ?, mobile = ? WHERE id = ?`. Similarly, `CyberCafeDao.insert()` hardcodes `'PENDING'` and `updateProfile()` never touches `approval_status`.
3. **Q: Why check magic bytes when you already validate file extension and `Content-Type` header?**
   *A:* Both filename extension and the HTTP `Content-Type` header are fully attacker-controlled. An attacker can rename `webshell.jsp` to `resume.pdf` and send `Content-Type: application/pdf`. Inspecting the actual file signature (`%PDF-`, `FF D8 FF`, `89 50 4E 47 0D 0A 1A 0A`) guarantees the payload really is the declared format — and rejecting mismatches catches polyglot/spoofed uploads.
4. **Q: How does `DocumentDownloadServlet` prevent Path Traversal and Stored XSS via uploaded files?**
   *A:* It never accepts a filename or path from the user — only an integer database `id`. It checks ownership via `assertRequestAccess()`, resolves the UUID-based `storage_relative_path` through `FileUploadUtil.resolveSafePath()` (checking `..`, null bytes, normalization, and symlink escapes via `NOFOLLOW_LINKS`), and returns `Content-Disposition: attachment` plus `X-Content-Type-Options: nosniff` so browsers never execute the downloaded file inline.
5. **Q: How would Checkmarx SAST classify `PreparedStatement` with positional `?` vs string concatenation?**
   *A:* Concatenating `request.getParameter("email")` into `"SELECT * FROM users WHERE email='" + email + "'"` creates a **high-severity SQL Injection** sink dataflow finding. Parameterized `PreparedStatement` separates SQL syntax from user data so Checkmarx recognizes the query as properly sanitized.
6. **Q: What is a subtle weakness of `LoginAttemptService` storing IP counts in a `ConcurrentHashMap`?**
   *A:* It's per-JVM (does not share state across multiple Tomcat instances behind a load balancer) and trusts `request.getRemoteAddr()`. In production behind a reverse proxy, you would move IP counters to Redis and configure Tomcat's `RemoteIpValve` with a strict allowlist of trusted proxy IPs.
7. **Q: Why does `AuthService.authenticate()` perform a dummy `PasswordUtil.verifyPassword()` when an email does not exist?**
   *A:* BCrypt intentionally takes ~100–300 ms. Returning immediately on unknown email creates a timing side-channel allowing attackers to enumerate registered emails. Running a dummy BCrypt check equalizes response latency.
8. **Q: Why does `app.js` use `document.createElement` + `textContent` instead of `innerHTML` for the dynamic document checklist?**
   *A:* If an admin (or compromised DB entry) placed `<img src=x onerror=alert(1)>` in a document name or instruction, `innerHTML` would cause **DOM-based XSS**. `textContent` treats the value strictly as plain text.
