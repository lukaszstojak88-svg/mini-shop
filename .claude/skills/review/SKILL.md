---
name: review
description: Review the current uncommitted changes with the project's reviewer agent – specification compliance (scope, contracts, security) and code quality (patterns, correctness, tests). Use when the user types /review or asks for a review of the current changes outside the /step workflow.
argument-hint: "[step id, e.g. 2.3]"
---

# /review [step-id]

Read-only. Nothing is changed by this skill.

## Workflow
1. **Scope of the review** – check `git status`. If there are no uncommitted changes, tell the user and stop. Note which areas changed (services, frontend, infra, docs, `.claude`).
2. **Run `reviewer`** with:
   - the step id, so it reads the step's Load, Scope and Acceptance from `docs/implementation-plan.md`; or "no step" – it then checks the changes against the specifications covering the changed areas and skips the acceptance check;
   - the list of changed files and any focus the user asked for.
3. **Report** (in Polish, for the user): the verdict in one line, findings grouped by severity (blocker → major → minor → nit) with `file:line`, problem and suggested fix, and the build/test result.
4. **Next step** – do not apply fixes. Offer to apply the chosen findings; if the user agrees, make the changes and run `/verify` for the affected area.
