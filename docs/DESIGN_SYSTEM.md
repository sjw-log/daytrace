# Design System

<!-- 디자인 시스템: 토큰 + 컴포넌트 + 화면 스펙. 코드는 frontend/**/ui/theme/ 에 반영 -->

Status: **Draft v0.1** — exact color values and type scale to be finalized by `daytrace-design` in Phase 0.

## Principles

- **Simple, but not simplistic.** Fewer elements, not fewer capabilities.
- **Minimal, not empty.** Whitespace with purpose.
- **Readable and functional.** Hierarchy through size, weight, and spacing — not boxes and borders.
- **Fast interaction.** Title-only capture; details on demand.

## Tokens

<!-- 색상은 초안값. 대비(WCAG AA) 확인 후 확정 -->

### Color (light)

<!-- v1 확정값 (Phase 0). 본문 대비 4.5:1 이상을 목표로 세이지 그린을 조금 진하게 조정 -->

| Token | Light | Dark | Usage |
|---|---|---|---|
| `background` | `#FAF8F5` | `#161816` | App background |
| `surface` | `#FFFFFF` | `#1F2220` | Sheets, dialogs |
| `textPrimary` | `#2B2B2B` | `#E9E7E3` | Body, titles |
| `textSecondary` | `#6F6F6F` | `#A3A29E` | Meta info, time |
| `accent` | `#5E806A` (sage) | `#9DBFA7` | Primary actions, today marker, progress, selected tab |
| `accentContainer` | `#E3ECE5` | `#2D3A31` | Selected date, selected chips |
| `divider` | `#E8E6E2` | `#2E312F` | Separators |
| `outline` | `#C4C1BA` | `#4F534F` | Open task checks, timeline line, text-field borders |
| `overdue` | `#B4534B` | `#E08A82` | Overdue state only |
| `priorityHigh` | `#B8732F` | `#E0A266` | High-priority marker only |
| `deviceCalendar` | `#6B7F99` | `#9AAFC8` | Read-only events from the phone's calendar |

Light and dark ship together; the user picks in Settings (default light). Implemented in `frontend/composeApp/src/commonMain/kotlin/com/daytrace/app/ui/theme/`.
Rule: color communicates **state** (done, overdue, priority, event vs task, device calendar), never decoration.

### Typography

| Token | Size / weight | Usage |
|---|---|---|
| `display` | 28sp / SemiBold | Today date header |
| `title` | 20sp / SemiBold | Section titles |
| `body` | 16sp / Regular | Item titles |
| `label` | 14sp / Medium | Chips, buttons |
| `caption` | 12sp / Regular | Time, meta |

### Spacing & Shape

- Spacing scale: 4, 8, 12, 16, 24, 32 dp
- Screen horizontal padding: 20dp
- Corner radius: 12dp (sheets), 8dp (chips)
- Minimum touch target: 48dp

## Components

| Component | Notes |
|---|---|
| `ScreenHeader` (`ScreenScaffold`) | Subtitle line (always reserved, so titles align across tabs) + `displaySmall` title + trailing action. 12dp above and below |
| `TimelineRail` | 44dp leading column shared by every task and event row, so checks and dots line up in all sections. On a timeline it draws a 1.5dp `outline` line through the node to the rows above and below (D36) |
| `RoundCheck` | Round task check: 22dp circle (40dp touch target), `outline` ring when open, filled accent with a white check when done; overdue tasks use the `overdue` color |
| `TaskRow` | Rail with `RoundCheck` · title · optional date / time / priority marker / repeat icon. The date is omitted when it equals the list's date. On a timeline the time sits above the title in the accent color. Completed = strikethrough + secondary color. Swipe right = complete; long-press = drag to reorder |
| `EventRow` | Rail with an accent dot · softly tinted card (`primaryContainer`, 12dp corners) with time above title. No check. Device-calendar variant uses `deviceCalendar` color + small phone icon |
| `QuickAddButton` (FAB) | Solid accent (`primary`) with `onPrimary` icon — capturing is the main action |
| `FilterChip` (task lists) | Label + unfinished count (`Inbox 2`); "밀림" label uses `overdue` color when its count > 0; Done has no count |
| `SearchBar` (notes) | Borderless pill on the `divider` tint, search icon, clear button when typing |
| Section empty hint | `bodySmall`, muted — always quieter than the section title above it |
| Progress | In the Today date line ("· 할 일 1/3 완료"); a 4dp rounded bar appears under the title once something is done |
| `HabitRow` | Name · streak count · one-tap check circle |
| `SectionHeader` | Title + count + optional collapse |
| `QuickAddSheet` | `할 일 / 일정 / 메모` toggle + text field (autofocus) + option chips (task: date, time, priority cycle; event: date, start time; note: linked date) + `자세히` to the full editor. Enter = save and close. Phase 3 adds live parsed chips (date, time, repeat, priority) |
| `RecurrenceChip` | "반복" chip in task/event editors → dialog: 반복 안 함 / 매일 / 매주 (weekday) / 매월 (day) / N일마다 (2–365). Repeating rows show a small repeat icon |
| `ParsedChip` | Shows what the parser understood; tap to edit, ✕ to drop and return the words to the title |
| `OverdueActions` | `오늘로` / `날짜 변경` / `완료` |
| `UndoSnackbar` | "삭제했어요 · 실행 취소", ~4s |
| `EmptyState` | One line of guidance + one action |
| `CalendarMonth` | Item count number per day; today and selected date clearly distinct; week starts Sunday |
| `CalendarWeek` | 7 columns under a tappable date header (tap → day view); all-day row with up to 2 task pills per day, then "+N"; 48dp-per-hour grid with blocks below |
| `HourGrid` / time block | 44dp hour labels and hairline hour lines. Blocks are placed by minute; overlapping ones split the width. Event = `primaryContainer` card, task = `outline`-bordered card (done = strikethrough). Items without an end are drawn 1 hour |
| `DayTimeline` | Hour grid; drag block to move, drag bottom edge to resize |
| `CompletionStat` | Rate for this week / month + delta vs previous period |

## Screen Specs

<!-- 화면별 상세 스펙은 Phase 3에서 채운다. 형식: 목적 → 레이아웃 → 컴포넌트 → 상태 → 인터랙션 -->

Each screen spec covers: purpose → layout (top to bottom) → components → states (default / empty / loading / error / long text) → interactions → accessibility.

Navigation: bottom bar with 5 tabs — Today · Calendar · Tasks · Habits (flame icon; the repeat icon means recurrence) · Notes. Global `+` FAB on every tab. Status/navigation bar icons follow the app theme, not the system theme.

### Today (start screen)
- Header: date · weekday · progress, settings icon; thin progress bar once a task is done
- Sections: 시간표 (events + timed tasks in time order, connected by the rail line) → 밀린 할 일 → 할 일 (untimed, manual order, draggable) → Habits (Phase 3-3) → 메모 (max 3)
- `오늘 정리하기` entry to Daily Review

### Calendar
- Header: year over a month title, `‹ 오늘 ›` on the right; ‹ › step a month, week or day depending on the view. A 월 / 주 / 일 segmented switch sits under the header
- Month: 6 Sunday-first weeks (Sunday label in the `overdue` tone), item count under each day; selected = filled accent circle, today = accent ring, other months faded
- Below the grid: the selected date's list, laid out like Today (시간표 → 할 일 → 메모, no overdue section). `+` adds an event on the selected date
- Week and day open an hour before now (today) or just before the first item (8:00 when empty)
- Day: 64dp-per-hour grid, all-day pills on top, one-line hint "길게 눌러 옮기고, 아래 끝을 끌어 시간을 늘려요". Long-press a block and drag to move it (keeps its length); drag the bottom handle to change the end. Times snap to 15 minutes, show live while dragging, and save on release; repeating items move as a series (D19)

### Tasks
- Lists: Inbox / Today / Upcoming / Overdue / Done
- Sort: date, priority, manual

### Habits
- List with streak and today's check; add / rename / archive

### Notes
- Pinned first; search bar; editor with title, body, checklist, linked date; long-press a line → convert to task

### Daily Review
- Done / not done today, `내일로 옮기기`, one-line reflection, week and month completion rate

### Quick Add (global FAB)
- Same `+` on every tab; each tab pre-selects type and date (PLAN.md D33); no date → Inbox
- Saving shows a short snackbar ("Inbox에 추가했어요", "오늘 일정을 추가했어요")
- Phase 3: natural-language input with live parsed chips

### Settings
- Theme (light / dark), morning summary on/off + time, device calendar on/off, sign out
