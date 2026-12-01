---
name: step
description: Run one step of docs/implementation-plan.md end to end with the project's specialized agents – plan, user approval, implementation, review, build, marking the step. Use when the user types /step <id> (e.g. /step 2.3) or asks to implement a plan step.
argument-hint: <step id, e.g. 2.3>
---

# /step <id>

Runs step `$ARGUMENTS` of `docs/implementation-plan.md`. The main session orchestrates; agents in `.claude/agents/` plan, implement and review. Agents cannot talk to the user, so every question and the approval gate stay in the main session.

## Step → implementing agent

| Steps | Agent |
|---|---|
| 1.1, 4.1, 5.5, 6.2 | `platform-dev` |
| 2.1–2.4, 3.1–3.4 | `backend-dev` |
| 5.1–5.4 | `frontend-dev` |
| 6.1, 7.1–7.8, CI-only steps (e.g. 2.2a) | `cloud-dev` |
| `O.*` | no agent yet – optional modules; stop and ask the user (CLAUDE.md rule 9) |

A step not in the table (e.g. 0.1, or a custom change): ask the user which agent fits, or do it in the main session.

## Workflow

1. **Context** – read the step's section in `docs/implementation-plan.md` (Load, Scope, Acceptance, Prompt). If the step is already marked `[x]`, or a previous step is not done, tell the user and ask before continuing. For `O.*` steps, require an explicit request to enable the optional module.
2. **Plan** – run `step-planner` with: the step id, its Load list, its Prompt, and any extra instructions from the user. Do not plan in the main session.
3. **Approval gate** – show the plan to the user (in Polish), ask the open questions with AskUserQuestion, and wait for approval. Nothing is changed before the user approves (CLAUDE.md rules 4 and 6).
4. **Implementation** – run the implementing agent with: step id, approved plan, the user's answers and the Load list. It runs `/verify` for its areas and reports the result with the build fingerprint. If it returns questions or deviations, bring them to the user before continuing.
5. **Review** – run `reviewer` (specification compliance and code quality) with the step id and the implementer's report (including the build result and fingerprint – the reviewer reuses it instead of rebuilding). Send its **blocker** and **major** findings back to the implementing agent in one batch (resume it with SendMessage); it fixes them, re-runs `/verify` and reports the touched files and the new fingerprint.
   - **Round 2** (only if round 1 had blocker/major findings): resume `reviewer` with the list of findings and the touched files; it confirms each finding is resolved and reviews only the fix diff, not the whole step again.
   - At most 2 rounds; after that, show the remaining issues to the user and let them decide. **Minor** and **nit** findings are not sent back – list them for the user.
6. **Close** – confirm the final build is green: reuse the last reported result when its fingerprint matches the current tree; run `/verify` only if something changed since, mark the step `[x]` in `docs/implementation-plan.md`, and give the user a short summary: what changed, build/test results, the review verdict (with remaining minor/nit findings), specification changes. Remind the user that the local `/sync-pl` skill (if present) updates the Polish copies when English documents changed, and that `/commit` prepares the commit. **Do not commit or push** unless the user asks.

## Guardrails
- AWS steps (7.x): no `terraform apply`/`destroy` or deployments without the user's explicit approval; show `plan` and cost summary first.
- Never load `docs/pl/`.
- Keep the step's scope; anything extra is a question to the user.
