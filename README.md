# CyberSeva – Secure Online Cyber Café Service Platform

**CyberSeva** is a complete, runnable **Java 17 + Jakarta Servlets + JSP + JSTL + JDBC + MySQL 8** web application deployed on **Apache Tomcat 10.1**, designed to demonstrate clean MVC architecture and practical **OWASP Application Security** controls for backend and AppSec interviews (e.g., Checkmarx AppSec Intern).

> **Important Disclaimer:** CyberSeva manages assisted service requests through registered cyber cafés. It does **not** directly submit applications to government portals.

---

## Key Features

- **Three Role-Based Portals:** `CUSTOMER`, `ADMIN`, and `CAFE_OWNER` with strict server-side RBAC.
- **Cyber Café Onboarding & Approval:** Café owners register with business verification details → status starts as `PENDING` → Admin approves/rejects → Only `APPROVED` cafés can log in or receive requests.
- **Dynamic Service & Document Checklist (DB-Driven):** Admins create/edit/deactivate services and configure mandatory or optional documents (`service_required_documents`). Customers see the live checklist via HTML + JSON endpoint (`/services?format=json&id=<id>`). Nothing is hardcoded in Servlets.
- **End-to-End Request Workflow:** `PENDING` → `UNDER_REVIEW` → `APPROVED` → `ASSIGNED` → `IN_PROGRESS` → `COMPLETED` / `REJECTED` (enforced by server-side state machine).
- **Secure Document Management:** PDF/JPG/PNG allowlist, magic-byte signature inspection, double-extension block, random UUID names stored outside web root, SHA-256 checksums, path-traversal & symlink checks, authenticated IDOR-protected download Servlet, access expiration, and retention purge.
- **OWASP Security Controls:** BCrypt (cost 12), PreparedStatements everywhere, `<c:out>` XSS encoding, strict CSP (no `'unsafe-inline'`), CSRF synchronizer tokens (including multipart forms), session regeneration on login, account lockout + IP rate limiting, HttpOnly + SameSite=Lax cookies, custom error pages (no stack traces), audit logging.

---

## Project Structure

```
cyberseva/
├── pom.xml
├── database/
│   ├── database.sql          # Full MySQL 8 schema (11 tables, FKs, indexes)
│   └── sample_data.sql       # Demo users, cafes, services & dynamic doc checklists
├── docs/
│   ├── ARCHITECTURE_AND_DIAGRAMS.md
│   └── INTERVIEW_AND_CHECKMARX_PREP.md
└── src/
    ├── main/
    │   ├── java/com/cyberseva/
    │   │   ├── controller/   # 16 Servlets (Auth, Customer, Admin, Cafe, Docs, Ack)
    │   │   ├── dao/          # 11 JDBC PreparedStatement DAOs
    │   │   ├── exception/    # Safe domain exceptions
    │   │   ├── filter/       # Encoding, SecurityHeaders, Auth, Authz, CSRF
    │   │   ├── model/        # Domain models & enums
    │   │   ├── security/     # BCrypt, CSRF, RateLimiter, Validator, Encoder, Session
    │   │   ├── service/      # Business logic, transactions, IDOR, retention
    │   │   └── util/         # AppConfig, HikariCP DB, FileUploadUtil, Lifecycle
    │   ├── resources/
    │   │   ├── config.properties.example
    │   │   └── logback.xml
    │   └── webapp/
    │       ├── META-INF/context.xml   # SameSite=Lax cookie config
    │       ├── WEB-INF/web.xml        # Filter chain, session timeout, error pages
    │       ├── WEB-INF/views/         # JSP views (public, auth, customer, cafe, admin, error)
    │       └── assets/                # CSP-safe CSS & JS
    └── test/java/com/cyberseva/
        ├── SecurityControlsTest.java
        └── CyberSevaWorkflowIntegrationTest.java
```

---

## Prerequisites

- **JDK 17**
- **Apache Maven 3.8+**
- **MySQL 8.0**
- **Apache Tomcat 10.1.x** (Jakarta EE 10 / Servlet 6.0)

---

## 1. Configure MySQL 8 Database

Open a terminal (PowerShell / Command Prompt):

```powershell
# 1. Create database & tables
mysql -u root -p < database\database.sql

# 2. Load sample services, dynamic checklists & local demo accounts
mysql -u root -p cyberseva < database\sample_data.sql
```

### Recommended Least-Privilege MySQL User (Optional but Best Practice)

```sql
CREATE USER IF NOT EXISTS 'cyberseva_app'@'localhost' IDENTIFIED BY 'StrongLocalPass@2026';
GRANT SELECT, INSERT, UPDATE, DELETE ON cyberseva.* TO 'cyberseva_app'@'localhost';
FLUSH PRIVILEGES;
```

---

## 2. Configure Runtime Environment Variables

Set these before starting Tomcat (avoids hardcoding secrets in source code):

```powershell
$env:CYBERSEVA_DB_URL = "jdbc:mysql://localhost:3306/cyberseva?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata"
$env:CYBERSEVA_DB_USER = "cyberseva_app"
$env:CYBERSEVA_DB_PASSWORD = "StrongLocalPass@2026"
$env:CYBERSEVA_UPLOAD_DIR = "C:\cyberseva-storage"
$env:CYBERSEVA_RETENTION_DAYS = "30"
$env:CYBERSEVA_COOKIE_SECURE = "false"   # Set "true" behind HTTPS in production!
```

*(Alternatively, copy `src/main/resources/config.properties.example` to `src/main/resources/config.properties` or pass `-Dcyberseva.config=C:\path\to\config.properties` in Tomcat's `CATALINA_OPTS`.)*

---

## 3. Build, Test & Package the WAR with Maven

```powershell
cd C:\Users\naren_94cn31d\Desktop\cyberseva
mvn clean test package
```

Output WAR file: `target\cyberseva.war`

---

## 4. Deploy to Apache Tomcat 10.1 & Run

```powershell
# Copy WAR to Tomcat webapps
Copy-Item target\cyberseva.war C:\Users\naren_94cn31d\Desktop\apache-tomcat-10.1.61\webapps\

# Start Tomcat (with env vars set in the same PowerShell window)
C:\Users\naren_94cn31d\Desktop\apache-tomcat-10.1.61\bin\catalina.bat run
```

Open in browser: **http://localhost:8080/cyberseva/**

---

## 5. Local Development Demo Accounts (`sample_data.sql` ONLY)

> Never use these credentials in production.

| Role | Portal URL | Email | Password |
|------|-----------|-------|----------|
| **Admin** | `/login?portal=admin` | `admin@cyberseva.local` | `Admin@12345` |
| **Customer** | `/login?portal=customer` | `aarav@cyberseva.local` | `Customer@123` |
| **Cyber Café Owner (APPROVED)** | `/login?portal=cafe` | `cafe@cyberseva.local` | `CafeOwner@123` |

---

## 6. Security Testing Checklist

- [x] SQL injection login payload (`' OR '1'='1' --`) rejected cleanly
- [x] BCrypt password hashing & password never exposed in `toString()` / logs
- [x] Account lockout after 5 failed attempts (HTTP 429) + IP rate limiting
- [x] Session ID regenerated on login & invalidated on POST-only logout
- [x] CSRF token validated on all POSTs (including multipart uploads)
- [x] Cross-role RBAC enforced (`/customer/*`, `/admin/*`, `/cafe/*`)
- [x] IDOR blocked across customers and unassigned cyber cafés
- [x] Magic-byte content inspection rejects spoofed PDF/PNG/JPG & double extensions
- [x] Path traversal (`../`, `\`, null bytes) & symlinks blocked in `FileUploadUtil`
- [x] Uploaded files stored outside web root with UUID names & SHA-256 checksums
- [x] Expired documents purged physically while preserving audit metadata
- [x] Context-aware XSS encoding (`<c:out>`, `textContent`) + strict CSP header
- [x] Custom 403/404/500 pages hide stack traces

---

## 7. Further Reading

- [Architecture, ER & Workflow Diagrams](docs/ARCHITECTURE_AND_DIAGRAMS.md)
- [Code Explanation & Checkmarx Interview Prep](docs/INTERVIEW_AND_CHECKMARX_PREP.md)
