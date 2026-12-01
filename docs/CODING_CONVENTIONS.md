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
