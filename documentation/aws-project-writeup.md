# AWS project write-up

ShopSphere runs locally. I prepared an AWS deployment design for the Mumbai region, ap-south-1, and created configuration files for a future rollout. I did not provision EC2, RDS, S3, IAM, VPC or CloudWatch resources. The cloud configuration has not been exercised against an AWS account.

The proposed architecture places Nginx and the Java 21 application on EC2. The supplied Nginx configuration redirects HTTP requests to HTTPS and proxies requests to the Spring Boot service on loopback. A systemd unit describes how the application would start and restart under a dedicated operating system account.

The production profile configures a MySQL connection using an RDS hostname and TLS identity verification. The design uses private database subnets and restricts inbound database traffic to the application security group. The deployment guide covers the RDS trust chain and a separate empty production schema.

For product images I implemented a storage choice in the backend. Local development writes validated PNG files to disk. The cloud branch uses the AWS Java SDK with a configured S3 bucket. A sample IAM policy restricts object reads and writes to a product prefix. The proposed EC2 instance role supplies temporary credentials. A CloudWatch agent configuration describes how to collect application logs.

I verified the local Maven build, MySQL integration, image upload handling, health endpoint and Docker Compose syntax. The repository also contains a GitHub Actions workflow for build and test automation. Actual cloud deployment, monitoring, cost measurement and recovery exercises remain future verification tasks.
