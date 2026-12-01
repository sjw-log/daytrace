# Architecture

<!-- 시스템 구조, 모듈 구성, 동기화 프로토콜, 기술 결정 기록 -->

Status: **Draft v0.1** — update as the implementation lands.

## 1. System Overview

```text
┌──────────────────────────────┐        HTTPS / REST         ┌──────────────────────────┐
│ frontend (KMP + CMP)         │ ──────────────────────────▶ │ backend (Spring Boot)    │
│  Android / iOS               │   /api/v1, JWT              │  Java 21                 │
│  UI → ViewModel → Repository │ ◀────────────────────────── │  Controller → Service    │
│        ↓            ↓        │        sync push / pull     │        ↓                 │
│   Local DB (Room)  SyncManager│                            │   PostgreSQL (Flyway)    │
└──────────────────────────────┘                             └──────────────────────────┘
                                         Nginx (HTTPS) + Docker Compose on a Linux server
```

Principles:

- **Offline first** — the app is fully usable without a network. The local DB is the source of truth for the UI.
- **UI never calls the network directly.** Only `SyncManager` talks to the server.
- **Server is the source of truth across devices**, resolving conflicts and assigning versions.

## 2. Repository Layout

```text
project/
├── CLAUDE.md
├── PLAN.md
├── README.md
├── docs/
├── frontend/                 # KMP + Compose Multiplatform
│   ├── composeApp/src/
│   │   ├── commonMain/       # shared UI, ViewModels, domain, data
│   │   ├── commonTest/
│   │   ├── androidMain/      # notifications, permissions, WorkManager
│   │   └── iosMain/
│   └── iosApp/               # Xcode project (needs macOS)
├── backend/                  # Spring Boot (Gradle)
│   ├── src/main/java/...     # feature packages
│   ├── src/main/resources/db/migration/   # Flyway
│   ├── src/test/java/...
│   └── Dockerfile
├── docker-compose.yml        # local: postgres + backend
├── infra/                    # nginx, deployment scripts
└── .github/workflows/        # CI/CD
```

## 3. Frontend

<!-- 프론트엔드 = KMP 모바일 앱 -->

| Concern | Choice |
|---|---|
| UI | Compose Multiplatform, Material 3 |
| Navigation | Navigation Compose (Multiplatform) |
| State | MVVM, immutable `UiState`, unidirectional data flow |
| Async | Coroutines / Flow |
| Local DB | Room (KMP) — see D-001 |
| DI | Koin |
| Network | Ktor Client + kotlinx.serialization |
| Date/Time | kotlinx-datetime |
| Preferences | DataStore (theme, morning summary time, device calendar toggle) |

Package layout (`commonMain`):

```text
ui/            today/ calendar/ tasks/ habits/ notes/ review/ quickadd/ settings/ components/ theme/
navigation/
domain/        model/  parser/ (natural-language quick add)  recurrence/  stats/ (streak, completion rate)
data/          local/ (dao, entity)  remote/ (api, dto)  repository/  sync/
di/
```

Platform-specific (`androidMain`, `expect`/`actual` where shared code needs it):

| Feature | Android | iOS (later, needs macOS) |
|---|---|---|
| Google sign-in | Credential Manager | Google Sign-In SDK |
| Morning summary notification | WorkManager + NotificationManager | UNUserNotificationCenter |
| Home-screen widgets (today list, quick add, month) | Jetpack Glance | WidgetKit (Swift) |
| Device calendar (read-only) | `CalendarContract` | EventKit |
| Background sync | WorkManager | BGTaskScheduler |

Pure-Kotlin domain logic with heavy unit tests: natural-language parser, recurrence expansion, overdue rules, streak, completion rate.

## 4. Backend

| Concern | Choice |
|---|---|
| Runtime | Java 21, Spring Boot 3.x |
| Authentication | Google sign-in only: verify Google ID token server-side, then issue our own JWT (short access token, rotating refresh token stored in DB) |
| Persistence | Spring Data JPA, PostgreSQL 16, Flyway (`ddl-auto=validate`) |
| Validation / Errors | Bean Validation, RFC 7807 `ProblemDetail` |
| Docs | springdoc-openapi (Swagger UI) |
| Tests | JUnit 5, MockMvc, Testcontainers (PostgreSQL) |
| Cache | Redis only when a concrete need appears — see D-005 |

Feature packages: `auth`, `task`, `event`, `note`, `habit`, `review`, `sync`, `common`.
Every query is scoped to the authenticated `userId`.

## 5. Sync Protocol

<!-- 오프라인 우선 동기화: 모바일·서버가 함께 따르는 계약 -->

### 5.1 Shared fields

Every synced entity has: `id` (UUID, generated on the client), `createdAt`, `updatedAt` (UTC), `deletedAt` (soft delete / tombstone), `version` (server-assigned, monotonic).
The client additionally keeps `pendingSync: Boolean` locally (never sent).

### 5.2 Flow

1. A local write saves to the local DB and sets `pendingSync = true`.
2. `SyncManager` triggers on: app foreground, debounced after local writes, manual refresh, periodic background work (Android WorkManager).
3. **Push** — `POST /api/v1/sync/push` with all pending changes. Idempotent: re-sending the same change must be safe.
4. **Pull** — `GET /api/v1/sync/pull?since={cursor}` returns all server changes after the cursor and a new cursor.
5. The client applies pulled changes, clears `pendingSync` for accepted items, and stores the new cursor.
6. First sign-in: data created before sign-in (local-only builds) is pushed to the new account.

Synced entities: tasks, task completions, events, notes, note checklist items, habits, habit checks, daily reviews.
Not synced: device-calendar events (read-only, read from the phone each time), local settings.

### 5.3 Conflict resolution

- Default: **Last-Write-Wins by `updatedAt`**.
- When the server rejects or overrides a pushed change, it returns the winning version; the client overwrites its local copy.
- Deletes propagate as tombstones (`deletedAt != null`). Tombstones are kept on the server (purge policy: TBD).

### 5.4 Open questions

- Clock skew between devices (consider server-received time as tiebreaker).
- Tombstone retention period.
- Field-level merge for notes (currently whole-record LWW).

## 6. Decision Records

<!-- 기술 결정 기록 (ADR 요약). 새 결정은 아래 표에 추가하고 필요하면 하위 섹션으로 상세 기술 -->

| ID | Decision | Status | Reason |
|---|---|---|---|
| D-001 | Local DB: Room (KMP) | Accepted (2026-12-01) | Stable KMP support (Android + iOS) with the bundled SQLite driver; same DAO/Entity API as Android Room, Flow queries, compile-time checked SQL. SQLDelight was the alternative (SQL-first, mature on KMP) but adds a new mental model for no gain at this scale |
| D-002 | Cross-platform: KMP + Compose Multiplatform | Accepted | Reuse Kotlin/Compose experience, share UI and logic |
| D-003 | Backend: Java 21 + Spring Boot | Accepted | Widely used in industry, good for portfolio |
| D-004 | Offline first + automatic sync | Accepted | Daily usability and a meaningful technical challenge |
| D-005 | Redis deferred | Accepted | No current need; PostgreSQL is sufficient |
| D-006 | DI: Koin | Accepted | Hilt is Android-only |
| D-007 | Google sign-in only | Accepted | User choice; no password storage, simpler security surface |
| D-008 | Rule-based Korean natural-language parser in `commonMain` | Accepted | Works offline, no external API cost, fully testable |
| D-009 | Device calendar is read-only and never stored | Accepted | Avoids duplicate data and sync conflicts with the phone's calendar |
| D-010 | Recurrence: series row + per-occurrence completions; whole-series edits only | Accepted (MVP) | Simple model; per-occurrence exceptions deferred |
| D-011 | Drag-to-reorder: `sh.calvin.reorderable` 2.5.1 | Accepted (2026-12-01) | Compose has no built-in list reordering; the library supports Compose Multiplatform and handles auto-scroll and animation. Hand-rolling gives the same UX with more code and risk |
