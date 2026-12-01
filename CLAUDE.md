# Mini shop – instructions for Claude Code

1. Before any work, read `docs/project-spec.md` (source of truth: scope, stack, rules, specification map).
2. Load the other specifications (`docs/*-spec.md`) **only when they concern the functionality being implemented** – the "Specification map" table in `project-spec.md` says which ones and when.
3. Work plan: `docs/implementation-plan.md`. One step = one coherent change. Do not go beyond the scope of the step.
4. Every step (and every larger change) starts with a plan and questions about anything unclear. Do not write code or change files until the user approves the plan.
5. Code and process rules (the "Rules" section in `project-spec.md`) always apply: clean code, good practices, YAGNI.
6. If a specification is ambiguous, incomplete or contradicts the state of the code – **ask, don't guess**.
7. After finishing a step: build and tests green, mark the step in `docs/implementation-plan.md`, update the specification if a contract changed.
8. Do not commit or push without an explicit request from the user. Commits:
   - never add Claude as an author or co-author (no `Co-Authored-By` trailer, no "Generated with Claude Code" lines);
   - consistent, concise messages: Conventional Commits (`type(scope): summary`), imperative mood, English, summary ≤ 72 characters; an optional body only with short bullet points explaining the "why".
   - git hooks in `.githooks/` (`core.hooksPath`) enforce this: `commit-msg` checks the message, `pre-commit` blocks secrets and checks Java formatting, `pre-push` blocks pushes to `main` and runs the `services` build. Never bypass them with `--no-verify` – fix the cause.
9. Modules marked as **optional** (currently: Elastic Stack – `docs/observability-spec.md`; Prometheus + Grafana – `docs/monitoring-spec.md`; steps `O.*` in the plan) **are not implemented** until the user explicitly asks for it.
10. Plan steps are run with `/step <id>` (`.claude/skills/step/SKILL.md`), which delegates to the agents in `.claude/agents/` (`step-planner`, domain implementers, `reviewer`). The approval gate from rule 4 stays with the main session. Other project skills: `/review` (the reviewer on the current changes), `/verify` (build and tests per changed area – the single source of build commands), `/commit` (commits per rule 8). `/sync-pl` (updates `docs/pl/`) is a local, optional skill – git-ignored like `docs/pl/`, so it may be missing in a fresh clone.
11. The English documents are authoritative. Polish versions in `docs/pl/` are reference copies – do not load them while working (except when running the local `/sync-pl` skill).
