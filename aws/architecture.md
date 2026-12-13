# Mumbai deployment design

This is a proposed deployment. All verification used the local machine.

```mermaid
flowchart LR
  B[Browser] -->|HTTPS| N
  subgraph VPC[ap-south-1 VPC]
    subgraph Web[Public subnet / app security group]
      N[Nginx on EC2] -->|loopback 8080| JVM[Java 21 systemd service]
    end
    subgraph DB[Private DB subnet group across two AZs]
      R[(RDS MySQL 8)]
    end
    JVM -->|TLS 3306 from app group| R
    C[CloudWatch agent] -->|read rotated logs| JVM
  end
  IAM[EC2 instance profile] -. grants .-> JVM
  JVM -->|SDK / products prefix| S[Private S3]
  C --> L[CloudWatch Logs]
```

The browser requests a UUID at `/uploads/`. The service fetches only a PNG object under `products/` using the default SDK credential chain. No public bucket or static AWS key is needed. Only the administration API writes images. Public product photos must never contain sensitive data. Database metadata and order history reside in RDS.

A single application host is a failure domain. A production rollout should assess multi-AZ RDS, a load balancer, multiple application instances, central rate limits and a caching layer for images. These changes incur additional costs.
