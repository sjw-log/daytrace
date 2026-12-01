# Git Conventions

<!-- Git 브랜치·커밋 규칙 -->

## Branch Strategy

| Branch | Purpose |
|---|---|
| `main` | Stable and release-ready code. |
| `develop` | Integration branch. |
| `feature/*` | New features. |
| `fix/*` | Bug fixes. |
| `refactor/*` | Refactoring. |
| `docs/*` | Documentation changes. |

<!-- 작업 브랜치는 develop에서 만들고 develop으로 병합, 릴리스 시 develop → main -->

## Commit Convention

Use [Conventional Commits](https://www.conventionalcommits.org/).

Format:

```
type(scope): description
```

Examples:

- `feat(planner): add schedule creation`
- `fix(calendar): fix date navigation issue`
- `refactor(auth): simplify authentication logic`
- `docs(api): update API documentation`
- `test(schedule): add schedule service tests`
- `chore(deps): update dependencies`

<!-- scope 예시: today, calendar, tasks, notes, inbox, review, sync, auth, api, db, infra, deps -->

## Git Rules

- Keep commits small and meaningful.
- Do not commit secrets or environment files.
- Do not force push unless explicitly requested.
- Do not execute destructive Git commands without permission.
- Never modify Git history without explicit approval.
- Do not automatically commit changes unless requested.
