# Database Configuration Guide

This guide explains how the TaskMesh backend connects to **Neon PostgreSQL**, how database tests stay isolated with **H2**, and how to manage credentials safely on Windows.

## 1. Core Concepts: Environment Variables, JDBC, JPA, and Hibernate

| Layer | Role in TaskMesh |
| --- | --- |
| **Environment Variables** | Operating-system key/value pairs (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`) injected at runtime so secrets never live in source code or Git. |
| **JDBC** | Java Database Connectivity — the low-level standard Java API (and driver, `org.postgresql:postgresql`) that opens SSL TCP connections to PostgreSQL and executes SQL statements. |
| **JPA** | Jakarta Persistence API — a standard Java specification defining annotations, entity lifecycles, and repository contracts for mapping Java objects to relational tables (used via Spring Data JPA). |
| **Hibernate** | The default JPA implementation (ORM engine) inside Spring Boot. It translates JPA operations into PostgreSQL SQL, manages sessions, and validates schemas (`ddl-auto=validate`). |

In short: **environment variables** supply the credentials → **JDBC** talks to Neon over SSL → **Hibernate** generates/validates SQL → **JPA** gives your application a clean object-oriented persistence API.

## 2. Configuration Files

- [application.properties](../backend/src/main/resources/application.properties): Default configuration expecting `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` from the environment. Enforces `spring.jpa.hibernate.ddl-auto=validate`, disables `open-in-view`, defaults timestamps to `UTC`, and keeps SQL logging disabled.
- [application-dev.properties](../backend/src/main/resources/application-dev.properties): Optional development profile (`SPRING_PROFILES_ACTIVE=dev`) that enables formatted SQL logging (`show-sql=true`, `format_sql=true`, `org.hibernate.SQL=DEBUG`) without logging bind parameter values.
- [application-test.properties](../backend/src/test/resources/application-test.properties): Dedicated `test` profile using an in-memory **H2** database in PostgreSQL compatibility mode. H2 is declared with `<scope>test</scope>` in `pom.xml` so it is never packaged into production artifacts or used against Neon.
- [.env.example](../backend/.env.example): Placeholder template listing required variables. Real `.env` files are ignored by the root [`.gitignore`](../.gitignore).

> **Note on Hibernate Dialect:** Spring Boot 4 / Hibernate auto-detects the correct PostgreSQL dialect from JDBC metadata, so `hibernate.dialect` does not need to be hardcoded.

> **Note on Schema Management:** `spring.jpa.hibernate.ddl-auto=validate` prevents Hibernate from modifying or dropping tables in Neon. Schema creation/migrations will be introduced separately when entities are implemented.

## 3. Setting Environment Variables in Windows PowerShell

### Option A: Current PowerShell session only (recommended for testing)

Copy your connection details from the Neon Console (use the JDBC connection string with `sslmode=require`):

```powershell
$env:DB_URL = "jdbc:postgresql://<neon-host>/<database>?sslmode=require"
$env:DB_USERNAME = "<your_db_username>"
$env:DB_PASSWORD = "<your_db_password>"

# Optional: enable formatted SQL logging during development
$env:SPRING_PROFILES_ACTIVE = "dev"
```

Do not echo or commit `$env:DB_PASSWORD`. Variables set this way expire automatically when you close the PowerShell window.

### Option B: Persistent user environment variables

If you want variables to persist across sessions on your local machine:

```powershell
[Environment]::SetEnvironmentVariable("DB_URL", "jdbc:postgresql://<neon-host>/<database>?sslmode=require", "User")
[Environment]::SetEnvironmentVariable("DB_USERNAME", "<your_db_username>", "User")
[Environment]::SetEnvironmentVariable("DB_PASSWORD", "<your_db_password>", "User")
```

Open a new terminal afterward so the updated variables are loaded.

## 4. Security Practices

- Never hardcode database URLs, usernames, or passwords in `application.properties`, Java files, or docs.
- Never commit `.env` or `application-local.*` files; verify with `git status` once Git is initialized.
- Keep Neon SSL enabled via `?sslmode=require` (or `?sslmode=require&channel_binding=require` if provided by Neon).
- Do not enable `org.hibernate.orm.jdbc.bind=TRACE` in shared or production environments to avoid leaking parameter values in logs.

## 5. Verifying an Actual Neon PostgreSQL Connection

Once `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` are set in your PowerShell session:

1. **Quick startup verification (Spring Boot + HikariCP + Hibernate validate):**

   ```powershell
   cd backend
   mvn spring-boot:run
   ```

   Look for successful startup logs indicating:
   - HikariPool started (`TaskMesh` connects over JDBC/SSL)
   - Database dialect detected as PostgreSQL
   - `Started TaskMeshApplication` without `PSQLException` or `DataSourceBeanCreationException`

   Stop the server with `Ctrl+C`.

2. **Basic query verification (`SELECT 1`) without storing credentials:**

   If `psql` is installed locally, run against your Neon URI with SSL enabled, or verify via Java/JShell using the downloaded PostgreSQL JDBC jar from Maven's local repository:

   ```powershell
   $pgJar = Get-ChildItem "$env:USERPROFILE\.m2\repository\org\postgresql\postgresql" -Recurse -Filter "postgresql-*.jar" |
       Where-Object { $_.Name -notmatch 'sources|javadoc' } |
       Sort-Object LastWriteTime -Descending |
       Select-Object -First 1 -ExpandProperty FullName
   @'
   import java.sql.*;
   try (var conn = DriverManager.getConnection(System.getenv("DB_URL"), System.getenv("DB_USERNAME"), System.getenv("DB_PASSWORD"));
        var stmt = conn.createStatement();
        var rs = stmt.executeQuery("SELECT 1, current_database(), version()")) {
       if (rs.next()) {
           System.out.println("Query OK: result=" + rs.getInt(1) + ", db=" + rs.getString(2));
       }
   }
   /exit
   '@ | jshell --class-path $pgJar -
   ```

   This executes a live `SELECT 1` over SSL using the exact same `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` variables without printing your password or modifying any database tables.

## 6. Running Automated Tests (No Neon Required)

```powershell
cd backend
mvn clean verify
```

`TaskMeshApplicationTests` runs with `@ActiveProfiles("test")`, boots the Spring context against in-memory H2 (`MODE=PostgreSQL`), verifies `DataSource` resolves to `H2`, and executes `SELECT 1`.
