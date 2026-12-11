# Coding Conventions

<!-- 코딩 규칙: 모든 에이전트와 개발자가 따르는 공통 규칙 -->

## General Rules

- Follow consistent coding conventions throughout the project.
- Prefer readability and maintainability over clever or overly concise code.
- Use meaningful names for classes, functions, variables, and files.
- Avoid abbreviations unless they are widely accepted.
- Keep functions small and focused on a single responsibility.
- Avoid unnecessary comments. Explain why rather than what.
- Do not duplicate existing logic.
- Avoid premature optimization.

## Code Modification

- Read existing code before modifying it.
- Follow the existing project structure and coding style.
- Do not rewrite working code without a clear reason.
- Minimize changes to unrelated files.
- Do not remove existing functionality unless explicitly requested.

## Dependency Management

- Do not add new dependencies without explaining the reason.
- Prefer existing libraries and built-in functionality.
- Avoid introducing multiple libraries that solve the same problem.
- Verify library compatibility with Kotlin Multiplatform before adding dependencies.
- Vet every new dependency: exact artifact name (watch for typosquats), maintained publisher, recent releases, license. Record the reason in `docs/ARCHITECTURE.md` §6.
- Pin exact versions in `gradle/libs.versions.toml`. No snapshot, dynamic (`+`) or `latest` versions.
- Use only the repositories already declared in `settings.gradle.kts` (Google, Maven Central, Gradle Plugin Portal).

## Security Rules

<!-- 보안 규칙: 작업을 마치기 전에 이번에 바뀐 코드(diff)만 이 목록으로 점검한다 (CLAUDE.md "Before Completing a Task") -->

Check only the lines you changed. If nothing applies, move on silently. If something does, report file, line, and risk, and apply the smallest fix that keeps the existing conventions. At most two fix passes per change; if it is still unclear, ask before changing behavior.

### Secrets and credentials

- Never hardcode keys, tokens, passwords, private keys, or connection strings in code, Gradle files, manifests, or Terraform.
- Configuration that is secret comes from environment variables (local), SSM Parameter Store / Secrets Manager (AWS), or GitHub Secrets (CI). Commit only `*.example` files.
- Never stage `.env*`, `local.properties`, `*.tfvars`, `*.tfstate`, keystores, or key files (they are in `.gitignore`; do not force-add them).
- Never log secrets, tokens, or Authorization headers.

### Injection and unsafe execution

- Room: SQL only in `@Query` with bound parameters (`:name`). No `@RawQuery` or SQL built by string concatenation or templates from user input.
- Backend: Spring Data JPA methods or JPQL/native queries with bound parameters only. No string-concatenated SQL.
- No user input in shell commands, `ProcessBuilder`, or reflection.
- Do not deserialize untrusted data into arbitrary types; use explicit DTOs with kotlinx.serialization / Jackson.
- The server never fetches URLs supplied by clients (SSRF).

### Authentication and authorization (backend)

- Every endpoint except `/auth/google` and `/auth/refresh` requires a valid access token.
- The user id always comes from the verified token, never from the request body, path, or query.
- Every read and write is scoped to that user id. Another user's resource returns `404`, not `403`, so ids cannot be probed (IDOR).
- Sync push validates that each changed record belongs to the caller before writing.

### Input validation and data exposure

- Validate every request DTO with Bean Validation (lengths match `docs/DB_SCHEMA.md`, enums, dates).
- Errors use `ProblemDetail` without stack traces, SQL, or internal class names (`server.error.include-stacktrace=never`).
- Responses never include other users' data, password-like fields, or refresh tokens beyond the auth endpoints.
- CORS: disabled (mobile app only). Enable it only for a named web origin if a web client is added.
- App: HTTPS only (no `usesCleartextTraffic`); do not log note, task, or event content in release builds; keep `android:allowBackup="false"`.

### Infrastructure (Terraform / AWS)

- No `0.0.0.0/0` ingress except 443/80 on the ALB. RDS is never publicly accessible.
- IAM policies are least-privilege; no `Action: "*"` or `Resource: "*"` unless the AWS API requires it (comment why).
- S3 buckets block public access and use encryption. Terraform state is never committed.

## Language-Specific Notes

<!-- 언어별 보충 규칙 (기존 PLAN.md 기술 규칙에서 정리) -->

### Frontend (Kotlin / Compose Multiplatform)

- Follow the official Kotlin coding conventions.
- Shared code goes in `commonMain`; platform-only code (notifications, permissions, background work) goes in `androidMain` / `iosMain` via `expect` / `actual`.
- Use `kotlinx-datetime` in shared code. Do not use `java.time` in `commonMain`.
- One screen = `XxxScreen` (Composable) + `XxxViewModel` + `XxxUiState`.
- UI observes the local database only. Network calls go through the sync layer.
- Represent "no date" / "no time" with `null`. Never use sentinel values.

### Backend (Java 21 / Spring Boot)

- Package by feature (`task`, `event`, `note`, `habit`, `review`, `auth`, `sync`, `common`).
- Keep controllers thin; business rules and transactions live in services.
- Never expose JPA entities in API responses. Use DTOs (`record`).
- Change the schema only through Flyway migrations.
- Return errors as RFC 7807 `ProblemDetail`.
