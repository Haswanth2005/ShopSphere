# Deploying to Mumbai

**Status** — configuration prepared, no AWS resources created. This guide describes a future deployment. Obtain approval for expenses first. The checked-in Compose configuration is for development only.

## 1. Budget and networking

1. Select `ap-south-1`, set a budget alert and tag the stack. Use the [AWS Pricing Calculator](https://calculator.aws/) before provisioning. For one continuous demo month, estimate 730 hours of one EC2 instance with enough RAM for Java, one 20 GiB EBS disk, 730 hours of one single-AZ RDS instance with 20 GiB storage, one public IPv4 address, 1 GiB of S3 assets and 1 GiB of logs. Add backup retention, S3 requests, data transfer, DNS and any NAT, support or extended database support charges. Actual cost depends on instance choices, usage and current regional rates. No free tier is assumed.
2. In a VPC with DNS enabled create a public subnet for EC2 and private subnets in at least two availability zones for a DB subnet group. Only the public subnet routes directly to an internet gateway. See [RDS VPC scenarios](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/USER_VPC.Scenarios.html).
3. Allow inbound TCP 443 and 80 for HTTPS and redirection on the application group. Prefer Session Manager for administration. If using SSH, limit 22 to the administrator's IP. Keep 8080 closed. Allow the DB group inbound TCP 3306 **only from the application security group**. Permit outbound connections needed for DNS, TLS, RDS and optional SMTP. Avoid a public DB endpoint.
4. Create encrypted RDS MySQL 8 using that subnet group and DB group. Disable public access, set backups and use the actual DNS endpoint. Create an empty `shopsphere` schema and dedicated schema-scoped user from the app host. Grant the Flyway user CREATE, ALTER, INDEX, REFERENCES, CREATE VIEW and application DML on this schema. Consider separating migration and runtime privileges before launch. Never run the demo seed against RDS.

## 2. Assets and logging

1. Create a unique private S3 bucket in Mumbai with encryption and [Block Public Access](https://docs.aws.amazon.com/AmazonS3/latest/userguide/access-management-block-public-access.html) enabled. Create the log group `/shopsphere/app` with a short retention period.
2. Substitute the bucket and account in [iam.json](setup-scripts/iam.json). Attach the scoped policy to an EC2 instance role. Add only the permissions required by your chosen management and monitoring setup. Require IMDSv2. Leave AWS access key variables unset. The app reads and writes the `products/` prefix.
3. Launch a patched Linux EC2 host with this role. Install Java 21, Nginx and the CloudWatch agent. Create a non-login `shopsphere` user and group, a root-owned `/opt/shopsphere` directory and an application-owned `/var/log/shopsphere` directory. Allow the agent to read the log directory. Load [cloudwatch.json](setup-scripts/cloudwatch.json) with the agent control command for EC2, then check for fresh events. Configure CPU, free storage, connection and health-check alarms.

## 3. Application and TLS

1. Build from a reviewed commit with `mvn -B -f backend/pom.xml verify` against a separate local test database. Transfer the verified JAR as `/opt/shopsphere/shopsphere.jar`. Save the previous binary and a DB snapshot before upgrades.
2. Follow [RDS TLS verification](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/UsingWithRDS.SSL.html). Download the regional CA bundle from AWS. Import the applicable root CA certificates into the Java 21 trust store, using distinct aliases with keytool. Verify the chain and the RDS hostname. Production JDBC requires VERIFY_IDENTITY. Plan for CA rotation.
3. Populate `/etc/shopsphere.env` from [production.env.example](production.env.example) using a secure secret distribution process. Restrict file ownership to root and mode 0600. Provide a random JWT secret of at least 32 bytes, the private RDS endpoint and DB credentials, image bucket, HTTPS origin without trailing slash, an admin email and strong initial password. Set SMTP credentials for authenticated STARTTLS. Do not set DEMO_PASSWORD. Production applies V1 only. Remove the bootstrap password after first sign-in and rotate that password through the account page.
4. Install [shopsphere.service](setup-scripts/shopsphere.service) in `/etc/systemd/system/`. Run these commands on the host.

```sh
sudo systemctl daemon-reload
sudo systemctl enable --now shopsphere
curl -fsS http://127.0.0.1:8080/actuator/health
```

5. Point DNS to EC2. Obtain a valid certificate for that host and configure automatic renewal. Replace all example hostnames and certificate paths in [nginx.conf](nginx.conf). Install under the Nginx HTTP include directory, disable any conflicting default site, validate with `sudo nginx -t`, and reload Nginx. The application listens on loopback. Only Nginx supplies trusted forwarded headers.
6. Verify HTTPS redirection, cookie flags, customer isolation, image upload and display, DB backups and a test restoration, health, logs, alerting and the denial of public DB connectivity. Create brands, categories, products and coupons from the admin interface. Update the sample home campaigns in `frontend/pages/home.js` and navigation in `frontend/components/shell.js` to match the real catalogue before publishing. Replace all demonstration copy, policies and simulated financial flows as appropriate. The local tests do not validate these AWS steps.

## Optional delivery workflow

The GitHub workflow builds and tests and produces a JAR. To extend it, require protected-environment review on a release tag, exchange GitHub OIDC identity for a restricted deployment role, store a checksummed artifact in a private release prefix and invoke a scoped Systems Manager deployment on tagged instances. Verify the checksum before replacing the JAR. Restart, probe health and roll back on failure. Use compatible forward migrations or a rehearsed database recovery plan. Automated cloud deployment is intentionally unconfigured.

## Cleanup

Stop traffic, export needed data and verify retention requirements. Remove DNS entries and alarms. Terminate EC2 and release its public address and leftover volumes. Delete RDS after deciding whether to retain a final snapshot. Remove unwanted snapshots and backups. Empty S3 versions and delete markers before removing the bucket. Remove unused log groups, secrets, instance profiles, roles, endpoints, NAT gateways, security groups and VPC resources. Review billing again after usage records settle.
