# CLAUDE.md — DAYTRACE

<!-- Claude가 매 세션 가장 먼저 읽는 파일. 세부 규칙은 docs/ 로 분리하고 여기엔 핵심만 둔다 -->

DAYTRACE is a personal planner app that manages events, tasks, and notes in one place.
Capture → Organize → Execute → Reflect. Simple, but not simplistic.

## Project Map

<!-- 프로젝트 구조와 각 문서의 역할 -->

| Path | Contents |
|---|---|
| `PLAN.md` | Product spec, roadmap, decision log (Korean) |
| `frontend/` | Kotlin Multiplatform + Compose Multiplatform app (Android first, iOS later) |
| `backend/` | Java 21 + Spring Boot 3 + PostgreSQL API server |
| `docs/ARCHITECTURE.md` | System architecture, module structure, sync protocol, decision records |
| `docs/CODING_CONVENTIONS.md` | Coding rules |
| `docs/GIT_CONVENTIONS.md` | Branch and commit rules |
| `docs/API_SPEC.md` | REST API contract |
| `docs/DB_SCHEMA.md` | Database schema |
| `docs/DESIGN_SYSTEM.md` | Design tokens and screen specs |
| `docs/WORK_LOG.md` | Work history — read the latest entry before starting, add one after finishing |
| `.claude/agents/` | Agent team (pm, design, mobile, backend, devops, qa) |

Read the relevant document before working on an area.

## Environment

<!-- 개발 환경: Windows. iOS 빌드는 Mac 확보 후 -->

- Development machine: Windows. Build and verify the Android target.
- Keep the project in an ASCII-only path (currently `C:\Users\tjwjddn\daytrace`). The Android Gradle Plugin refuses non-ASCII paths on Windows.
- `frontend/local.properties` (git-ignored) holds `sdk.dir`; escape backslashes as `C\:\\Users\\...`.
- iOS builds require macOS + Xcode and are deferred. Keep iOS code compilable, but do not claim it was verified.

## AI Agent Workflow

### Before Implementation

- Understand the user's requirements first.
- Inspect the existing project structure.
- Identify relevant files and dependencies.
- Check whether similar functionality already exists.
- Identify potential side effects.

### Planning

- For small tasks, implement directly after understanding the requirements.
- For medium or large tasks, present an implementation plan first.
- Explain important architectural decisions.
- Identify files that will be created or modified.
- Wait for approval before making major architectural changes.

### Implementation

- Implement only what is necessary for the requested task.
- Do not introduce speculative features.
- Do not make assumptions about unspecified business requirements.
- Reuse existing components and utilities.
- Maintain consistency with existing patterns.

### After Implementation

- Summarize what was changed.
- List created and modified files.
- Explain important technical decisions.
- Report test and build results.
- Mention known limitations or remaining issues.

### Work Log

<!-- 작업 기록 규칙: 모든 작업이 끝나면 docs/WORK_LOG.md 맨 위에 기록을 추가한다 -->

- After **every** task (feature, fix, refactor, docs, investigation), add an entry at the top of `docs/WORK_LOG.md` before reporting back.
- Use the entry template in that file: date, phase, summary, changed files, test/build results, decisions, remaining issues, next step.
- Record failures and skipped tests honestly. Never write that a test passed unless it was executed.
- Keep entries short; link to `PLAN.md` / docs sections instead of repeating them.
- If a decision was made, also record it in `PLAN.md` §10 or `docs/ARCHITECTURE.md` §6.

### Safety

- Never expose secrets or credentials.
- Never delete important files without permission.
- Never execute destructive commands without approval.
- Never overwrite user work without checking existing changes.

## Testing Rules

<!-- 테스트 규칙: 실행하지 않은 테스트를 통과했다고 말하지 않는다 -->

### General

- Write tests for important business logic.
- Test both normal and exceptional cases.
- Avoid tests that only verify implementation details.
- Keep tests independent and repeatable.

### Before Completing a Task

1. Review the modified code, including a security check of the diff against `docs/CODING_CONVENTIONS.md` "Security Rules" (report only real findings).
2. Run relevant tests.
3. Run build verification when appropriate.
4. Check for compilation errors.
5. Report any tests that could not be executed.

### Important

- Never claim that a test passed without executing it.
- Do not disable or remove failing tests just to make the build pass.
- Fix the root cause rather than hiding errors.
- Do not modify unrelated tests.

### Commands

<!-- 자주 쓰는 빌드·테스트 명령 (프로젝트 생성 후 실제 명령으로 갱신) -->

| Area | Build | Test |
|---|---|---|
| frontend (run in `frontend/`) | `./gradlew :composeApp:assembleDebug` | `./gradlew :composeApp:testDebugUnitTest` (runs `commonTest` on the JVM; `allTests` needs macOS for iOS) |
| backend | `./gradlew build` | `./gradlew test` |
| local stack | `docker compose up -d` | — |
| infra (run in `infra/terraform/envs/prod`) | `terraform fmt -check -recursive`, `terraform validate` | `terraform plan` (never `apply`/`destroy` without user approval) |

## Conventions

- Coding: follow `docs/CODING_CONVENTIONS.md`.
- Git: follow `docs/GIT_CONVENTIONS.md`. Do not commit unless asked.
- Scope changes (MVP, tech stack, destructive schema changes) need user approval and an entry in `PLAN.md` §10.
