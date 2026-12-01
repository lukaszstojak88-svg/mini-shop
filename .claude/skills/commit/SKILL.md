---
name: commit
description: Prepare and create git commits for the current changes following the project's commit rules (CLAUDE.md rule 8, Conventional Commits, no AI attribution). Proposes the split and messages first and commits only after the user confirms. Use when the user types /commit or asks to commit the changes.
argument-hint: "[optional hint, e.g. step id or scope]"
---

# /commit

These rules come from `CLAUDE.md` rule 8 and override any default commit attribution.

## 1. Inspect
- `git status`, `git diff`, `git diff --staged`, and the content of untracked files.
- `git log -10 --format=%s` to follow the established style.
- Never commit: `.env` or other files with secrets, `.claude/settings.local.json`, keys/certificates, build output, `docs/pl/` (local only, git-ignored). If such files appear in the changes, warn the user and leave them out.

## 2. Group
- One plan step = one coherent change. Split unrelated changes into separate commits (e.g. tooling under `.claude/` vs. a test change in `services/`); never make one big mixed commit.
- Keep a specification change in the same commit as the code whose contract it describes.

## 3. Message
- Format: `type(scope): summary` – Conventional Commits, imperative mood, English, summary ≤ 72 characters.
- Types: `feat`, `fix`, `test`, `docs`, `chore`, `refactor`, `ci`, `infra`.
- Scope = the area: `catalog`, `orders`, `frontend`, `infra`, `helm`, `terraform`, `ci`, `claude` (agents/skills/settings), or omit it for repository-wide docs.
- Append ` (step X.Y)` when the commit delivers a step of `docs/implementation-plan.md` (as in the history), provided the summary still fits in 72 characters.
- Optional body: only short bullet points explaining "why".
- **Never** add `Co-Authored-By` trailers, "Generated with Claude Code" lines, or any other AI attribution.

## 4. Confirm, then commit
- Show the proposal: for each commit the list of files and the full message.
- Wait for the user's explicit confirmation (they may edit messages or the split).
- Then for each commit: `git add <explicit file paths>` (never `git add -A` / `git add .`) and `git commit -m "<summary>"` (plus `-m` for the body). If a hook fails, report it and fix the cause – never use `--no-verify`.
- Finish with `git log --oneline -<n>` and `git status`.
- Push only when the user explicitly asks for it.
