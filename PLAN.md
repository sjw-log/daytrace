# DAYTRACE 개발 계획서 (v0.3)

> **생각을 기록하고, 계획을 정리하고, 하루를 돌아보는 개인 플래너.**
> Simple, but not simplistic.

이 문서는 Claude(및 `.claude/agents/`의 에이전트 팀)에게 **그대로 명령으로 맡길 수 있도록** 작성한 실행 계획서다.
v0.3은 사용자가 직접 고른 기능(2026-12-01 기능 선택)을 반영했다. 모든 결정은 [§10 결정 로그](#10-결정-로그)에 있다.

---

## 0. 한눈에 보기

| 항목 | 내용 |
|---|---|
| 제품 | 일정·할 일·메모·습관을 한곳에서 관리하는 개인 플래너 앱 |
| 개발 목적 | ① 내가 매일 실제로 쓰는 앱 ② 2028 취업용 풀스택 포트폴리오 |
| 플랫폼 | Android 우선 → iOS (Mac 확보 후 빌드·검증) |
| 앱 | Kotlin Multiplatform + Compose Multiplatform |
| 서버 | Java 21 + Spring Boot 3 + PostgreSQL |
| 인프라 | **AWS (서울 리전)** — Terraform, VPC, ECS Fargate, RDS PostgreSQL, ALB + ACM, Route 53, ECR, CloudWatch. 로컬은 Docker Compose, CI/CD는 GitHub Actions (D31) |
| 데이터 전략 | **오프라인 우선 + 자동 서버 동기화** (백업 = 서버 동기화) |
| 로그인 | **구글 로그인만** |
| 개발 환경 | Windows (Android·백엔드), macOS (iOS 빌드 시점에만) |
| 디자인 | Minimal Planner — 심플하지만 단순하지 않은 플래너형, 라이트/다크 |

### 제품 흐름 (Capture → Organize → Execute → Reflect)

1. **Capture** — `+` 버튼에 "내일 3시 운동"처럼 말하듯 적으면 날짜·시간이 자동 인식되어 저장. 날짜가 없으면 Inbox로
2. **Organize** — 필요할 때만 날짜·시간·우선순위·반복 지정
3. **Execute** — Today에서 오늘 할 일·습관을 확인하고 스와이프로 완료
4. **Reflect** — Daily Review에 한 줄 회고, 주간·월간 완료율 확인

### 차별화 포인트

| # | 차별점 | 설명 |
|---|---|---|
| ① | 날짜·시간에 얽매이지 않는 할 일 | 날짜 없음 / 날짜만 / 날짜+시간 3단계. 일정(Event)과 할 일(Task)을 명확히 분리 |
| ② | 자연어 빠른 입력 + Inbox | "기록할 땐 고민하지 않고, 정리할 때 계획한다" |
| ③ | 수동 이월 | 지난 미완료 할 일을 자동 이동·삭제하지 않고, 사용자가 직접 옮김 |
| ④ | Daily Review + 습관 | 한 줄 회고·완료율·연속 달성일로 생활 기록까지 확장 |
| ⑤ | 오프라인 우선 동기화 | 네트워크 없이 모든 기능 사용, 복구 시 자동 동기화 (기술적 차별점) |

---

## 1. 기능 명세

### 1.1 화면 구성 (하단 내비게이션 5탭 + 전역 빠른 추가)

| 탭 | 역할 |
|---|---|
| **Today** (첫 화면) | 오늘의 일정·밀린 할 일·오늘 할 일·습관·메모, 진행률, Daily Review 진입 |
| **Calendar** | 월간 / 주간 / 일간 타임라인 |
| **Tasks** | 전체 할 일. Inbox / 오늘 / 예정 / 밀림 / 완료 |
| **Habits** | 습관 목록, 오늘 체크, 연속 달성일 |
| **Notes** | 메모장 (체크리스트, 핀, 날짜 연결, 검색) |
| (FAB) **빠른 추가** | 모든 탭 하단 `+`. 자연어 인식 입력 |
| **설정** | Today 상단 톱니바퀴 아이콘으로 진입 (§1.11) |

화면 이동 원칙: 추가·수정은 Bottom Sheet, 완료 체크 등 단순 동작은 현재 화면에서 즉시, 상세는 별도 화면. 메뉴 깊이 최대 2단계.

### 1.2 Today

- 상단: 날짜·요일, 오늘 진행률(완료/전체 할 일), 설정 아이콘
- 섹션 순서: **일정** → **밀린 할 일** → **오늘 할 일** → **습관** → **메모**
  - 일정: 시간순. 기기 캘린더 일정도 함께 표시(설정에서 켠 경우, §1.10)
  - 밀린 할 일: 날짜가 지난 미완료 할 일(반복 할 일 제외). 항목별 `오늘로` / `날짜 변경` / `완료`. 섹션 접기 가능
  - 오늘 할 일: 시간 지정 항목은 시간순 상단, 시간 미지정은 사용자가 정한 순서(길게 눌러 변경) → 없으면 우선순위순
  - 습관: 오늘 체크할 습관 목록, 탭 한 번으로 체크
  - 메모: 오늘 날짜에 연결된 메모 최대 3개
- 하단(또는 저녁 시간대 강조): `오늘 정리하기` → Daily Review

### 1.3 빠른 추가 + 자연어 인식

- 모든 탭의 하단 `+` → 입력창 Bottom Sheet(키보드 자동 표시)
- 입력하는 동안 인식 결과를 **칩으로 미리 보여줌** (예: `📅 12/2` `⏰ 15:00`). 칩을 눌러 수정·제거 가능, 인식된 단어는 제목에서 빠짐
- 저장: 날짜가 있으면 그 날짜로, 없으면 **Inbox**
- 상세 옵션(날짜·시간·우선순위·반복·메모)은 펼쳐서 직접 지정 가능
- 인식 규칙 (규칙 기반, 외부 API 없음, `commonMain`에서 구현):

| 종류 | 인식 표현 예 |
|---|---|
| 날짜 | 오늘, 내일, 모레, 글피, `N일 후`, `이번주/다음주 X요일`, `X요일`(다가오는 날), `M월 D일`, `M/D` |
| 시간 | `N시`, `N시 M분`, `N시 반`, `오전/오후/아침/저녁/밤 N시`, `14:30` |
| 시간 범위 | `3시~5시`, `3시부터 5시까지` |
| 반복 | 매일, 매주 (X요일), 매월 (N일), `N일마다` |
| 우선순위 | 문장 끝 `!` → 높음 |

- 애매한 시간 해석: 오전/오후 표기 없는 `1시~6시`는 오후, `7시~11시`는 오전으로 해석하되 칩에 표시해 사용자가 바로 고칠 수 있게 한다
- "일정"으로 저장하려면 입력창의 `할 일 / 일정` 토글 사용 (기본: 할 일)

### 1.4 Tasks (할 일)

**입력 필드**

| 필드 | 필수 | 비고 |
|---|---|---|
| title | ✅ | 이것만으로 저장 가능 |
| dueDate | | 없으면 Inbox |
| startTime / endTime | | dueDate가 있을 때만 |
| priority | | HIGH / MEDIUM(기본) / LOW |
| memo | | 할 일에 붙는 짧은 설명 |
| recurrence | | §1.6 |

카테고리·태그·하위 할 일은 넣지 않는다 (D15).

**날짜·시간 정책 (핵심)**

| 유형 | 예 | 표시 위치 |
|---|---|---|
| 날짜 없음 | 책 읽기 | Tasks › Inbox |
| 날짜만 | 12/5 SQLD 공부 | 해당 날짜 할 일 목록, 캘린더 개수 |
| 날짜+시간 | 12/5 14:00 운동 | 해당 날짜 + 주간·일간 타임라인 블록 |

- 지난 미완료 할 일은 **원래 날짜에 그대로 두고 "밀림" 표시**, Today의 밀린 할 일 섹션에 노출. 자동 이동·자동 완료 없음
- Inbox = 날짜가 없는 할 일. 날짜를 지정하면 Inbox에서 빠진다

**목록**: Inbox / 오늘 / 예정 / 밀림 / 완료 · 정렬: 날짜, 우선순위, 직접 정렬(길게 눌러 드래그)

**제스처·삭제**
- 오른쪽 스와이프 → 완료 (다시 스와이프하면 완료 취소)
- 길게 눌러 드래그 → 같은 목록 안에서 순서 변경 (`sortOrder` 저장)
- 삭제는 상세/메뉴에서. **즉시 삭제 + 하단 "실행 취소" 스낵바(약 4초)**. 내부적으로는 soft delete(동기화용)

### 1.5 Events (일정)

- 특정 시각에 발생하는 약속 (병원, 회의, 수업)
- eventDate + startTime **필수**, endTime 선택, memo 선택, 반복 가능. 완료 체크 없음
- Today·Calendar에서 할 일과 함께 표시. 별도 탭 없음

### 1.6 반복

- 대상: 할 일, 일정
- 종류: **매일 / 매주(시작일과 같은 요일) / 매월(시작일과 같은 날짜) / N일마다**
- 반복 항목은 시작 날짜(dueDate/eventDate)가 필수
- 매월 31일처럼 없는 날짜는 그 달의 마지막 날로 처리
- 반복 할 일은 **날짜별로 완료 여부를 따로 기록**. 놓친 회차는 "밀림"으로 쌓지 않는다
- 수정·삭제는 MVP에서 "전체 반복"에만 적용. "이번 회차만" 수정·건너뛰기는 추후 (D19)

### 1.7 Calendar

- 상단: 연·월, 이전/다음, `오늘` 버튼, 보기 전환 `월 / 주 / 일`
- 한 주는 **일요일부터** 시작
- **월간**: 날짜 칸에 그날 항목 **개수** 숫자 표시(할 일+일정). 오늘·선택 날짜를 뚜렷하게 구분. 날짜를 누르면 아래에 그날 상세(일정 → 할 일 → 메모 → Daily Review)
- **주간**: 7일 시간축. 시간 있는 할 일·일정은 블록, 시간 없는 할 일은 상단 "종일" 영역
- **일간 타임라인**: 하루 시간축. 블록을 **드래그해서 시간 변경**, 블록 아래쪽 끝을 드래그해서 길이(종료 시간) 변경
- 한국 공휴일 표시는 넣지 않음(선택 안 함)

### 1.8 Habits (습관 트래커)

- 습관: 이름, 순서, (보관하기)
- 매일 체크 방식: 오늘 했으면 탭 한 번으로 체크
- **연속 달성일(streak)** 표시: 오늘 또는 어제까지 이어진 연속 체크 일수
- Today의 습관 섹션과 Habits 탭에서 같은 데이터 사용
- 요일 지정·주 N회 목표는 넣지 않음 (D18)

### 1.9 Notes (메모장)

- 제목 + 본문(텍스트)
- **체크리스트**: 메모 안에 체크 가능한 줄
- **상단 고정(핀)**: 고정 메모는 목록 맨 위
- **날짜 연결**: 메모를 특정 날짜에 붙이면 Today·Calendar 그날 상세에 표시
- **검색**: 제목·본문
- **메모 → 할 일 변환**: 체크리스트 줄(또는 본문 한 줄)을 길게 눌러 할 일로 등록. 원본 메모는 그대로 둔다
- 제외: 이미지, 파일 첨부, 서식(굵게 등), 폴더, 태그

### 1.10 Daily Review + 통계

- Today의 `오늘 정리하기` 또는 Calendar 날짜 상세에서 진입
- 화면 구성:
  1. 오늘 완료 / 미완료 목록 (자동)
  2. 미완료 항목 일괄 `내일로 옮기기`
  3. **자유롭게 한 줄 회고** 입력 → 그 날짜에 저장
  4. **주간·월간 완료율**: 이번 주(일~토)·이번 달 완료율과 지난 기간 대비 비교
- 완료율 = 해당 기간에 날짜가 지정된 할 일(반복 회차 포함) 중 완료 비율. Inbox·일정·기기 캘린더 일정은 제외

### 1.11 알림, 위젯, 기기 캘린더, 설정

- **알림**: 아침 "오늘 요약" 하루 1회만 (기본 08:00, 설정에서 시간 변경·끄기). 내용: 오늘 일정 수, 할 일 수, 밀린 할 일 수
- **홈 화면 위젯** (Android 먼저, iOS는 Mac 확보 후):
  1. 오늘 할 일 목록 (체크 가능)
  2. 빠른 추가 버튼 (누르면 입력창 바로 열림)
  3. 월간 달력 (날짜별 개수)
- **기기 캘린더 불러오기**: 휴대폰 기본 캘린더의 일정을 **읽기 전용**으로 Today·Calendar에 표시. DAYTRACE DB·서버에는 저장하지 않음. 권한은 설정에서 켤 때 요청. 다른 색·아이콘으로 구분
- **설정**: 테마(라이트/다크 직접 선택, 기본 라이트), 아침 요약 알림 on/off·시간, 기기 캘린더 표시 on/off, 계정(구글) 로그아웃

---

## 2. 디자인 가이드

- 원칙: *Simple, but not simplistic · Minimal, not empty · Readable and functional*
- 색: 배경 웜화이트, 본문 짙은 회색, 보조 중간 회색, **포인트 저채도 세이지 그린**, 구분선 밝은 회색. 색은 상태 구분(완료, 밀림, 우선순위, 일정/할 일, 기기 캘린더)에만 사용
- **라이트·다크 두 테마** 모두 설계 (설정에서 직접 선택)
- 카드·테두리 최소화, 글자 크기/굵기로 위계 표현, 충분한 여백, 터치 영역 48dp 이상
- 빠른 입력: 입력창 + 인식 결과 칩 미리보기
- 산출물: `docs/DESIGN_SYSTEM.md` 에 디자인 토큰 + 화면별 스펙, 코드에서는 `ui/theme/` 하나로 관리

---

## 3. 기술 아키텍처

### 3.1 저장소 구조 (모노레포)

```text
daytrace/
├── CLAUDE.md                 # AI 작업 흐름·테스트 규칙 + 문서 지도
├── PLAN.md                   # 본 계획서
├── README.md
├── .claude/agents/           # 에이전트 팀 정의
├── docs/
│   ├── ARCHITECTURE.md       # 구조, 동기화 프로토콜(§5), 기술 결정 기록(§6)
│   ├── CODING_CONVENTIONS.md
│   ├── GIT_CONVENTIONS.md
│   ├── API_SPEC.md           # API 계약 (모바일·서버 공동)
│   ├── DB_SCHEMA.md
│   └── DESIGN_SYSTEM.md      # 디자인 토큰·화면 스펙
├── frontend/                 # KMP + CMP
│   ├── composeApp/src/
│   │   ├── commonMain/       # 공통 UI·ViewModel·도메인·데이터·자연어 파서
│   │   ├── androidMain/      # 알림, 위젯(Glance), 기기 캘린더, 구글 로그인
│   │   └── iosMain/          # iOS 전용
│   └── iosApp/               # Xcode 프로젝트 (Mac 필요, iOS 위젯은 Swift)
├── backend/                  # Spring Boot (Gradle, Java 21)
├── docker-compose.yml        # 로컬: postgres + backend
├── infra/terraform/          # AWS 인프라 코드 (§3.7)
│   ├── bootstrap/            # Terraform 상태 저장용 S3 (최초 1회)
│   ├── modules/              # network, database, ecr, ecs-service, edge(ALB·ACM·Route 53), monitoring, github-oidc
│   └── envs/prod/            # 실제 환경 조합 + 변수
└── .github/workflows/        # CI/CD (앱 빌드, 서버 테스트·배포, terraform plan)
```

### 3.2 모바일 (frontend/)

| 구분 | 기술 | 비고 |
|---|---|---|
| 언어/UI | Kotlin, Compose Multiplatform, Material 3 | |
| 아키텍처 | MVVM + Repository, 단방향 데이터 흐름(UiState) | |
| 비동기 | Coroutines / Flow | |
| 로컬 DB | **Room (KMP)** — 대안 SQLDelight | D-001에서 확정 |
| DI | **Koin** | Hilt는 KMP 공통 코드 불가 |
| 네트워크 | Ktor Client + kotlinx.serialization | |
| 날짜 | kotlinx-datetime | java.time은 commonMain 불가 |
| 설정 | DataStore (KMP) | 테마, 알림 시간 등 |
| 내비게이션 | Navigation Compose (Multiplatform) | |
| Android 전용 | WorkManager(아침 알림·동기화), Jetpack Glance(위젯), CalendarContract(기기 캘린더), Credential Manager(구글 로그인) | `androidMain` |

**레이어**: `ui/(screen별)` → `ViewModel` → `domain/(UseCase는 필요할 때만)` → `data/repository` → `data/local`(Room) + `data/remote`(Ktor)
UI는 항상 **로컬 DB만 구독**하고, 서버 통신은 동기화 계층이 담당한다 (오프라인 우선).
자연어 파서, 반복 회차 계산, streak·완료율 계산은 순수 Kotlin(`domain/`)으로 두고 단위 테스트를 촘촘히 작성한다.

### 3.3 서버 (backend/)

| 구분 | 기술 |
|---|---|
| 언어/프레임워크 | Java 21, Spring Boot 3.x |
| 인증 | **구글 ID 토큰 검증** → 자체 JWT 발급 (access 짧게 / refresh 저장·회전) |
| 데이터 | Spring Data JPA, PostgreSQL 16, Flyway |
| 검증·문서 | Bean Validation, springdoc-openapi (Swagger UI) |
| 테스트 | JUnit 5, MockMvc, **Testcontainers(PostgreSQL)** |
| 캐시 | Redis — **필요가 생길 때만** 도입. 도입 시 결정 기록 작성 |

패키지: 기능별(`auth`, `task`, `event`, `note`, `habit`, `review`, `sync`) + `common`(예외, 응답 포맷, 보안 설정)

### 3.4 데이터 모델

모든 동기화 대상 엔티티 공통 필드:
`id(UUID, 클라이언트 생성)`, `userId`, `createdAt`, `updatedAt`, `deletedAt(soft delete)`, `version(Long, 서버 증가)`

| 엔티티 | 고유 필드 |
|---|---|
| Task | title, memo?, dueDate?, startTime?, endTime?, priority, sortOrder, completedAt?, recurrenceType, recurrenceInterval? |
| TaskCompletion | taskId, occurrenceDate, completedAt — 반복 할 일의 회차별 완료 |
| Event | title, memo?, eventDate, startTime, endTime?, recurrenceType, recurrenceInterval? |
| Note | title, content, linkedDate?, pinned |
| NoteChecklistItem | noteId, text, checked, sortOrder |
| Habit | name, sortOrder, archivedAt? |
| HabitCheck | habitId, checkDate |
| DailyReview | reviewDate(유니크 per user), content |

- 날짜 미지정은 `dueDate = null`, 시간 미지정은 `startTime = null` 로만 표현 (센티널 값 금지)
- 반복: `recurrenceType = NONE | DAILY | WEEKLY | MONTHLY | EVERY_N_DAYS`, `recurrenceInterval`은 EVERY_N_DAYS일 때만
- 비반복 할 일 완료 = `completedAt != null`, 반복 할 일 완료 = 해당 날짜의 TaskCompletion 존재
- 시간대: 날짜/시간은 **사용자 로컬 LocalDate/LocalTime**, 타임스탬프는 UTC Instant
- 상세 컬럼은 `docs/DB_SCHEMA.md`

### 3.5 동기화 설계 (요약 — 상세는 `docs/ARCHITECTURE.md §5`)

- 로컬 변경 시 `pendingSync = true` → 네트워크 가능 시 일괄 push
- `POST /api/v1/sync/push`, `GET /api/v1/sync/pull?since={cursor}`
- 충돌: **Last-Write-Wins(updatedAt)**, 삭제는 tombstone(deletedAt)
- 트리거: 앱 포그라운드, 로컬 변경 후 디바운스, 수동 새로고침, WorkManager 주기 작업
- 첫 로그인 시 로그인 전에 만든 로컬 데이터를 계정으로 업로드

### 3.6 REST API 개요 (`/api/v1`, 상세는 `docs/API_SPEC.md`)

| 리소스 | 엔드포인트 |
|---|---|
| Auth | `POST /auth/google`, `POST /auth/refresh`, `POST /auth/logout`, `DELETE /auth/me` |
| Task | `GET/POST /tasks`, `GET/PATCH/DELETE /tasks/{id}`, `PUT/DELETE /tasks/{id}/completions/{date}`, `PUT /tasks/order` |
| Event | `GET/POST /events`, `GET/PATCH/DELETE /events/{id}` |
| Note | `GET/POST /notes`, `GET/PATCH/DELETE /notes/{id}` |
| Habit | `GET/POST /habits`, `PATCH/DELETE /habits/{id}`, `PUT/DELETE /habits/{id}/checks/{date}` |
| Review | `GET/PUT /reviews/{date}`, `GET /stats/completion?period=week|month&date=` |
| Sync | `POST /sync/push`, `GET /sync/pull` |

에러 응답은 RFC 7807 `ProblemDetail` 형식으로 통일.

### 3.7 AWS 인프라 설계 (D31, D32)

> 목표: AWS SAA 범위(보안·복원력·성능·비용 최적화)를 실제 구성으로 설명할 수 있게, **모든 리소스를 Terraform 코드로** 만든다.
> 로컬 개발은 계속 Docker Compose. AWS는 Phase 6에서 붙인다.

```text
사용자 폰 ──HTTPS──▶ Route 53 (api.<도메인>)
                        │
                        ▼
              ALB (퍼블릭 서브넷, ACM 인증서, HTTP→HTTPS)
                        │  보안 그룹: ALB → 앱 포트만 허용
                        ▼
              ECS Fargate 서비스 (Spring Boot 컨테이너, ARM64)
                        │  보안 그룹: ECS → 5432만 허용
                        ▼
              RDS PostgreSQL 16 (프라이빗 서브넷, 암호화, 자동 백업)

  ECR(이미지) · CloudWatch(로그·알람 → 이메일) · SSM Parameter Store/Secrets Manager(비밀값)
  GitHub Actions ──OIDC(키 없이 IAM 역할)──▶ ECR 푸시 · ECS 배포 · terraform plan
```

| 영역 | 구성 | 이유 / SAA 연결 |
|---|---|---|
| 리전·가용 영역 | 서울(ap-northeast-2), AZ 2개 | 사용자와 가까움. ALB·RDS 서브넷 그룹이 AZ 2개를 요구 |
| 네트워크 | VPC 1개, 퍼블릭 서브넷 2(ALB·ECS), 프라이빗 서브넷 2(RDS). **NAT 게이트웨이 없음** | NAT는 월 고정비가 큼. ECS 태스크는 퍼블릭 서브넷에 두되 보안 그룹으로 ALB에서 오는 트래픽만 허용 (D32, 운영 서비스라면 프라이빗 + NAT로 바꿀 지점으로 문서화) |
| 컴퓨팅 | ECS Fargate, 태스크 1개(0.25 vCPU / 0.5 GB), ARM64(Graviton) | 서버 관리 없음. ARM이 같은 성능에 더 저렴. 배포 실패 시 자동 롤백(circuit breaker) |
| 데이터베이스 | RDS PostgreSQL 16, db.t4g.micro, 단일 AZ, 저장 암호화, 자동 백업 7일, 퍼블릭 접근 차단 | 비용 때문에 Multi-AZ는 안 함 — 복원력은 백업·복원 절차로 보완하고 결정 기록에 남김 |
| 진입점 | ALB + ACM 인증서 + Route 53 | HTTPS 종료, 헬스 체크(Actuator) |
| 이미지 | ECR, 태그 = git 커밋 SHA, 오래된 이미지 자동 정리(lifecycle) | `latest` 태그 금지, 어떤 커밋이 떠 있는지 추적 |
| 비밀값 | DB 비밀번호는 RDS가 관리하는 Secrets Manager 비밀, 나머지(JWT 키, 구글 클라이언트 ID)는 SSM Parameter Store SecureString | 코드·이미지에 비밀값 없음. Parameter Store는 표준 등급 무료 |
| 권한 | GitHub Actions는 OIDC로 배포 전용 IAM 역할 사용(장기 키 없음), ECS 실행 역할·태스크 역할 분리, 최소 권한 | 보안 영역 핵심 |
| 모니터링 | CloudWatch Logs(보관 14일), 알람: ALB 5xx, ECS CPU·메모리, RDS CPU·남은 저장 공간 → SNS 이메일 | 장애를 먼저 알아채기 |
| 비용 관리 | **AWS Budgets 월 예산 알림(50/80/100%)**, 모든 리소스에 `Project=daytrace` 태그, 데모·면접 기간 외에는 내려 둠(`terraform destroy` 후 재생성 가능) | 비용 최적화 영역. 상시 운영 시 월 비용은 Pricing Calculator로 산정해 결정 기록에 남김 |
| IaC | Terraform 1.10+, 상태는 S3(버전 관리·암호화, 네이티브 잠금), 모듈 단위 | 같은 인프라를 언제든 다시 만들 수 있음 |
| 배포 파이프라인 | `develop`/`main` 머지 → 이미지 빌드(ARM64) → ECR 푸시 → ECS 새 태스크 정의로 롤링 배포. `infra/` 변경 PR에는 `terraform plan` 결과 첨부, `apply`는 수동 승인 | 인프라 변경도 리뷰를 거침 |

**사용자가 직접 해야 하는 것**: AWS 계정 생성과 결제 수단 등록, 루트 계정 MFA, 도메인 구입, 첫 `terraform apply` 승인. 에이전트는 계정·결제·리소스 생성을 대신하지 않는다.

---

## 4. 개발 로드맵

> 원칙: **앱을 먼저 "매일 쓸 수 있는 상태"로 만들고**, 그 다음 서버·인프라를 붙인다.
> 각 Phase 끝에는 반드시 빌드 + 테스트 + 에뮬레이터 실사용 확인.

| Phase | 목표 | 주요 작업 | 완료 기준 (DoD) | 담당 |
|---|---|---|---|---|
| **0. 준비** | 결정 확정 | D-001(로컬 DB), 디자인 토큰(라이트/다크), 화면 스펙 초안 | 문서 존재 | pm, design |
| **1. 기반** | KMP 뼈대 | 프로젝트 생성, 패키지 구조, Koin, 테마(라이트/다크), 하단 5탭 빈 화면, Room 설정 | 에뮬레이터에서 5탭 이동·테마 전환 | mobile |
| **2. 로컬 MVP** | 혼자 매일 쓰기 | 2-1 할 일(Task) ✅ · 2-2 일정(Event) + Today 화면 ✅ · 2-3 메모(Note: 체크리스트·고정·날짜 연결·검색, D29) ✅ · 2-4 모든 탭 공통 빠른 추가(+) (D27, D33) ✅ | 서버 없이 1주일 실사용 | mobile, design, qa |
| **3. 핵심 기능 완성** | 플래너다운 사용성 | 3-1 반복 (D34) · 3-2 Calendar 월/주/일 + 드래그 · 3-3 Habits·streak · 3-4 자연어 빠른 추가 · 3-5 메모 → 할 일 변환 | 스펙 일치, 파서·반복 단위 테스트 통과 | mobile, design, qa |
| **4. 서버** | 백엔드 구축 | Spring Boot, Flyway 스키마, CRUD API, 구글 로그인 + JWT, Swagger, Testcontainers, docker-compose | `docker compose up` 로컬 기동, 통합 테스트 통과 | backend, devops, qa |
| **5. 연동·동기화** | 오프라인 우선 | 구글 로그인 화면, Ktor 연동, push/pull 동기화, Daily Review + 완료율 | 비행기 모드 작성 → 복구 시 서버 반영 | mobile, backend, qa |
| **6. AWS 인프라·배포** (§3.7) | 운영 | **6-1 기반**: Terraform 상태 저장소, VPC, GitHub OIDC 역할, ECR, Budgets · **6-2 서비스**: RDS, ECS Fargate, ALB·ACM·Route 53, 비밀값 · **6-3 운영**: 배포 파이프라인, CloudWatch 알람, 비용 점검, 장애 대응 문서(`docs/RUNBOOK.md`) | 실제 폰 앱이 `https://api.<도메인>`과 동기화, `terraform plan` 변경 없음, `destroy` 후 `apply`로 재현 가능 | devops, backend |
| **7. Android 부가 기능** | 생활 밀착 | 아침 요약 알림, 위젯 3종(Glance), 기기 캘린더 읽기 | 실기기에서 각 기능 확인 | mobile, qa |
| **8. iOS·확장** | 확장 | iOS 빌드·위젯(Mac), 반복 "이번 회차만" 수정, 기타 | 항목별 DoD | 전원 |

---

## 5. 에이전트 팀 운영

`.claude/agents/` 에 6명의 전문 에이전트를 정의했다. 메인 Claude 세션이 **오케스트레이터** 역할을 하며 아래 규칙으로 위임한다.

| 에이전트 | 역할 | 담당 영역(쓰기 권한) |
|---|---|---|
| `daytrace-pm` | 기획·범위·우선순위·결정 로그 | `PLAN.md`, `docs/ARCHITECTURE.md §6` |
| `daytrace-design` | 디자인 시스템·화면 스펙·UX 검수 | `docs/DESIGN_SYSTEM.md`, `frontend/**/ui/theme/` |
| `daytrace-mobile` | KMP/CMP 앱 구현 | `frontend/` |
| `daytrace-backend` | Spring Boot API·DB·인증·동기화 서버 | `backend/`, `docs/API_SPEC.md`, `docs/DB_SCHEMA.md` |
| `daytrace-devops` | Docker·CI/CD·AWS 인프라(Terraform)·비용·모니터링 | `infra/`, `.github/`, `docker-compose.yml` |
| `daytrace-qa` | 테스트 전략·코드 리뷰·실사용 검증 | 각 모듈 `test/` (+ 리뷰 리포트) |

**공동 계약 문서**: `docs/ARCHITECTURE.md §5`, `docs/API_SPEC.md`, `docs/DB_SCHEMA.md` 는 mobile·backend가 함께 따르며, 변경은 backend가 초안 → mobile 확인 → pm 기록 순서.

**협업 규칙**
1. 한 작업 = 한 에이전트가 원칙. 여러 영역에 걸치면 오케스트레이터가 쪼개서 순서대로 위임
2. 같은 파일을 두 에이전트가 동시에 수정하지 않는다
3. 구현 에이전트는 작업 후 반드시 빌드·테스트 결과를 보고한다
4. MVP 범위 변경, 기술 스택 변경, DB 스키마 파괴적 변경은 **사용자 승인 후** 진행 (pm이 결정 로그에 기록)
5. Phase 종료 시 `daytrace-qa` 리뷰를 거친다

---

## 6. 명령 시퀀스 (그대로 복사해서 사용)

**Phase 0**
```
PLAN.md v0.3을 읽고 §10 결정 로그를 확인해줘.
daytrace-pm으로 D-001(KMP 로컬 DB: Room vs SQLDelight)을 docs/ARCHITECTURE.md §6에 작성하고,
daytrace-design으로 docs/DESIGN_SYSTEM.md의 라이트/다크 토큰과 5개 탭 화면 스펙 초안을 채워줘.
```

**Phase 1**
```
daytrace-mobile로 PLAN.md §3.1·§3.2 기준 KMP + Compose Multiplatform 프로젝트를 frontend/에 생성해줘.
Koin, Room(KMP), 라이트/다크 테마(DESIGN_SYSTEM.md 반영), 하단 내비게이션 5탭(빈 화면)까지.
Android 빌드 성공과 에뮬레이터 실행까지 확인하고 보고해.
```

**Phase 2**
```
daytrace-mobile로 PLAN.md §1.2, §1.4, §1.5, §1.9(기본 CRUD만), §3.4 기준 로컬 기능을 구현해줘.
순서: Task(날짜/시간 정책, Inbox, 밀린 할 일 이월, 스와이프 완료, 순서 변경, 삭제 실행 취소) → Event → Note → Today 화면 → 빠른 추가(+, 자연어 제외).
각 단계마다 Repository 단위 테스트를 작성하고, 끝나면 daytrace-qa로 리뷰해줘.
```

**Phase 3**
```
daytrace-mobile로 PLAN.md §1.3(자연어 인식), §1.6(반복), §1.7(Calendar 월/주/일 + 드래그), §1.8(Habits), §1.9(Notes 나머지)를 구현해줘.
자연어 파서·반복 회차 계산·streak 계산은 domain/에 순수 Kotlin으로 두고 표의 예시를 전부 테스트 케이스로 만들 것.
daytrace-design으로 스펙 대비 검수, daytrace-qa로 리뷰해줘.
```

**Phase 4**
```
daytrace-backend로 backend/에 Spring Boot(Java 21) 프로젝트를 만들고 PLAN.md §3.3~§3.6, docs/DB_SCHEMA.md, docs/API_SPEC.md를 구현해줘.
Flyway 스키마 → CRUD API → 구글 ID 토큰 검증 + JWT → Swagger 순서. 테스트는 Testcontainers.
daytrace-devops로 docker-compose.yml(postgres + backend)을 만들어 로컬 기동까지 확인해줘.
구글 OAuth 클라이언트 ID 발급은 내가 직접 할 테니 필요한 설정값만 알려줘.
```

**Phase 5**
```
daytrace-backend로 docs/ARCHITECTURE.md §5를 확정하고 /sync API를 만들고,
daytrace-mobile로 구글 로그인 화면, Ktor 연동, 오프라인 우선 동기화, Daily Review + 완료율(§1.10)을 구현해줘.
daytrace-qa로 "비행기 모드에서 작성 → 복구 후 동기화"와 충돌 시나리오를 테스트해줘.
```

**Phase 6-1 (AWS 기반)**
```
daytrace-devops로 PLAN.md §3.7 기준 infra/terraform을 만들어줘. 이번엔 bootstrap(상태 저장 S3),
network(VPC·서브넷·보안 그룹), github-oidc(배포 역할), ecr, Budgets 알림까지.
terraform fmt·validate·plan 결과만 보여주고 apply는 내가 승인한 뒤에 해. 예상 월 비용도 같이 정리해줘.
```

**Phase 6-2 (서비스)**
```
daytrace-devops로 database(RDS), ecs-service(Fargate), edge(ALB·ACM·Route 53) 모듈과 비밀값 연결을 만들고,
daytrace-backend로 운영 설정(환경변수·Actuator 헬스 체크·로그 형식)을 맞춰줘. plan 확인 후 내가 apply를 승인할게.
```

**Phase 6-3 (운영)**
```
daytrace-devops로 GitHub Actions 배포 파이프라인(ARM64 이미지 → ECR → ECS 롤링 배포, infra PR에 terraform plan),
CloudWatch 알람, docs/RUNBOOK.md(배포·롤백·DB 복원·비용 내리기/올리기 절차)를 만들어줘.
```

**Phase 7**
```
daytrace-mobile로 PLAN.md §1.11의 아침 요약 알림(WorkManager), 위젯 3종(Glance), 기기 캘린더 읽기 전용 표시를 androidMain에 구현해줘.
권한 요청 흐름과 권한 거부 시 동작까지 포함하고, 실기기 확인 방법을 정리해줘.
```

---

## 7. 범위 요약

| 기능 | 시점 |
|---|---|
| Today / Tasks / Notes(체크리스트·고정·날짜 연결·검색), Inbox, 밀린 할 일·이월, 우선순위, 할 일 메모 | Phase 2 (MVP) |
| 스와이프 완료, 순서 변경, 삭제 실행 취소, 빠른 추가(+) | Phase 2 (MVP) |
| 자연어 인식, 반복, Calendar 월/주/일 + 드래그, Habits, 메모 → 할 일 변환 | Phase 3 |
| 라이트/다크 테마 | Phase 1 |
| 구글 로그인, 서버 동기화(=백업), Daily Review + 완료율 | Phase 4~5 |
| 아침 요약 알림, 위젯 3종, 기기 캘린더 읽기 | Phase 7 |
| iOS 빌드·위젯, 반복 회차별 수정 | Phase 8 |
| **넣지 않음**: 카테고리, 태그, 하위 할 일, 공휴일, 구글 캘린더 연동, 이메일 로그인, 파일 내보내기, 앱 잠금, 글자 크기 설정, 이미지·첨부, 협업 | — |

> MVP의 핵심은 기능 개수가 아니라 **매일 쓸 수 있는 완성도**다.

---

## 8. 개발 준수 사항 (모든 에이전트 공통)

1. 작업 전 기존 구조와 `CLAUDE.md`, 본 계획서를 먼저 확인한다
2. 불필요한 라이브러리·과도한 추상화 금지 (UseCase도 로직이 있을 때만)
3. UI와 비즈니스 로직 분리, UI는 로컬 DB만 구독
4. 하드코딩된 가짜 데이터로 "완성된 것처럼" 만들지 않는다
5. 빈 데이터·예외·네트워크 오류·권한 거부 상태를 항상 처리한다
6. 구현 후 빌드·테스트 수행, 결과를 그대로 보고한다 (실패 숨기지 않기)
7. 기존 기능 수정 시 다른 화면 영향 확인
8. 기술적 선택이 필요하면 선택지·장단점·추천을 제시하고 결정은 사용자에게
9. 비밀값(키, DB 비밀번호, OAuth 클라이언트 시크릿)은 커밋 금지 — `.env.example`만 커밋
10. 코딩·Git 규칙은 `docs/CODING_CONVENTIONS.md`, `docs/GIT_CONVENTIONS.md`를 따른다 (요청 없이 자동 커밋 금지)
11. AWS: `terraform apply`·`destroy`, 리소스 생성·삭제, 유료 서비스 사용은 **사용자 승인 후에만**. 콘솔에서 손으로 만든 리소스는 두지 않는다(전부 Terraform)

---

## 9. 포트폴리오 관점 체크리스트

- [ ] README: 문제 정의 → 차별점 → 아키텍처 다이어그램 → 기술 선택 이유 → 데모 GIF
- [ ] 결정 기록으로 "왜 이 기술인가" 설명 (KMP vs Flutter, Room vs SQLDelight, LWW 동기화, Redis 보류, 구글 로그인만 쓰는 이유)
- [ ] 자연어 파서·반복 계산 테스트 케이스 목록 (설계 역량 어필)
- [ ] 테스트 커버리지 리포트 (서버 Jacoco)
- [ ] Swagger 공개 링크, CI 배지
- [ ] 동기화 충돌 해결 과정 트러블슈팅 문서
- [ ] **인프라 (인프라 직무 지원 시 핵심)**: AWS 아키텍처 다이어그램, Terraform 코드 구조 설명, 인프라 결정 기록(NAT 생략·단일 AZ·Fargate 선택 이유와 운영 서비스라면 바꿀 점), 월 비용 산정과 Budgets 알림, 배포·롤백·DB 복원을 실제로 해 본 기록(`docs/RUNBOOK.md`)
- [ ] AWS SAA 자격증과 프로젝트 구성 연결해 설명 (보안·복원력·성능·비용 최적화 각각 한 가지 사례)

---

## 10. 결정 로그

| # | 항목 | 결정 | 상태 |
|---|---|---|---|
| D1 | 크로스플랫폼 방식 | KMP + Compose Multiplatform (UI까지 공유) | ✅ |
| D2 | 백엔드 언어 | Java 21 + Spring Boot | ✅ |
| D3 | 데이터 전략 | 오프라인 우선 + 자동 동기화, 백업은 서버 동기화로 대신 | ✅ |
| D4 | iOS 환경 | Windows에서 Android 먼저, iOS 빌드는 Mac 확보 후 | ✅ |
| D5 | 지난 미완료 할 일 | 원래 날짜 + Today "밀림" 표시, 수동 이월 | ✅ 2026-12-01 |
| D6 | 할 일 시간 | 선택 사항, 지정 시 주간·일간 타임라인 블록 | ✅ |
| D7 | 첫 화면 | Today | ✅ 2026-12-01 |
| D8 | 메모장 기능 | 체크리스트, 핀, 날짜 연결, 검색, 할 일 변환 | ✅ 2026-12-01 |
| D9 | 웹 버전 | 모바일 집중, 웹은 추후 검토 | 🟡 기본값 |
| D10 | 로컬 DB | Room(KMP) 우선 검토 → D-001 | ⏳ Phase 0 |
| D11 | Redis | 필요 발생 시 도입 | ✅ |
| D12 | iOS 디자인 | Android와 동일한 UI 사용 | ⏳ 사용자 확인 필요 |
| D13 | 기능 영역 | Today, Calendar, Tasks, Habits, Notes 5탭 + Inbox, Daily Review | ✅ 2026-12-01 |
| D14 | 빠른 추가 | 하단 `+` + 규칙 기반 한국어 자연어 인식 | ✅ 2026-12-01 |
| D15 | 할 일 속성 | 날짜, 시간, 우선순위(3단계), 메모, 반복. **카테고리·태그·하위 할 일 없음** | ✅ 2026-12-01 |
| D16 | 반복 종류 | 매일, 매주, 매월, N일마다 (할 일·일정) | ✅ 2026-12-01 |
| D17 | 알림 | 아침 오늘 요약 1회만 | ✅ 2026-12-01 |
| D18 | 습관 트래커 | 매일 체크 + 연속 달성일 | ✅ 2026-12-01 |
| D19 | 반복 회차별 수정 | MVP는 전체 수정만, 회차별 수정·건너뛰기는 Phase 8 | 🟡 기본값 |
| D20 | 캘린더 | 월(개수 표시)·주·일 타임라인, 드래그로 시간 변경, 일요일 시작 | ✅ 2026-12-01 |
| D21 | Daily Review | 자유 한 줄 회고 + 주간·월간 완료율 | ✅ 2026-12-01 |
| D22 | 제스처·삭제 | 스와이프 완료, 길게 눌러 순서 변경, 즉시 삭제 + 실행 취소 | ✅ 2026-12-01 |
| D23 | 위젯 | 오늘 할 일, 빠른 추가, 월간 달력 | ✅ 2026-12-01 |
| D24 | 외부 연동 | 기기 캘린더 읽기 전용 표시만 (서버 저장 안 함) | ✅ 2026-12-01 |
| D25 | 로그인 | 구글 로그인만 | ✅ 2026-12-01 |
| D26 | 테마 | 라이트/다크 직접 선택 (기본 라이트) | ✅ 2026-12-01 |
| D27 | Phase 2 순서 | 일정은 별도 탭이 없어 Today 화면과 함께 구현 (2-2). 이후 2-3 메모, 2-4 공통 빠른 추가 | ✅ 2026-12-02 |
| D28 | 일정 시간 | 새 일정 시작 시간 기본값 = 다음 정각(최대 23:00). 자정을 넘기는 일정은 MVP에서 미지원 | 🟡 기본값 |
| D29 | 메모 범위 | 체크리스트·상단 고정·날짜 연결·검색을 Phase 2-3에 포함 (DB 변경 1회, 오늘 화면 메모 섹션에 날짜 연결 필요). 메모 → 할 일 변환만 Phase 3 | ✅ 2026-12-10 |
| D30 | 메모 저장 | 자동 저장(입력 멈춤 0.7초 후 + 화면 닫을 때). 저장 버튼 없음. 빈 새 메모는 저장 안 함, 기존 메모를 비우면 삭제 | ✅ 2026-12-10 |
| D31 | 인프라 | AWS 2단계 구성: Terraform + VPC + ECS Fargate + RDS + ALB/ACM/Route 53 + CloudWatch, GitHub Actions OIDC 배포. AWS SAA 준비·인프라 직무와 연결 (§3.7). 앱·서버 코드 계획은 그대로, Phase 6 범위만 확대 | ✅ 2026-12-11 |
| D33 | 빠른 추가 | 모든 탭 공통 `+` → 할 일/일정/메모 토글. 탭별 기본값(오늘: 할 일·오늘, 할 일: 선택 목록 따라 오늘/Inbox, 캘린더: 일정·오늘, 습관: 할 일·Inbox, 메모: 메모). 저장 후 닫힘(연속 입력 없음), "자세히"는 전체 입력창으로 이어서 편집(메모는 먼저 저장 후 편집 화면) | ✅ 2026-12-11 |
| D34 | 반복 표시 | Phase 3 순서: 반복 → 캘린더 → 습관 → 자연어 → 메모→할 일. 반복 할 일은 목록마다 회차 하나로 표시: 오늘 = 오늘 회차(날짜별 완료), 예정 = 다음 회차 1개, Inbox·밀림·완료에는 안 나옴. 편집은 시작 날짜 기준으로 반복 전체 수정 | ✅ 2026-12-11 |
| D35 | 디자인 다듬기 (리뷰 A·B) | 오늘 탭 = 시간표(일정+시간 있는 할 일, 왼쪽 시간 열) → 밀린 할 일 → 할 일(시간 없음) → 메모. 진행률은 날짜 줄 + 완료가 생기면 얇은 막대. 목록 날짜와 같은 날짜는 숨김. 탭 헤더 높이 통일, `+` 진한 세이지, 습관 탭 아이콘 = 불꽃, 할 일 칩에 미완료 개수(밀림은 빨간 계열), 메모 검색창 테두리 없는 둥근 바, 상태 표시줄 아이콘이 앱 테마를 따름 | ✅ 2026-12-11 |
| D36 | 타임라인 디자인 · 캘린더 배치 | 할 일·일정 줄이 왼쪽 공통 레일(44dp)을 써서 체크와 점이 모든 섹션에서 한 줄로 맞음. 체크는 둥근 모양, 시간표는 세로 선으로 이어짐, 일정은 옅은 세이지 카드 + 점. 시간은 제목 위(D35의 왼쪽 시간 열 대체). 캘린더는 A안: 월간 달력(약 절반) 아래에 고른 날짜 목록(오늘 탭과 같은 모양, 밀림 제외). 주·일 타임라인과 드래그는 3-2b | ✅ 2026-12-11 |
| D37 | 캘린더 주·일 보기 | 월/주/일 전환(헤더 아래), ‹ › 는 보기 단위로 이동. 주간 = 7열 + 종일 줄(하루 2개 + "+N") + 시간 칸(누르면 편집, 날짜 누르면 일간). 일간 = 시간 칸에서 길게 눌러 옮기기·아래 끝 끌어 끝 시간 바꾸기, 15분 단위, 손을 떼면 저장. 끝 시간 없는 항목은 1시간으로 그리되 옮겨도 끝 시간을 만들지 않음. 하루 끝은 23:59로 저장. 반복 항목은 반복 전체가 바뀜(D19). 드래그는 일간에서만 | ✅ 2026-12-11 |
| D32 | AWS 비용 원칙 | NAT 게이트웨이 없음(ECS는 퍼블릭 서브넷 + 보안 그룹), RDS 단일 AZ, Budgets 알림 필수, 평소엔 내려 두고 데모·면접 때 올림. Multi-AZ·Auto Scaling·WAF는 선택(3단계) | ✅ 2026-12-11 |
