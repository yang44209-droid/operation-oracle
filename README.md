# Operation Oracle

Operation Oracle is an EE5805 Java Servlet/JSP application packaged as a Maven WAR for Apache Tomcat 9.

## Requirements

- JDK 21.0.11 to run the build, with Java 11-compatible bytecode (`maven.compiler.release=11`)
- Maven 3.9.16
- Apache Tomcat 9 (Servlet API 4.0, `javax.servlet.*`)
- MySQL 8

## Database setup

Set these environment variables; never commit real credentials:

```text
ORACLE_DB_URL=jdbc:mysql://localhost:3306/operation_oracle?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC
ORACLE_DB_USER=oracle_app
ORACLE_DB_PASSWORD=your-local-password
```

For local-only configuration, copy `src/main/resources/application.properties.example` to
`src/main/resources/application.properties`. The real file must remain uncommitted.

Create the schema with a MySQL account that is allowed to create databases and tables:

```powershell
mysql -u root -p < src/main/resources/db/01_schema.sql
```

The application account only needs normal access to the resulting `operation_oracle` schema.

## Build

```powershell
mvn test
mvn clean package
```

Deploy `target/operation-oracle.war` to Tomcat 9.

## Phase 1 capabilities

- Registration with server-side input and IANA time-zone validation
- PBKDF2-HMAC-SHA256 password hashing
- Login, logout, 30-minute sessions and session-fixation protection
- CSRF protection for all authentication POST forms
- Protected dashboard showing the registered birth profile
- JDBC DAOs using a fresh connection and prepared statements per operation

The 96 fortune poems have not yet been integrated into `main`. Mock AI and real Azure integration are not implemented.
