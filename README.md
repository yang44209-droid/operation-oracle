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

The current BaZi and interpretation services are deliberately mock implementations
for education and entertainment. Real Azure OpenAI integration, the final visual
theme, and the presentation deck are not implemented.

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
