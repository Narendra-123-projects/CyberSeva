# CyberSeva – Architecture, Database ER & Workflow Diagrams

## 1. High-Level Layered MVC Architecture

```mermaid
flowchart TD
    Browser["Web Browser (HTML5 / CSS3 / Bootstrap 5 / CSP-Safe JS)"]
    subgraph Tomcat["Apache Tomcat 10.1 (Jakarta Servlet 6.0 / JSP 3.1)"]
        F1["CharacterEncodingFilter (UTF-8)"]
        F2["SecurityHeadersFilter (CSP, HSTS, X-Frame-Options, nosniff)"]
        F3["AuthenticationFilter (Session Check)"]
        F4["AuthorizationFilter (Server-Side RBAC)"]
        F5["CsrfFilter (Synchronizer Token)"]
        C["Controllers (Servlets)\nAuth, Register, Customer, Admin, Cafe,\nService, Request, DocUpload, DocDownload, Ack"]
        S["Service Layer (Transactions, RBAC, IDOR,\nState Machine, Retention Policy)"]
        D["DAO Layer (100% PreparedStatement JDBC)"]
        JSP["JSP + JSTL Views (<c:out> output encoding)"]
        SEC["Security Utilities\nPasswordUtil (BCrypt), CsrfTokenUtil,\nLoginAttemptService, InputValidator,\nOutputEncoder, FileUploadUtil"]
    end
    DB[("MySQL 8 Database\n(cyberseva)")]
    FS[("Isolated File Storage\n(OUTSIDE web root)\nUUID filenames")]

    Browser -->|"HTTP / HTTPS"| F1 --> F2 --> F3 --> F4 --> F5 --> C
    C --> S
    C --> JSP --> Browser
    S --> D
    S --> SEC
    D -->|"HikariCP Pool + PreparedStatement"| DB
    S -->|"Normalized + RealPath Checked I/O"| FS
```

## 2. Database Entity-Relationship (ER) Diagram

```mermaid
erDiagram
    users ||--o| customers : "has profile"
    users ||--o| admins : "has profile"
    users ||--o| cyber_cafes : "owns"
    admins ||--o{ cyber_cafes : "approves/rejects"
    admins ||--o{ services : "creates"
    services ||--o{ service_required_documents : "configures checklist"
    customers ||--o{ service_requests : "submits"
    services ||--o{ service_requests : "requested for"
    cyber_cafes ||--o{ service_requests : "assigned to"
    admins ||--o{ service_requests : "assigns"
    service_requests ||--o{ uploaded_documents : "contains"
    service_required_documents ||--o{ uploaded_documents : "satisfies"
    users ||--o{ uploaded_documents : "uploads"
    service_requests ||--o| acknowledgements : "completes with"
    cyber_cafes ||--o{ acknowledgements : "issues"
    users ||--o{ notifications : "receives"
    service_requests ||--o{ notifications : "triggers"
    users ||--o{ activity_logs : "generates"
```

## 3. End-to-End Service Request & Document Security Workflow

```mermaid
sequenceDiagram
    actor C as Customer
    actor A as Admin
    actor O as Cyber Café Owner
    participant App as CyberSeva Backend
    participant DB as MySQL 8
    participant FS as External Storage

    C->>App: GET /customer/requests/new
    App->>DB: Load services + dynamic service_required_documents
    C->>App: POST /customer/requests/new (multipart + CSRF)
    App->>App: Validate CSRF, mandatory docs, extension + magic bytes
    App->>FS: Save with random UUID filename outside web root
    App->>DB: Atomic transaction: INSERT service_requests + uploaded_documents + notifications
    A->>App: GET /admin/requests & /requests/view?id=X
    A->>App: POST /admin/requests/assign (approved café only)
    App->>DB: Verify café APPROVED, UPDATE assigned_cafe_id, status=ASSIGNED, notify both
    O->>App: GET /documents/download?id=Y
    App->>DB: Verify assigned_cafe_id == loggedInCafeId & not expired/deleted
    App->>FS: Resolve canonical path (no traversal/symlink)
    App-->>O: Stream bytes (attachment + nosniff)
    O->>App: POST /cafe/requests (ASSIGNED -> IN_PROGRESS)
    O->>App: POST /acknowledgements/upload (multipart + CSRF)
    App->>FS: Store validated acknowledgement outside web root
    App->>DB: Atomic tx: INSERT acknowledgements, status=COMPLETED, shorten doc retention, notify C
    C->>App: GET /acknowledgements/download?id=Z
    App->>DB: Verify customerId == req.customerId (blocks IDOR)
    App-->>C: Download acknowledgement
```

## 4. Request Status State Machine

```mermaid
stateDiagram-v2
    [*] --> PENDING : Customer submits request
    PENDING --> UNDER_REVIEW : Admin
    PENDING --> APPROVED : Admin
    PENDING --> ASSIGNED : Admin (approved café)
    PENDING --> REJECTED : Admin
    UNDER_REVIEW --> APPROVED : Admin
    UNDER_REVIEW --> ASSIGNED : Admin (approved café)
    UNDER_REVIEW --> REJECTED : Admin
    APPROVED --> ASSIGNED : Admin (approved café)
    APPROVED --> REJECTED : Admin
    ASSIGNED --> IN_PROGRESS : Assigned Café Owner
    ASSIGNED --> REJECTED : Admin
    IN_PROGRESS --> COMPLETED : Assigned Café Owner (or Ack Upload)
    IN_PROGRESS --> REJECTED : Assigned Café Owner / Admin
    COMPLETED --> [*]
    REJECTED --> [*]
```
