# Operation Oracle

Operation Oracle is an EE5805 Java Servlet/JSP application packaged as a Maven WAR for Apache Tomcat 9.

## Requirements

- JDK 21.0.11 to run the build, with Java 11-compatible bytecode (`maven.compiler.release=11`)
- Maven 3.9.16
- Apache Tomcat 9.0.52 (Servlet API 4.0, `javax.servlet.*`)
- MySQL Server and client 8.0.28

## Database separation

Use two databases with an application account such as `oracle_app@localhost`:

- `operation_oracle_dev` for local Tomcat development
- `operation_oracle_test` exclusively for integration tests

The application reads development settings from:

```text
ORACLE_DB_URL=jdbc:mysql://localhost:3306/operation_oracle_dev?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC
ORACLE_DB_USER=oracle_app
ORACLE_DB_PASSWORD=<local-secret>
```

MySQL integration tests read only these separate variables and never fall back to the development database:

```text
ORACLE_TEST_DB_URL=jdbc:mysql://localhost:3306/operation_oracle_test?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC
ORACLE_TEST_DB_USER=oracle_app
ORACLE_TEST_DB_PASSWORD=<local-secret>
```

Never commit real credentials. For local-only development, an ignored
`src/main/resources/application.properties` may be copied from
`application.properties.example`; environment variables take precedence.

## AI provider configuration

Mock remains the safe local default. Select the provider explicitly in the process that starts Tomcat:

```text
ORACLE_AI_PROVIDER=mock
```

For the classroom Azure APIM Chat Completions service use:

```text
ORACLE_AI_PROVIDER=azure
ORACLE_AZURE_ENDPOINT=<azure-endpoint>
ORACLE_AZURE_API_KEY=<classroom-api-key>
ORACLE_AZURE_CONNECT_TIMEOUT_SECONDS=10
ORACLE_AZURE_REQUEST_TIMEOUT_SECONDS=30
```

The endpoint must be HTTPS. Azure mode fails at initialization if its endpoint or key is missing,
and an unknown provider also fails explicitly. There is no silent fallback: to return to local mock
operation, restart Tomcat with `ORACLE_AI_PROVIDER=mock`. Never put a real key in source control,
JSP parameters, sessions, logs, or the database. Tomcat must be launched by a process that inherits
these variables.

For classroom execution, `src/main/resources/azure.properties.example` may be copied to the
gitignored `src/main/resources/azure.properties`. Environment variables override every value in
that classpath file. Do not commit the real file to public GitHub; if a teacher explicitly requires
the final ZIP to contain the classroom key, add it only to that submission copy without changing Java code.

Normal `mvn test` runs no external Azure request. A real classroom smoke requires all Azure variables
above and `ORACLE_RUN_AZURE_LIVE_TEST=true`; it performs a BaZi request and interpretations in all
three supported languages. If those credentials are absent, the live test is reported as skipped,
not passed.

## Initialize schema and fortune seed

`01_schema.sql` is database-independent and creates only tables. Select the database explicitly and import schema before seed:

```powershell
mysql --user=oracle_app --password --database=operation_oracle_dev --execute="SOURCE src/main/resources/db/01_schema.sql"
mysql --user=oracle_app --password --database=operation_oracle_dev --execute="SOURCE src/main/resources/db/02_seed_fortunes.sql"
```

For the isolated test database, replace `operation_oracle_dev` with `operation_oracle_test`.
The seed is idempotent and contains all 96 poems from the course appendix.

Validate the seed independently:

```powershell
python tools/validate_fortune_seed.py
python tools/validate_fortune_seed.py --self-test
```

## Build and test

```powershell
mvn test
mvn clean package
```

Without complete `ORACLE_TEST_DB_*` variables, the MySQL integration test is explicitly skipped. It refuses every database name except `operation_oracle_test` and refuses the root account.

## Deploy to Tomcat 9

1. Stop Tomcat.
2. Remove only the old `webapps/operation-oracle` expanded application directory.
3. Copy `target/operation-oracle.war` into Tomcat's `webapps` directory.
4. Start Tomcat with `ORACLE_DB_*` available to its process.
5. Verify `/operation-oracle/health`, then register and sign in.

## Submission package and running on another PC

The MySQL database itself is not embedded in the project ZIP or WAR. A new computer must
have a compatible MySQL service available, create its own database, and import the included
schema and seed SQL files. Do **not** copy a local MySQL data directory such as
`C:\ProgramData\MySQL` or `MySQL Server 8.0\Data`; those files are tied to the original
server installation, version, permissions, and Windows service.

A recommended submission package is:

```text
Operation_Oracle_Group8/
├─ source/                         # complete Maven project
│  ├─ pom.xml
│  ├─ README.md
│  ├─ src/
│  └─ tools/
├─ dist/
│  └─ operation-oracle.war
├─ database/
│  ├─ 01_schema.sql
│  └─ 02_seed_fortunes.sql
├─ config/
│  ├─ application.properties.example
│  └─ azure.properties.example
├─ evidence/                       # screenshots of completed live validation
└─ Operation_Oracle_Group8.pptx
```

Do not include `.git/`, the full `target/` directory, Tomcat logs, local database files,
real database passwords, or other machine-specific files. Only the packaged WAR from
`target/operation-oracle.war` needs to be copied into `dist/`.

### Recreate the database on a new computer

Create the development database with UTF-8 support:

```sql
CREATE DATABASE operation_oracle_dev
CHARACTER SET utf8mb4
COLLATE utf8mb4_0900_ai_ci;
```

Import the schema and all 96 fortune poems:

```powershell
mysql --user=<mysql-user> --password --database=operation_oracle_dev --execute="SOURCE source/src/main/resources/db/01_schema.sql"
mysql --user=<mysql-user> --password --database=operation_oracle_dev --execute="SOURCE source/src/main/resources/db/02_seed_fortunes.sql"
```

The MySQL account does not have to be named `oracle_app`, but it must have permission to
read and write `operation_oracle_dev`. Configure the application before starting Tomcat:

```powershell
$env:ORACLE_DB_URL = "jdbc:mysql://localhost:3306/operation_oracle_dev?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC"
$env:ORACLE_DB_USER = "<mysql-user>"
$env:ORACLE_DB_PASSWORD = "<mysql-password>"
```

### Select Azure or Mock mode

For a live classroom Azure run:

```powershell
$env:ORACLE_AI_PROVIDER = "azure"
$env:ORACLE_AZURE_ENDPOINT = "<classroom-endpoint>"
$env:ORACLE_AZURE_API_KEY = "<classroom-api-key>"
```

If the classroom key has expired or Azure is unavailable, the complete local workflow can
still be demonstrated explicitly in Mock mode:

```powershell
$env:ORACLE_AI_PROVIDER = "mock"
```

There is no silent Azure-to-Mock fallback. Restart Tomcat after changing the provider.

### Deploy the submitted WAR

Copy the submitted WAR into Tomcat:

```powershell
Copy-Item ".\dist\operation-oracle.war" "<tomcat-home>\webapps\operation-oracle.war" -Force
```

Tomcat must be started from a process that inherits the database and AI provider environment
variables. Then verify:

```text
http://localhost:8080/operation-oracle/health
http://localhost:8080/operation-oracle/
```

A `404` at `http://localhost:8080/` alone is not an application failure when no Tomcat ROOT
application is installed.

For assessment or future reproduction, retain screenshots or other evidence showing:

- the Maven test summary with no failures, errors, or skips;
- successful Simplified Chinese, English, and Japanese Azure results;
- the page identifying the Azure provider;
- `/operation-oracle/health` returning `200 / OK`;
- a persisted `fortune_readings` row with `mock=false`.

Do not include API keys, database passwords, or private birth details in screenshots.

## Current capabilities

- Registration with server-side input and IANA time-zone validation
- Global UTF-8 request and response handling before CSRF or form parameter parsing
- Verified utf8mb4 persistence and browser display for Chinese birth places
- Complete IANA time-zone selection with common zones placed first
- PBKDF2-HMAC-SHA256 password hashing
- Login, logout, 30-minute sessions and session-fixation protection
- CSRF protection for authentication POST forms
- Protected dashboard showing the registered birth profile
- JDBC DAOs using fresh connections and prepared statements
- All 96 fortune poems available in the database seed
- Immutable fortune-generation command, result and persistence-draft models
- Stateless application orchestration for mock BaZi, deterministic daily selection,
  catalog lookup, multilingual mock interpretation and persistence handoff
- JDBC fortune catalog and reading sink adapters with parameterized SQL and fresh connections
- Authenticated `/fortune` GET/POST flow with strict interest selection and session-controlled language
- CSRF-protected mock BaZi and multilingual mock interpretation pages
- Fully localized Simplified Chinese, English and Japanese fortune result views,
  including static labels, formatted Beijing Time, categories, interests and interpretations
- Session-scoped global interface language switching across public pages, authentication,
  Dashboard, Fortune forms and results; switching preserves the current page and authenticated session,
  and the same preference exclusively controls the interpretation language
- UTF-8 native language names verified as `简体中文`, `English`, and `日本語`, with no duplicate
  interpretation-language selector on the Fortune form
- Fortune reading snapshot persistence in the existing `fortune_readings` schema

BaZi and interpretation support both the local mock service and the Azure GPT-4o adapter.
Azure responses are schema-validated and stored with `mock=false`; failed Azure calls do not
fall back or persist a reading. The final visual theme and presentation deck remain out of scope.

Phase 4 live validation completed successfully against the classroom Azure APIM service and
the isolated MySQL environment. The real test suite completed with no failures, errors, or
skips: Azure BaZi plus Simplified Chinese, English, and Japanese interpretations all passed,
as did the MySQL integration tests. The packaged WAR also passed the Tomcat Azure Web flow;
the page identified the Azure provider, the reading persisted with `mock=false`, and CSRF,
authenticated sessions, and global language switching showed no regression.

Phase 3 automated HTTP smoke passed against the packaged WAR on Tomcat 9: health,
authentication, CSRF rejection, strict validation, all three response languages,
deterministic same-day selection, two-session isolation, bounded concurrent requests,
real reading persistence, and targeted smoke-data cleanup were verified.

Manual browser validation also passed for Simplified Chinese, English, and Japanese
interface switching, authenticated-session preservation, current-page preservation,
Fortune form interaction, and localized result rendering. No mojibake, duplicate
language selector, unexpected logout, cross-session language leakage, or obvious
layout issue was observed during manual validation.

The UI calls the converted China Standard Time value **Beijing Time** (北京时间/
北京時間). Internally the application correctly uses the canonical IANA zone ID
`Asia/Shanghai`; `Asia/Beijing` is not a valid or accepted zone ID.
