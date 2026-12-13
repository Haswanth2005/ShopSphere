# ShopSphere

An INR storefront and administration portal built with Java 21, Spring Boot, MySQL and vanilla JavaScript. ShopSphere is a portfolio demonstration. All products, accounts, reviews and sales are sample data. Card and UPI checkout are simulations.

![ShopSphere storefront](screenshots/home-1440.png)

## The problem

An attractive catalogue alone cannot tell a buyer whether the final item is still available. A store also needs reliable pricing, inventory, authorization and order history. ShopSphere keeps those decisions in a transactional service and lets shoppers and administrators work from the same records.

## What to try

1. Search for headphones, compare the result cards and save a favourite.
2. Add a product as a guest. Register or sign in to merge the guest cart. Apply `WELCOME10` on an eligible basket.
3. Choose a saved address or enter demonstration details. Try a simulated payment decline, then place an order. No payment credentials are collected.
4. In a separate browser profile, sign in as administrator and open Orders. Confirm the pending order. Refresh the customer tracking page to see the new state.
5. Inspect the inventory ledger and dashboard. Change the reporting period or adjust stock. Cancellation before shipment restores inventory.

Other features include filtered and paginated product views, customer reviews, recently viewed products, coupon management, account suspension, newsletter enrollment, printable order summaries and a [shopping assistant](ai-assistant/README.md) that works without a model key.

## Start with Docker Compose

Run commands from the project root. Install Docker with Compose v2 and start its engine. Use an available local port 8080.

```powershell
. ./scripts/environment.ps1
docker compose up --build -d
docker compose logs -f app
```

The PowerShell helper creates a private `.env` with unique random values when absent. It preserves existing values. On other systems copy [.env.example](.env.example) to `.env` and populate the five required secrets. Use distinct strong passwords with upper and lower case, a digit and a symbol. Use a cryptographically random JWT secret of at least 32 bytes. Avoid shell metacharacters interpreted by Compose.

Open [the store](http://localhost:8080), [admin](http://localhost:8080/#admin), [Swagger](http://localhost:8080/swagger-ui/index.html) or [health](http://localhost:8080/actuator/health). Wait for the service to report UP. Run `docker compose down` to stop while retaining the data and upload volumes. Compose uses a private MySQL service and a separate database from any native installation. Do not run both frontends on the same port.

### Demo sign-in

| Role | Email | Password source |
| --- | --- | --- |
| Customer | customer@shopsphere.test | DEMO_PASSWORD |
| Administrator | admin@shopsphere.test | ADMIN_PASSWORD |

Read those two values in your private `.env`. Accounts are initialized on first startup. Changing environment values later does not overwrite existing hashes. Use account settings to change passwords. No reusable password is distributed with the source.

## Native development

Requires JDK 21, Maven 3.9 and MySQL 8.0.19 or later in the 8.x family. Chrome and Node 22 are needed only for browser tests.

1. Run `. ./scripts/environment.ps1` in PowerShell. For Linux or macOS supply the variables from your secret manager or shell environment. Spring Boot does not automatically read a Compose file.
2. Create two empty schemas using a local MySQL administrator. Substitute the generated DB_PASSWORD in a private database console. Adjust the account host if your MySQL setup requires it.

```sql
CREATE DATABASE shopsphere CHARACTER SET utf8mb4;
CREATE DATABASE shopsphere_test CHARACTER SET utf8mb4;
CREATE USER 'shop'@'localhost' IDENTIFIED BY '<your generated DB_PASSWORD>';
GRANT ALL ON shopsphere.* TO 'shop'@'localhost';
GRANT ALL ON shopsphere_test.* TO 'shop'@'localhost';
```

3. Set DB_HOST, DB_PORT and DB_USER when different from 127.0.0.1, 3306 and shop. Re-load your environment after editing it. The integration suite always targets shopsphere_test. Never point it at an external production host.
4. Build and start. On Windows, `./scripts/start.ps1` is a convenience launcher that skips tests. For a verified build use the following commands.

```sh
mvn -B -f backend/pom.xml clean verify
java -jar backend/target/shopsphere-1.0.0.jar
```

Flyway creates the schema and demo data automatically. Do not manually import SQL before starting Flyway. Maven packages the frontend in the JAR. Repackage after editing static files. Stop the running JAR before rebuilding it on Windows.

## Configuration

| Variable | Purpose |
| --- | --- |
| DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD | Native datasource. HikariCP provides connection pooling. |
| MYSQL_ROOT_PASSWORD | Local Compose database initialization only |
| JWT_SECRET | HS256 signing material |
| ADMIN_EMAIL, ADMIN_PASSWORD, DEMO_PASSWORD | Initial administrator and demo accounts |
| SMTP_HOST, SMTP_PORT, SMTP_FROM, SMTP_USER, SMTP_PASSWORD | Optional STARTTLS mail delivery for reset links |
| ASSISTANT_ENDPOINT, ASSISTANT_MODEL, ASSISTANT_KEY | Optional backend model adapter |
| SPRING_PROFILES_ACTIVE, PUBLIC_ORIGIN, S3_BUCKET, AWS_REGION | Production profile and AWS settings. See the [production example](aws/production.env.example). |

## Design and implementation

```mermaid
flowchart LR
  Shopper[Storefront] -->|Fetch| API[Spring Security and MVC]
  Admin[Admin and Chart.js] --> API
  API --> Services[Java services]
  Services --> Data[JPA and JDBC]
  Data --> MySQL[(MySQL 8)]
  Services --> Images[Local files or S3]
  Services --> Assistant[Local retrieval and optional model]
```

* **Client** uses HTML5, CSS Grid and Flexbox, ES modules, Fetch, Lucide, Chart.js, Inter and Plus Jakarta Sans. Fonts and scripts are served locally. See [original asset prompts](documentation/assets.md).
* **Server** uses Spring Boot 3.5.8, MVC, Security, Hibernate, Bean Validation, Maven and springdoc. See [architecture, authentication and checkout diagrams](documentation/architecture.md).
* **Database** uses [26 application tables](database/schema.sql), a [Mermaid ER diagram](database/ER-diagram.md), [repeatable demo imports](database/seed_data.sql) and [27 SQL exercises](database/advanced_queries.sql). The initial dataset includes 104 products, 10 categories, 18 brands, 20 customers and 180 orders.
* **API** includes [usage examples](documentation/api-documentation.md), the [OpenAPI export](documentation/openapi.json) and a [Postman workflow](postman/ShopSphere.postman_collection.json).
* **Deployment** includes [Dockerfile](backend/Dockerfile), [Compose](docker-compose.yml), [CI](.github/workflows/ci.yml), an [AWS diagram](aws/architecture.md) and [Mumbai deployment instructions](aws/deployment-guide.md). No AWS account was accessed.

### Security decisions

Passwords use BCrypt. Access cookies last 15 minutes. Rotating refresh credentials last seven days and are stored as SHA-256 digests. Reset tokens are single-use with a 20-minute lifetime. Cookies use HttpOnly and SameSite Strict, with Secure in production. Gate requires a non-simple X-Shop header for writes, rejects cross-site Fetch requests for mutations and does not grant CORS access. Preserve the same-origin boundary when changing proxy settings.

Server-side checks scope customer records to the signed-in user and require administrator roles for management APIs. Parameter binding and allowlisted sort expressions isolate SQL from request values. Browser rendering escapes dynamic text. The upload handler limits image size, decodes JPEG or PNG, re-encodes a PNG and assigns a random filename. Authentication and assistant requests are separately limited per IP on one instance. Keep secrets and runtime data outside Git.

## Repository map

```text
ShopSphere/
  frontend/          index.html, pages, components, admin, js, css, assets
  backend/           pom.xml, Dockerfile, src/main, src/test
  database/          schema, demo data, SQL workbook, ER diagram
  aws/               Nginx, service unit, IAM, monitoring and deployment
  ai-assistant/      adapter and local retrieval notes
  documentation/     design, API schema, test report and write-ups
  screenshots/       actual Chrome captures
  postman/           collection with assertions
  scripts/           local PowerShell helpers
  tests/             browser scenarios
  .github/workflows/ Maven and Docker checks
  docker-compose.yml  .env.example  LICENSE
```

## Verification

Run `mvn -B -f backend/pom.xml test` with the native test schema configured. The [test report](documentation/testing-report.md) records 14 passing JVM tests, including a last-unit checkout race. The Postman collection passed 23 assertions under Newman. Browser runs modify the local demonstration database and refresh the screenshots.

```sh
npm install --no-save --no-package-lock playwright-core
node tests/store.cjs
node tests/mobile.cjs
```

Run those commands with Chrome installed, ADMIN_PASSWORD exported, the default admin email and the app at localhost:8080. The first scenario uses one unit of the top headphone result. The second expects product 11 to have at least two units. [Review the final checklist](documentation/verification.md).

### Screenshots

| Catalogue | Product | Dashboard |
| --- | --- | --- |
| ![Catalogue](screenshots/catalog.png) | ![Detail](screenshots/product.png) | ![Dashboard](screenshots/dashboard.png) |

[Mobile](screenshots/home-375.png) · [Tablet](screenshots/home-768.png) · [Laptop](screenshots/home-1024.png) · [Assistant](screenshots/assistant.png) · [Cart](screenshots/cart.png) · [Checkout](screenshots/checkout.png) · [Tracking](screenshots/tracking.png)

## Portfolio notes

[Java](documentation/java-project-writeup.md) · [SQL](documentation/sql-project-writeup.md) · [HTML, CSS and JavaScript](documentation/frontend-project-writeup.md) · [AWS](documentation/aws-project-writeup.md) · [Requirements](documentation/software-requirements.md)

## Known limits and next steps

* Demo models share 32 original product tiles. Selected products have additional gallery photos. Variants share inventory. Sales and testimonials are synthetic. Date filtering uses the order placement date.
* Payments, shipping and tax are demonstrations. There is no carrier integration, live gateway, returns processing or newsletter delivery. SMTP is required for password recovery emails.
* The assistant uses lexical matching and a short browser history. No paid model was tested. A future version could evaluate semantic retrieval against a larger dataset.
* Administration tables other than products load whole result sets. Production work should include pagination at scale, shared rate limiting, audit retention, session cleanup, monitoring and recovery tests.
* Docker configuration passed syntax validation. The engine, hosted CI, live AWS environment, SMTP transport and remote model remain unverified. This repository makes no production readiness claim.

Original code is distributed under the [MIT license](LICENSE). Third-party scripts and fonts retain their licenses in [frontend/assets](frontend/assets).
