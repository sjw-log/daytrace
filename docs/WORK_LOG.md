# Work Log

<!-- 작업 기록. 최신 항목이 맨 위. 작업을 시작하기 전에 최신 항목을 읽고, 끝나면 새 항목을 추가한다 (CLAUDE.md "Work Log") -->

## Entry Template

```markdown
## YYYY-MM-DD — <짧은 제목>
- **Phase**: <PLAN.md Phase 번호>
- **Summary**: <무엇을 왜 했는지 1~3줄>
- **Changed files**: <생성/수정한 파일>
- **Tests / Build**: <실행한 명령과 결과. 실행 못 한 것은 그렇다고 명시>
- **Decisions**: <내린 결정과 기록 위치, 없으면 "없음">
- **Remaining issues**: <남은 문제, 알려진 한계>
- **Next**: <다음에 할 일>
```

---

## 2026-12-11 — Phase 3-2b 캘린더 주·일 보기 + 드래그
- **Phase**: 3-2b (D37)
- **Summary**: 캘린더에 월/주/일 전환 추가. 주간 = 7열 시간 칸 + 종일 줄, 날짜 누르면 일간으로. 일간 = 시간 칸에서 블록을 길게 눌러 옮기고 아래 끝을 끌어 끝 시간 변경(15분 단위, 손을 떼면 저장). 겹치는 블록은 폭을 나눔. ‹ › 는 보기 단위(달/주/날)로 이동
- **Changed files**:
  - 신규: `domain/calendar/TimeBlocks.kt`(주 계산, 블록 배치, 옮기기/늘리기 계산), `ui/calendar/{HourGrid,WeekView,DayView}.kt`
  - 수정: `ui/calendar/{CalendarScreen,CalendarViewModel}.kt`, `domain/today/TodayOverview.kt`(`TimelineEntry.endTime`), `data/task/TaskRepository.kt`·`data/event/EventRepository.kt`(`setTimes`)
  - 테스트: `TimeBlocksTest`(신규 9개), `TaskRepositoryTest`·`EventRepositoryTest`·`CalendarViewModelTest` 보강
  - 문서: `PLAN.md` D37, `docs/DESIGN_SYSTEM.md`
- **Tests / Build**:
  - `testDebugUnitTest` → 131/131 통과, `assembleDebug` → 성공
  - 에뮬레이터 DB 테스트: SQL·DAO 변경 없어서 다시 돌리지 않음
  - 에뮬레이터 확인: 월/주/일 전환, 주간 7열·종일 줄·블록 위치, 일간 블록·끝 손잡이, 지금 시각 근처에서 열림
  - 드래그: 사용자 할 일(04:00, 끝 시간 없음)을 길게 눌러 05:00으로 옮겨 저장되는 것을 확인한 뒤 04:00으로 되돌림(끝 시간 없음 유지, 오늘 탭에서 04:00 확인). 수정 시각(updatedAt)만 바뀜
  - **확인 못 함**: 아래 끝 끌기는 사용자 데이터에 끝 시간을 새로 만들게 되어 기기에서 해 보지 않음(단위 테스트로만 확인). 다크 모드 캡처 안 함
  - 보안 점검: 새 SQL 없음, 저장은 기존 upsert만 사용. 비밀값·로그·의존성 변경 없음
- **Decisions**: D37 (`PLAN.md` §10)
- **Remaining issues**: 드래그 중 화면 끝에 닿아도 자동으로 스크롤되지 않음(한 화면 안에서만 옮길 수 있음). 주간에서는 드래그 안 됨(계획대로). 빈 시간 칸을 눌러 바로 추가하는 기능 없음
- **Next**: 3-3 습관 (사용자 확인 완료: "괜찮네")

## 2026-12-11 — 타임라인 디자인 + Phase 3-2a 캘린더 월간
- **Phase**: 3-2a (D36)
- **Summary**: 사용자 피드백("심플하기만 하고 체크박스 위치가 애매")에 따라 할 일·일정 줄을 공통 레일 위에 다시 그림: 둥근 체크, 시간표는 세로 선으로 연결, 일정은 옅은 세이지 카드 + 점, 시간은 제목 위. 캘린더 탭은 A안으로 구현: 일요일 시작 6주 달력(날짜별 할 일+일정 개수, 반복 회차 포함) + 아래에 고른 날짜 목록(오늘 탭과 같은 모양). ‹ 오늘 › 로 달 이동, `+`는 고른 날짜로 일정 추가, 삭제 실행 취소·메모 삭제 실행 취소 지원
- **Changed files**:
  - 신규: `domain/calendar/MonthGrid.kt`, `ui/calendar/CalendarViewModel.kt`, `ui/components/{Timeline,DayTimeline}.kt`, `ui/DeletedItem.kt`(Today의 TodayEvent를 공용으로 바꿈)
  - 수정: `ui/calendar/CalendarScreen.kt`(자리표시 → 실제 화면), `ui/components/{TaskRow,EventRow,OverdueActions}.kt`, `ui/today/{TodayScreen,TodayViewModel}.kt`, `domain/today/TodayOverview.kt`(아무 날짜나 계산, `includeOverdue`), `data/event/EventRepository.kt`·`data/local/event/EventDao.kt`(기간 조회 `observeEventsBetween`), `navigation/DaytraceNavHost.kt`, `di/Modules.kt`, `ui/theme/{Color,Theme}.kt`(`outline` 색)
  - 삭제: `ui/components/TimeColumn.kt`
  - 테스트: `MonthGridTest`(신규), `CalendarViewModelTest`(신규), `TodayOverviewTest`·`EventRepositoryTest`·`EventDaoTest`·`TodayViewModelTest` 보강/수정
  - 문서: `PLAN.md` D36, `docs/DESIGN_SYSTEM.md`
- **Tests / Build**:
  - `testDebugUnitTest` → 118/118 통과, `assembleDebug` → 성공
  - `connectedDebugAndroidTest`(에뮬레이터) → 16/16 통과, 새 기간 조회 SQL 포함
  - 에뮬레이터 캡처: 오늘 탭 둥근 체크가 시간표·할 일 섹션에서 같은 세로줄에 맞음. 캘린더 월간 개수, 날짜 선택(고른 날 = 채운 원, 오늘 = 테두리), 아래 목록 확인
  - **확인 못 함**: 사용자 데이터에 시간 있는 항목이 두 개 이상인 날이 없어 세로 선이 실제로 이어지는 모습은 화면으로 보지 못함(사용자 데이터를 바꾸지 않으려고 임시 항목을 넣지 않음). 다크 모드 캡처 안 함
  - 보안 점검: 새 SQL은 Room 바인딩 파라미터만 사용, 비밀값·로그·의존성 변경 없음
- **Decisions**: D36 (`PLAN.md` §10)
- **Remaining issues**: 캘린더에서 달을 좌우로 넘기는 스와이프는 없음(화살표만). `outline` 색을 정하면서 입력칸 테두리 색도 따뜻한 회색으로 바뀜. 앱 아이콘·시작 화면은 아직 기본값
- **Next**: 사용자 확인 → 3-2b 주·일 타임라인 + 드래그

## 2026-12-11 — 디자인 다듬기 (리뷰 A·B 반영)
- **Phase**: 3 진행 중 (D35)
- **Summary**: 디자인 리뷰 A·B 10개 항목 반영 + 다크 모드 상태 표시줄 버그 수정. 오늘 탭을 "시간표(일정+시간 있는 할 일)" → 밀린 할 일 → "할 일(시간 없음)" → 메모로 재구성, 시간은 공통 왼쪽 열. 진행률은 날짜 줄로 이동, 빈 섹션 안내 축소, 목록 날짜와 같은 날짜 숨김, 탭 헤더 높이 통일, `+` 진한 세이지, 습관 아이콘 불꽃, 빠른 추가 날짜 칩 "날짜 추가" + Inbox 안내, 할 일 칩 개수, 메모 검색창 둥근 바·구분선 제거
- **Changed files**: `domain/today/TodayOverview.kt`(timeline·untimedTasks), `ui/today/TodayScreen.kt`, `ui/components/{ScreenScaffold,TaskRow,EventRow,NoteRow,TimeColumn(신규)}.kt`, `ui/tasks/{TasksScreen,TasksViewModel}.kt`, `ui/notes/NotesScreen.kt`, `ui/quickadd/{QuickAddButton,QuickAddSheet}.kt`, `navigation/Routes.kt`, `ui/theme/{Theme,SystemBars(신규)}.kt` + `androidMain`/`iosMain` `SystemBars`, 테스트 `TodayOverviewTest`·`TasksViewModelTest`, 문서 `PLAN.md`(D35)·`docs/DESIGN_SYSTEM.md`
- **Tests / Build**:
  - `assembleDebug` → 성공, `testDebugUnitTest` → 109/109 통과
  - DB·DAO 변경 없음 → 에뮬레이터 DB 테스트는 다시 돌리지 않음
  - 에뮬레이터 캡처로 라이트·다크 확인: 오늘·할 일·메모·빠른 추가 화면 의도대로, 다크 모드 상태 표시줄 아이콘이 어두운 색으로 안 보이던 문제 발견 → 수정 후 흰색으로 보이는 것 확인. 확인용으로 바꾼 테마는 라이트로 되돌림
  - 보안 점검: 쿼리·로그·비밀값·의존성 변경 없음
- **Decisions**: D35 (`PLAN.md` §10)
- **Remaining issues**: 앱 아이콘이 기본 안드로이드 아이콘(시작 화면에도 보임) — 별도 작업 필요. 시간표의 할 일 체크박스는 시간 열만큼 들여써져 아래 "할 일" 섹션과 가로 위치가 다름(의도: 시간 축 우선)
- **Next**: 앱 아이콘·시작 화면 → 3-2 캘린더 (사용자 확인 완료: "더 괜찮은 거 같네")

## 2026-12-11 — 디자인 리뷰 (Phase 3-1 시점)
- **Phase**: 3 진행 중
- **Summary**: 에뮬레이터 화면(오늘, 할 일 오늘·예정, 메모, 빠른 추가)을 캡처해 DESIGN_SYSTEM 원칙과 비교. 반복 아이콘과 습관 탭 아이콘 중복, 오늘 탭의 위계 역전(빈 섹션 안내가 섹션 제목보다 큼), 목록마다 반복되는 "오늘" 표시, 탭마다 다른 헤더 높이, 시간 표시 위치 불일치(일정은 왼쪽 열, 할 일은 아래 줄), 약한 `+` 대비, 메모 검색창·구분선 스타일 불일치 등 정리
- **Changed files**: 이 로그만 (반복 기능 커밋·병합·push 후 진행)
- **Tests / Build**: 화면 캡처만, 코드 변경 없음
- **Decisions**: 없음 (적용 범위는 사용자 결정 대기)
- **Remaining issues**: 피드백 중 적용할 항목 선택 필요
- **Next**: 선택한 디자인 수정 → 3-2 캘린더

## 2026-12-11 — Phase 3-1 반복 (할 일·일정)
- **Phase**: 3-1 (D34)
- **Summary**: 할 일·일정에 반복(매일 / 매주 / 매월 / N일마다) 추가. 반복 할 일은 날짜별로 완료를 따로 기록하고, 목록에는 회차 하나로 보임(오늘 = 오늘 회차, 예정 = 다음 회차, 밀림·Inbox·완료 제외). 반복 일정은 날짜마다 회차를 계산해 오늘 탭에 표시. 입력창에 "반복" 칩, 목록에 반복 아이콘. 매월 31일 → 짧은 달은 말일, 윤년 처리
- **Changed files**:
  - 규칙: `domain/model/{Priority(Recurrence),Task,Event}.kt`, `domain/recurrence/RecurrenceRules.kt`(신규), `domain/task/{TaskListRules,TaskValidation}.kt`, `domain/event/EventValidation.kt`
  - 데이터: `data/local/task/{TaskCompletionEntity(신규),TaskDao}.kt`, `data/task/{TaskRepository,TaskMapper}.kt`, `data/local/event/EventDao.kt`, `data/event/EventRepository.kt`, `data/local/DaytraceDatabase.kt` (**DB v3 → v4**, `task_completions`), `schemas/.../4.json`
  - 화면: `ui/components/{RecurrenceChip(신규),TaskRow,EventRow}.kt`, `ui/RecurrenceFormatting.kt`(신규), `ui/tasks/{TaskEditorSheet,TasksViewModel}.kt`, `ui/events/EventEditorSheet.kt`, `ui/today/TodayViewModel.kt`, `ui/quickadd/QuickAddViewModel.kt`
  - 테스트: `RecurrenceRulesTest`, `RepeatingTaskListTest`, `RecurrenceRepositoryTest`, `RecurrenceFormattingTest`, `FakeTaskDao`·`FakeEventDao` 갱신, 계측 `TaskDaoTest`(완료 기록), `MigrationTest`(3→4)
- **Tests / Build**:
  - `assembleDebug` → 성공, `testDebugUnitTest` → 107/107 통과
  - `connectedDebugAndroidTest` (Pixel 7, API 35, 앱 삭제 안 함) → 15/15 통과
  - 보안 점검: 새 쿼리는 바인딩 파라미터만 사용, 로그·비밀값·의존성 추가 없음 → 지적 없음
  - 에뮬레이터 수동 확인: 사용자 "잘 돼" 확인
- **Decisions**: D34 (`PLAN.md` §10)
- **Remaining issues**: "이번 회차만" 수정·건너뛰기 없음(D19, Phase 8). 빠른 추가에는 반복 옵션 없음(3-4 자연어에서 추가). 반복 일정·할 일의 캘린더 표시는 3-2
- **Next**: 커밋 → 디자인 피드백 → 3-2 캘린더

## 2026-12-11 — 조사: "Inbox에서 추가했는데 Inbox에 안 뜬다"
- **Phase**: 2-4 확인
- **Summary**: 에뮬레이터에서 직접 재현(할 일 탭 → Inbox → `+` → 제목 입력 → 완료). 입력창 날짜가 "날짜 없음 (Inbox)"로 잡히고, 저장 후 "Inbox에 추가했어요" 안내와 함께 Inbox 목록에 표시됨 → 현재 빌드에서는 재현되지 않음. 확인용 항목은 삭제해 원래 상태로 되돌림. 오늘 날짜로 저장된 "good", "jib ga gi"는 "오늘" 목록이 선택된 상태(할 일 탭 기본값)에서 추가된 것으로 추정
- **Changed files**: 이 로그만
- **Tests / Build**: 수동 재현(adb 입력·화면 캡처). 코드 변경 없음
- **Decisions**: 없음
- **Remaining issues**: 사용자가 다시 겪으면 그때의 선택 목록·날짜 칩 상태 확인 필요
- **Next**: Phase 3-1 반복 계획 승인 대기

## 2026-12-11 — Phase 2-4 모든 탭 공통 빠른 추가
- **Phase**: 2-4 (Phase 2 마지막 단계, D33)
- **Summary**: 탭마다 따로 있던 임시 `+`(할 일 탭 입력창, 오늘 탭 할 일·일정 메뉴, 메모 탭 새 메모)를 공통 빠른 추가로 교체. `할 일 / 일정 / 메모` 토글, 제목 입력 후 엔터로 저장·닫힘, 칩(할 일: 날짜·시간·우선순위 / 일정: 날짜·시작 시간 / 메모: 날짜 연결), "자세히"로 기존 전체 입력창에 이어서 편집. 탭별 기본 종류·날짜 적용, 저장 후 스낵바 안내. 캘린더·습관 탭에도 `+` 생김(화면 자체는 Phase 3).
- **Changed files**:
  - 새 파일: `ui/quickadd/{QuickAddForm,QuickAddViewModel,QuickAddSheet,QuickAddButton}.kt`, `ui/components/PlaceholderTab.kt`
  - 수정: `ui/today/TodayScreen.kt`(할 일·일정 메뉴 삭제), `ui/tasks/TasksScreen.kt`, `ui/notes/NotesScreen.kt`, `ui/calendar/CalendarScreen.kt`, `ui/habits/HabitsScreen.kt`, `ui/tasks/TaskEditorSheet.kt`·`ui/events/EventEditorSheet.kt`(빠른 추가 내용 이어받기 `initial`), `navigation/DaytraceNavHost.kt`, `di/Modules.kt`
  - 테스트: `ui/quickadd/QuickAddTest.kt`(7개)
  - 문서: `PLAN.md`(D33, Phase 2 완료 표시), `docs/DESIGN_SYSTEM.md`
- **Tests / Build**:
  - `assembleDebug` → 성공, `testDebugUnitTest` → 89/89 통과, 계측 테스트 컴파일 성공
  - DB 변경이 없어 에뮬레이터 DB·마이그레이션 테스트는 다시 돌리지 않음
  - 변경 코드 보안 점검(CODING_CONVENTIONS Security Rules): 새 쿼리·로그·비밀값·의존성 없음 → 지적 사항 없음
  - 에뮬레이터 수동 확인: 사용자 "문제 없음" 확인. 확인 중 "검은 화면"은 에뮬레이터 화면 절전(`mWakefulness=Asleep`) 때문이었고 앱 문제 아님 (깨운 뒤 캡처로 정상 화면 확인)
- **Decisions**: D33 (`PLAN.md` §10)
- **Remaining issues**: 자연어 인식은 Phase 3. 습관 종류도 Phase 3에서 토글에 추가. 메모 "자세히"는 제목이 있으면 먼저 저장한 뒤 편집 화면을 엶(편집 화면에서 다 지우면 삭제됨)
- **Next**: 에뮬레이터 수동 확인 → 커밋·병합 → Phase 2 1주일 실사용 → Phase 3

## 2026-12-11 — AWS 인프라 계획 반영 + 보안 규칙 보강
- **Phase**: 계획 (Phase 6 범위 변경), 공통 규칙
- **Summary**:
  - AWS SAA 준비·인프라 직무 고려로 Phase 6을 "Linux 서버 + Nginx"에서 AWS 2단계 구성(Terraform, VPC, ECS Fargate, RDS, ALB·ACM·Route 53, ECR, CloudWatch, GitHub OIDC)으로 확대. 앱·서버 코드 계획은 그대로.
  - 사용자가 가져온 보안 체크리스트를 현재 프로젝트와 비교. 코드에는 문제 없음(추적 중인 비밀 파일 없음, 문자열로 만든 SQL 없음, 데이터 로그 없음, `allowBackup=false`). 부족했던 규칙·무시 목록을 보강.
- **Changed files**: `PLAN.md`(§0, §3.1, §3.7 신설, §4 Phase 6, §5, §6 프롬프트, §8 규칙 11, §9, §10 D31·D32), `docs/ARCHITECTURE.md`(개요, 저장소 구조, D-012·D-013, §7 운영 인프라), `.claude/agents/daytrace-devops.md`(AWS·Terraform 역할로 개편), `.claude/agents/{daytrace-backend,daytrace-qa}.md`(보안 규칙 참조), `docs/CODING_CONVENTIONS.md`(의존성 검증, **Security Rules** 신설), `CLAUDE.md`(완료 전 diff 보안 점검, infra 명령), `.gitignore`(`.env.*`, Terraform 상태·변수, 키 파일), `README.md`
- **Tests / Build**: 코드 변경 없음 — 빌드·테스트 실행 안 함. `.gitignore`는 `git check-ignore`로 확인(예시 파일은 커밋 가능, `*.tfvars`·`*.tfstate`·`.env.local`·`local.properties`는 무시, 기존 추적 파일 영향 없음)
- **Decisions**: D31(AWS 인프라), D32(비용 원칙: NAT 없음·단일 AZ·Budgets·평소 내림) / ARCHITECTURE D-012, D-013
- **Remaining issues**: 실제 월 비용은 Phase 6-1에서 Pricing Calculator로 산정 예정. AWS 계정·도메인·첫 apply 승인은 사용자 몫. Android 12+ 기기 간 이전(D2D)은 `allowBackup=false`만으로 막히지 않음 — 내 데이터를 새 폰으로 옮기는 용도라 현재는 허용, 필요하면 `dataExtractionRules` 추가
- **Next**: 메모(2-3) 에뮬레이터 확인 → 커밋 → Phase 2-4

## 2026-12-10 — Phase 2-3 메모(Note)
- **Phase**: 2-3 (D29 범위 확대, D30 자동 저장)
- **Summary**: 메모 탭과 전체 화면 메모 편집기. 제목·본문·체크리스트(엔터로 다음 항목), 상단 고정, 날짜 연결, 검색(제목·본문·체크리스트), 삭제 후 실행 취소. 저장 버튼 없이 자동 저장. 오늘 탭 맨 아래에 오늘 날짜에 연결된 메모 섹션(최대 3개).
- **Changed files**:
  - 규칙: `domain/model/Note.kt`, `domain/note/NoteRules.kt`, `domain/today/TodayOverview.kt`(메모 추가)
  - 데이터: `data/local/note/{NoteEntities,NoteDao}.kt`, `data/note/NoteRepository.kt`, `data/local/DaytraceDatabase.kt` (**DB v2 → v3, 자동 마이그레이션**), `schemas/.../3.json`(자동 생성)
  - 화면: `ui/notes/{NotesScreen,NotesViewModel,NoteEditorScreen,NoteEditorViewModel}.kt`, `ui/components/NoteRow.kt`, `ui/today/{TodayScreen,TodayViewModel}.kt`, `navigation/{Routes,DaytraceNavHost}.kt`(편집 화면 경로, 삭제 후 이전 화면에 실행 취소 전달), `ApplicationScope.kt`(화면을 닫은 뒤 마지막 자동 저장용), `di/Modules.kt`
  - 테스트: `NoteRulesTest`, `NoteRepositoryTest`, `NoteViewModelsTest`, `TodayOverviewTest`·`TodayViewModelTest`(메모 추가), 계측 `NoteDaoTest`, `MigrationTest`(2→3, 1→3 추가)
- **Tests / Build**:
  - `assembleDebug` → 성공
  - `testDebugUnitTest` → 82/82 통과. 처음엔 1개 실패: 자동 저장 신호가 수신 시작 전에 보내지면 사라지는 **실제 버그**를 테스트가 잡음 → 신호를 StateFlow 카운터로 바꿔 수정
  - `connectedDebugAndroidTest` (Pixel 7, API 35, 앱 삭제 안 함) → 13/13 통과 (할 일 DAO 4, 일정 DAO 2, 메모 DAO 3, 마이그레이션 4)
  - 에뮬레이터 수동 확인: 사용자가 확인 후 다음 단계 진행을 지시 (항목별 결과는 따로 받지 않음)
- **Decisions**: D29, D30 (`PLAN.md` §10)
- **Remaining issues**: 체크리스트 항목 순서 바꾸기 없음. 기존 메모를 모두 지우면 실행 취소 없이 삭제됨. 메모 탭 `+`도 임시(2-4에서 공통 빠른 추가로 교체)
- **Next**: 에뮬레이터 수동 확인 → 커밋 → Phase 2-4 모든 탭 공통 빠른 추가

## 2026-12-02 — Phase 2-2 일정(Event) + 오늘 화면
- **Phase**: 2-2 (D27: 일정은 별도 탭이 없어 오늘 화면과 함께 구현)
- **Summary**: 일정 추가·수정·삭제(실행 취소)와 오늘 탭 완성. 오늘 탭 = 진행률(오늘 할 일 완료/전체) → 일정(시간순) → 밀린 할 일(접기, `오늘로`·`날짜 변경`) → 오늘 할 일(스와이프 완료·드래그 순서 변경). `+` 메뉴에서 할 일/일정 추가. 새 일정 시작 시간 기본값은 다음 정각(D28).
- **Changed files**:
  - 규칙: `domain/model/Event.kt`, `domain/event/{EventValidation,DefaultEventTime}.kt`, `domain/today/TodayOverview.kt`, `domain/task/SortOrder.kt`(`forMove` 추가), `domain/time/CurrentDateProvider.kt`(`now()` 추가)
  - 데이터: `data/local/event/{EventEntity,EventDao}.kt`, `data/event/EventRepository.kt`, `data/local/DaytraceDatabase.kt` (**DB v1 → v2, 자동 마이그레이션**), `schemas/.../2.json`(자동 생성)
  - 화면: `ui/today/{TodayScreen,TodayViewModel}.kt`, `ui/events/EventEditorSheet.kt`, `ui/components/{EventRow,SectionHeader,OptionChip,OverdueActions}.kt` (OptionChip·OverdueActions는 할 일 화면에서 공통으로 분리), `ui/tasks/{TasksViewModel,TaskEditorSheet,TasksScreen}.kt`, `di/Modules.kt`
  - 빌드: `room-testing` 추가, 계측 테스트에 스키마 assets 연결
  - 테스트: `EventRulesTest`, `TodayOverviewTest`, `EventRepositoryTest`, `TodayViewModelTest`, `SortOrderTest`(추가), 계측 `EventDaoTest`, `MigrationTest`
- **Tests / Build**:
  - `assembleDebug` → 성공
  - `testDebugUnitTest` → 62/62 통과
  - `connectedDebugAndroidTest` (Pixel 7, API 35) → 8/8 통과 (할 일 DAO 4, 일정 DAO 2, 마이그레이션 2). 처음 실행에서 마이그레이션 테스트 1개 실패 — 두 테스트가 같은 DB 파일을 써서 생긴 테스트 격리 문제 → 테스트마다 파일 삭제하도록 수정. 한 번은 Gradle이 테스트를 0개 실행하고 끝나서 재실행
  - 에뮬레이터 앱 데이터를 지키려고 `-Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true`로 실행 (테스트 후 앱 삭제 안 함)
  - 에뮬레이터 수동 확인(사용자, 10개 항목): 기존 할 일 유지(DB 업데이트), 일정 추가·기본 시작 시간·시간순, 종료 시간 오류, 일정 수정·삭제·실행 취소, 오늘 탭 할 일 추가·진행률, 밀린 할 일 접기·`오늘로`, 순서 변경이 할 일 탭에도 반영, 내일 일정 미표시, 다크 모드 → 모두 정상
- **Decisions**: D27, D28 (`PLAN.md` §10)
- **Remaining issues**: 자정을 넘기는 일정 미지원. 오늘·할 일 탭의 `+`는 임시(2-4에서 공통 빠른 추가로 교체). 오늘 화면의 습관·메모 섹션은 해당 기능 단계에서 추가
- **Next**: 커밋 → Phase 2-3 메모(Note)

## 2026-12-01 — Phase 2-1 할 일(Task) 기능
- **Phase**: 2-1
- **Summary**: 할 일 탭 구현. 추가·수정·삭제(소프트 삭제 + 실행 취소 스낵바), 날짜·시작/종료 시간·우선순위·메모 입력, 목록 5종(오늘/Inbox/예정/밀림/완료), 정렬(직접/날짜/우선순위), 밀린 할 일 `오늘로`·`날짜 변경`, 오른쪽 스와이프 완료, 길게 눌러 순서 변경. 자정이 지나면 오늘 날짜가 바뀌어 밀림 판정이 자동 갱신.
- **Changed files**:
  - 규칙: `domain/model/Task.kt`, `domain/task/{TaskValidation,SortOrder,TaskListRules}.kt`, `domain/time/CurrentDateProvider.kt`
  - 데이터: `data/local/task/TaskDao.kt`, `data/task/{TaskRepository,TaskMapper}.kt`
  - 화면: `ui/tasks/{TasksScreen,TasksViewModel,TaskEditorSheet}.kt`, `ui/components/{TaskRow,DateTimePickers}.kt`, `ui/DateFormatting.kt`, `di/Modules.kt`
  - 빌드: `libs.versions.toml`, `composeApp/build.gradle.kts` (reorderable, 계측 테스트 설정)
  - 테스트: `commonTest`의 규칙·Repository·ViewModel·날짜 형식 테스트, `androidInstrumentedTest/.../TaskDaoTest.kt`
- **Tests / Build**:
  - `./gradlew :composeApp:assembleDebug` → 성공
  - `./gradlew :composeApp:testDebugUnitTest` → 44/44 통과 (처음 실행 때 테스트 코드의 기대값 실수로 1개 실패 → 테스트 수정 후 통과)
  - `./gradlew :composeApp:connectedDebugAndroidTest` (Pixel 7, API 35 에뮬레이터) → `TaskDaoTest` 4/4 통과
  - 에뮬레이터 수동 확인(사용자, 10개 항목): 추가, 날짜·시간, 입력 검증, Inbox, 완료(체크·스와이프), 드래그 순서 변경·유지, 수정·삭제·실행 취소, 밀린 할 일 `오늘로`, 우선순위 표시·정렬, 다크 모드 → 모두 정상
- **Decisions**: D-011 순서 변경 라이브러리 `sh.calvin.reorderable` 2.5.1 (`docs/ARCHITECTURE.md` §6). 정렬값은 소수 방식(이동한 항목만 갱신)
- **Remaining issues**:
  - 할 일 탭의 `+`는 임시. Phase 2-5에서 모든 탭 공통 빠른 추가로 교체
  - 순서를 아주 많이 바꾸면 소수 정렬값의 정밀도가 줄어들 수 있음 (필요해지면 재정렬 로직 추가)
  - 계측 테스트 실행 시 에뮬레이터의 앱이 재설치되어 기존 앱 데이터가 지워질 수 있음
- **Next**: 커밋 → Phase 2-2 일정(Event)

## 2026-12-01 — Phase 1 실기 확인 완료
- **Phase**: 1 (완료)
- **Summary**: 에뮬레이터에서 Phase 1 완료 기준을 사용자가 직접 확인 — 이상 없음. 기존 Pixel 7 AVD(API 36, RAM 2GB)는 부팅 중 `offline` 상태로 멈춰서 삭제 후 Pixel 7 / API 35 / RAM 4GB로 다시 만들어 사용.
- **Changed files**: 이 로그
- **Tests / Build**: 수동 확인(사용자) — 오늘 화면·한국어 날짜, 하단 5탭 이동·뒤로가기, 설정 진입·복귀, 라이트/다크 전환, 앱 재시작 후 테마 유지 모두 정상
- **Decisions**: 개발용 에뮬레이터는 API 35 / x86_64 / RAM 4GB 권장 (API 36 이미지는 이 PC에서 부팅 멈춤)
- **Remaining issues**: 없음
- **Next**: `develop`에서 `feature/task-crud` 브랜치 생성 → Phase 2 (PLAN.md §6) Task 로컬 CRUD부터

## 2026-12-01 — GitHub 원격 저장소 연결
- **Phase**: 1
- **Summary**: `origin` = `https://github.com/sjw-log/daytrace.git` 추가. 첫 push는 저장된 GitHub 인증 정보가 잘못돼 실패("Invalid username or token"). 인증 정보가 지워진 뒤 터미널에서 다시 push → 사용자가 브라우저에서 GitHub 로그인 → `main`, `develop` 업로드 성공, 두 브랜치 모두 `origin` 추적 설정.
- **Changed files**: `.git/config` (remote·추적 브랜치), 이 로그
- **Tests / Build**: 해당 없음
- **Decisions**: `feature/project-setup`은 이미 `develop`에 포함돼 원격에 올리지 않음
- **Remaining issues**: 없음
- **Next**: Android Studio에서 `frontend/` 열고 에뮬레이터로 Phase 1 화면 확인 → `feature/task-crud`로 Phase 2 시작

## 2026-12-01 — Git 브랜치 정리 (main / develop)
- **Phase**: 1
- **Summary**: 첫 커밋 2개(`b5266b9` 문서, `7f9a7e4` 앱 뼈대)를 기준으로 `main`, `develop` 브랜치를 만들고 `develop`으로 전환. `feature/project-setup`은 `develop`과 같은 커밋이라 병합할 내용 없음. 앱이 복사해 넣은 옛 초안 폴더 `daytrace/daytrace/`는 사용자 승인 후 삭제.
- **Changed files**: 없음 (브랜치만 생성), 이 로그
- **Tests / Build**: 해당 없음 (코드 변경 없음)
- **Decisions**: `main`은 프로젝트 초기 상태를 기준점으로 시작. 이후 `main`은 릴리스 시점에만 `develop`에서 병합 (`docs/GIT_CONVENTIONS.md`)
- **Remaining issues**: 원격 저장소(GitHub) 미연결. `feature/project-setup`은 병합 완료 상태라 필요하면 삭제 가능
- **Next**: 에뮬레이터에서 Phase 1 화면 확인 → `develop`에서 `feature/task-crud` 브랜치로 Phase 2 시작

## 2026-12-01 — 영문 경로로 이동, 첫 빌드·테스트 성공 (Phase 1)
- **Phase**: 1
- **Summary**: 한글 경로 문제로 프로젝트를 `C:\Users\tjwjddn\새 폴더` → `C:\Users\tjwjddn\daytrace`로 복사(원래 폴더는 다른 프로그램이 사용 중이라 이름 변경 불가, 그대로 남겨둠). Gradle 래퍼 생성 후 첫 빌드.
- **Changed files**: `frontend/gradlew`, `frontend/gradlew.bat`, `frontend/gradle/wrapper/*` (생성), `frontend/composeApp/schemas/.../1.json` (Room 스키마 자동 생성), `frontend/local.properties` (git 제외), `CLAUDE.md` (빌드 명령·경로 주의사항)
- **Tests / Build**:
  - `./gradlew :composeApp:assembleDebug` → BUILD SUCCESSFUL, `composeApp-debug.apk` 생성
  - `./gradlew :composeApp:testDebugUnitTest` → `ThemeModeTest` 3/3, `DateFormattingTest` 2/2 통과
  - 에뮬레이터·실기기 실행은 **아직 안 함** (5탭 이동·테마 전환 육안 확인 필요)
  - iOS 타깃은 Windows라 빌드 안 됨
- **Decisions**: 없음
- **Remaining issues**: `local.properties`의 `sdk.dir`는 역슬래시를 두 번 써야 함 (한 번만 쓰면 경로 오류). 원래 `새 폴더`는 사용자가 정리 필요.
- **Next**: 에뮬레이터에서 Phase 1 완료 기준 확인 → 첫 커밋 → Phase 2 (Task CRUD부터)

## 2026-12-01 — 프로젝트 초기 세팅 (Phase 0, Phase 1 코드 작성)
- **Phase**: 0, 1
- **Summary**: 기획 문서(PLAN v0.3, docs/*)를 정리하고 KMP + Compose Multiplatform 앱 뼈대를 `frontend/`에 작성. 5개 탭(오늘·캘린더·할 일·습관·메모), 설정 화면의 라이트/다크 테마 전환, Room(KMP) DB와 TaskEntity, Koin DI, DataStore 설정 저장 포함.
- **Changed files**: `PLAN.md`, `CLAUDE.md`, `README.md`, `docs/*`, `.claude/agents/*`, `.gitignore`, `frontend/settings.gradle.kts`, `frontend/build.gradle.kts`, `frontend/gradle.properties`, `frontend/gradle/libs.versions.toml`, `frontend/composeApp/**`
- **Tests / Build**: 실행 실패. `gradle wrapper` 단계에서 Android Gradle Plugin이 "프로젝트 경로에 비ASCII 문자(새 폴더)가 있다"며 중단 → 빌드·테스트(`ThemeModeTest`, `DateFormattingTest`)는 **아직 한 번도 실행되지 않음**. Gradle 래퍼(`gradlew`)도 아직 생성되지 않음.
- **Decisions**: D-001 로컬 DB = Room(KMP) 확정 (`docs/ARCHITECTURE.md` §6). 디자인 토큰 v1 라이트/다크 확정 (`docs/DESIGN_SYSTEM.md`).
- **Remaining issues**:
  - 프로젝트를 영문 경로(예: `C:\Users\tjwjddn\daytrace`)로 옮긴 뒤 래퍼 생성·빌드·테스트 필요
  - 라이브러리 버전(`libs.versions.toml`)은 서로 호환되는 조합으로 골랐지만 빌드로 검증되지 않음
  - iOS 코드(`iosMain`)는 Windows에서 컴파일 불가 — Mac에서 확인 필요, `iosApp/` Xcode 프로젝트 미생성
  - 화면 문구는 코드에 한국어로 직접 작성 (리소스 분리는 필요해지면)
- **Next**: 영문 경로로 이동 → `gradlew :composeApp:assembleDebug`, `gradlew :composeApp:testDebugUnitTest` → 에뮬레이터에서 5탭 이동·테마 전환 확인 → Phase 2
