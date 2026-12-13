# Application architecture

```mermaid
flowchart TB
  Browser[Semantic HTML and ES modules] -->|Fetch JSON and cookies| Filter[Spring Security and Gate]
  Filter --> MVC[Spring MVC and validation]
  MVC --> Services[Identity / Catalog / Basket / Orders]
  MVC --> Queries[Administrative SQL projections]
  Services --> Accounts[Spring Data JPA and Hibernate]
  Services --> SQL[JdbcTemplate and Store]
  Queries --> SQL
  Accounts --> Pool[HikariCP]
  SQL --> Pool
  Pool --> MySQL[(MySQL 8)]
  Flyway[Flyway migrations] --> MySQL
  MVC --> ImageIO[Decode and re-encode images]
  ImageIO --> Storage[Local uploads or private S3]
  MVC --> Assistant[Catalogue retrieval / optional language model]
  Assistant --> SQL
```

## Boundaries

Spring Boot packages the frontend and API together. The browser uses hash routes, native dialogs, event delegation and a shared Fetch client. The customer and administration interfaces share the same origin. Authorization is enforced by URL rules and owner-scoped database operations. The administrator page is a client route and its data comes only from protected APIs.

JPA persists account entities. JDBC handles multi-table reads, inventory and order writes. Both use one datasource and Spring transactions. Controllers accept request records and return named scalar projections, page records or quote records. The API never serializes a password-bearing Account. The schema and seed SQL are the only sources for Flyway V1 and V2. Maven copies them to the corresponding classpath locations.

## Authentication

```mermaid
sequenceDiagram
  participant Browser
  participant Gate
  participant Identity
  participant DB
  Browser->>Gate: POST login with X-Shop
  Gate->>Identity: Request within IP limit
  Identity->>DB: Find active account and verify BCrypt
  Identity->>DB: Store refresh digest and expiry
  Identity-->>Browser: HttpOnly JWT and refresh cookies
  Browser->>Gate: Protected request
  Gate->>DB: Check signed session ID, active account and roles
  alt session valid
    Gate-->>Browser: Authorized result
  else access expired
    Gate-->>Browser: 401
    Browser->>Identity: POST refresh
    Identity->>DB: Lock and rotate refresh record
    Identity-->>Browser: New cookies or 401
  end
```

Session revocation costs a database lookup. This makes logout and account deactivation effective before a JWT expires. The browser stores a non-secret sign-in hint, guest selections and a coupon. A reset link is valid for 20 minutes. A password change invalidates all sessions. Use SMTP for delivery and never log reset URLs.

## Checkout

```mermaid
sequenceDiagram
  participant C as Customer
  participant A as Orders service
  participant DB as MySQL
  C->>A: Address ID, shipping, coupon, payment simulation
  A->>DB: Begin READ COMMITTED and lock owned cart
  A->>DB: Fetch owned address and server cart
  A->>DB: Lock products in ID order, check stock and coupon
  A->>A: Reprice and calculate tax in BigDecimal
  alt decline or validation failure
    A->>DB: Roll back
    A-->>C: Safe error, cart intact
  else accepted
    A->>DB: Insert order and price snapshots
    A->>DB: Conditional stock updates and ledger rows
    A->>DB: Record payment, redemption and notification
    A->>DB: Clear cart and commit
    A-->>C: Order number and tracking
  end
```

Checkout serializes edits for the same customer. Stock is shared across variants. A conditional quantity update protects the nonnegative invariant. Coupon usage is counted after locking the coupon. A cancellation locks the order, verifies its state, restores quantities, voids payment and releases the redemption. Demo historical sales precede the opening stock ledger.

See the [relational diagram](../database/ER-diagram.md) and [AWS design](../aws/architecture.md).
