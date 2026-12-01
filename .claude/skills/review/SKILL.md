---
name: review
description: Review the current uncommitted changes with both project reviewers in parallel – spec-reviewer (scope, contracts, security, build) and code-reviewer (code quality, patterns, correctness, tests) – and merge their reports. Use when the user types /review or asks for a review of the current changes outside the /step workflow.
argument-hint: "[step id, e.g. 2.3]"
---

# /review [step-id]

Read-only. Nothing is changed by this skill.

## Workflow
1. **Scope of the review** – check `git status`. If there are no uncommitted changes, tell the user and stop. Note which areas changed (services, frontend, infra, docs, `.claude`).
2. **Context**
   - With a step id: pass it to both reviewers so they read the step's Load, Scope and Acceptance from `docs/implementation-plan.md`.
   - Without a step id: tell `spec-reviewer` there is no step – it checks the changes against the contracts of the specifications that cover the changed areas (use the "Specification map" in `docs/project-spec.md`) and skips the acceptance-criteria check.
3. **Run both agents in parallel** – `spec-reviewer` and `code-reviewer`, each with: the step id (or "no step"), the list of changed files, and any focus the user asked for.
4. **Merge the reports** (in Polish, for the user):
   - both verdicts in one line each;
   - findings grouped by severity (blocker → major → minor → nit), each with `file:line`, problem and suggested fix; when both reviewers report the same issue, show it once;
   - build/test results reported by the reviewers.
5. **Next step** – do not apply fixes. Offer to apply the chosen findings; if the user agrees, make the changes and run `/verify` for the affected area.
