---
name: verify
description: Run the build and tests for the areas of the repository that changed (services, frontend, Helm, Terraform, docker-compose) and report the results. Single source of build commands for the project. Use when the user types /verify, asks to "run the build/tests", or before marking a step done.
argument-hint: "[services|frontend|helm|terraform|compose|all]"
---

# /verify [area]

Single source of truth for build commands. Agents in `.claude/agents/` read this file instead of keeping their own copies. The git hooks in `.githooks/` (`pre-commit`: `spotless:check`, `pre-push`: the `services` command) and CI mirror the commands below – change them together.

## 0. Environment (check before building)
- **Maven TLS on the Windows dev machine:** antivirus HTTPS scanning (Avast) re-signs certificates, so Java fails with `PKIX path building failed`. Claude's bash may not inherit the user's `MAVEN_OPTS`; before `./mvnw` run:
  `case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) export MAVEN_OPTS="${MAVEN_OPTS:--Djavax.net.ssl.trustStoreType=Windows-ROOT}";; esac`
  (keeps an existing value; no effect on Linux/CI).
- **Docker must be running** – integration tests use Testcontainers; `compose` checks need the daemon.
- **Ports 5432 and 8080–8083** may be taken by another local stack (e.g. the user's `mini-iam` project). Report it – never stop other projects without the user's consent.
- **Logs:** write long outputs to `$TEMP`, never to relative paths such as `../..` (they end up outside the repository).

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

End the report with the **build fingerprint** of the tree that was built, so later readers can tell whether the result is still fresh (same fingerprint = no change since the build):
`echo "$(git rev-parse --short HEAD) $(git status --porcelain | sha1sum | cut -c1-12)"`
