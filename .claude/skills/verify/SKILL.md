---
name: verify
description: Run the build and tests for the areas of the repository that changed (services, frontend, Helm, Terraform, docker-compose) and report the results. Single source of build commands for the project. Use when the user types /verify, asks to "run the build/tests", or before marking a step done.
argument-hint: "[services|frontend|helm|terraform|compose|all]"
---

# /verify [area]

Single source of truth for build commands. Agents in `.claude/agents/` read this file instead of keeping their own copies. The git hooks in `.githooks/` (`pre-commit`: `spotless:check`, `pre-push`: the `services` command) and CI mirror the commands below – change them together.

## 1. Choose the areas
- With an argument: run that area (`all` = every area that exists in the repository).
- Without an argument: detect areas from `git status --porcelain` (modified, staged and untracked files).
- An area whose directory is missing or holds only `.gitkeep` (e.g. `frontend/` before step 5.1, `infra/terraform/` before phase 7) is skipped with a note – that is not a failure.

## 2. Commands per area

| Area | Changed paths | Command (from the repository root) |
|---|---|---|
| `services` | `services/**` | `cd services && ./mvnw verify` – Spotless check, unit tests, integration tests (Testcontainers, Docker must run), JaCoCo thresholds. One module only: `./mvnw -pl <module> verify` |
| `frontend` | `frontend/**` | `cd frontend && npm run lint && npm test && npm run build` – no warnings allowed |
| `helm` | `infra/helm/**` | `helm lint infra/helm/<chart>` for each changed chart; additionally with `-f values-local.yaml` / `-f values-dev.yaml` when the file exists |
| `terraform` | `infra/terraform/**` | `terraform fmt -check -recursive infra/terraform`, then `terraform validate` in each changed `envs/*` (run `terraform init -backend=false` first if `.terraform/` is missing) |
| `compose` | `docker-compose.yml`, `.env.example`, `infra/local/**` | `docker compose config -q` |

Formatting failures in `services`: run `./mvnw spotless:apply` only if the user asked to fix them; otherwise report.

Never run anything that changes infrastructure (`terraform apply/destroy`, `helm install/upgrade` against a cluster) – that is not verification.

## 3. Report
For each area: the command, the result (pass/fail), test counts (from the Maven/Karma/Vitest summary or `target/failsafe-reports/failsafe-summary.xml`), and on failure a short excerpt of the relevant log lines (not the whole log). Summarize skipped areas in one line.
