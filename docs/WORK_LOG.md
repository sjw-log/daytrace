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
