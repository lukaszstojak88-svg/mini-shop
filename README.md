# Mini shop

[![CI](https://github.com/lukaszstojak88-svg/mini-shop/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/lukaszstojak88-svg/mini-shop/actions/workflows/ci.yml)

Educational/portfolio project: a small online shop built from Spring Boot microservices (`catalog-service`, `orders-service`), an Angular frontend and Keycloak (OIDC). It runs locally with docker-compose, on local Kubernetes (Docker Desktop) and on AWS EKS.

> Status: work in progress – see the [implementation plan](docs/implementation-plan.md).

## Stack

Java 25, Spring Boot 4.1, Spring Cloud OpenFeign, PostgreSQL 18 + Liquibase, Keycloak 26, Angular 22 + Angular Material, Docker, Helm, Terraform, GitHub Actions. Exact pinned versions: [project-spec.md §3](docs/project-spec.md#3-stack).

## Repository layout

| Path | Contents |
|---|---|
| `docs/` | Specifications (start with [project-spec.md](docs/project-spec.md)) |
| `services/` | Backend: Maven multi-module (`catalog-service`, `orders-service`) |
| `frontend/` | Angular application |
| `infra/local/` | Local environment: Postgres init, Keycloak realm |
| `infra/helm/` | Helm charts (local Kubernetes and EKS) |
| `infra/terraform/` | AWS infrastructure |
| `scripts/` | Helper scripts (smoke test, local Kubernetes) |

## Prerequisites

- JDK 25, Node.js 26 (LTS), Docker Desktop (with Docker Compose).
- Later phases: `jq` (smoke test), `kubectl` and `helm` (local Kubernetes), `terraform` and the AWS CLI (AWS).

## Git hooks

Versioned hooks in `.githooks/` – enable them once per clone:

```bash
git config core.hooksPath .githooks
```

| Hook | Checks |
|---|---|
| `pre-commit` | Blocks secrets and local-only files (`.env`, `*.pem`, `*.key`, `*.p12`, private keys in the diff, `.claude/settings.local.json`, `docs/pl/`, `session-logs/`); `spotless:check` when Java files under `services/` are staged |
| `commit-msg` | Conventional Commits subject `type(scope): summary`, at most 72 characters; no AI attribution (`Co-Authored-By: Claude`, "Generated with Claude Code"). Git's own merge/revert messages pass |
| `pre-push` | Rejects direct pushes to `main` (use a `develop` → `main` pull request); runs `./mvnw verify` when the pushed commits change `services/` – Docker must be running |

Fix the cause instead of skipping a hook with `--no-verify`. CI and branch protection on GitHub remain the final gate.

## Running the infrastructure

PostgreSQL and Keycloak (backend and frontend are added in steps 4.1 and 5.5).

Ports 5432 and 8081 must be free (stop other local projects using them first).

```bash
cp .env.example .env          # dev-only values
docker compose up -d --wait   # postgres + keycloak, waits until both are healthy
```

| What | Where |
|---|---|
| Keycloak admin console | http://localhost:8081 (credentials: `KEYCLOAK_ADMIN_*` in `.env`) |
| Realm `minishop` test users | `admin` / `admin` (role `ADMIN`), `user` / `user` (role `USER`) – dev-only |
| PostgreSQL | `localhost:5432`, databases `catalog`, `orders`, `keycloak` (one role per database) |

Verify (bash, values from `.env`):

```bash
set -a; . ./.env; set +a
TOKEN_URL=http://localhost:8081/realms/minishop/protocol/openid-connect/token

# service token of orders-service – must contain role SERVICE
curl -s -d grant_type=client_credentials -d client_id=orders-service \
  -d client_secret="$ORDERS_CLIENT_SECRET" "$TOKEN_URL"

# admin token via the dev-only smoke client – must contain role ADMIN, iss = http://localhost:8081/realms/minishop
curl -s -d grant_type=password -d client_id=minishop-smoke \
  -d username=admin -d password=admin "$TOKEN_URL"
```

Paste the `access_token` into a JWT decoder (or decode its payload with `base64`) to check `realm_access.roles` and `iss`.

Reset all data (the database init script and the realm import run again on the next start):

```bash
docker compose down -v
```

## Backend build and local run

```bash
cd services
./mvnw verify          # unit tests, integration tests (Testcontainers – Docker required), Spotless, JaCoCo
./mvnw spotless:apply  # format the code
```

Run `catalog-service` from the IDE or the command line against the docker-compose Postgres (bash, values from `.env`):

```bash
set -a; . ./.env; set +a
SPRING_DATASOURCE_PASSWORD="$CATALOG_DB_PASSWORD" SPRING_LIQUIBASE_CONTEXTS=dev SERVER_PORT=8082 \
  java -jar services/catalog-service/target/catalog-service-0.1.0-SNAPSHOT.jar
curl http://localhost:8082/actuator/health/readiness
```

`SPRING_LIQUIBASE_CONTEXTS=dev` loads 8 sample products (dev-only).

**TLS-inspecting antivirus / proxy (e.g. Avast HTTPS scanning):** Maven fails with `PKIX path building failed` because the JDK does not trust the antivirus root certificate. On Windows, point Java to the Windows certificate store: `MAVEN_OPTS=-Djavax.net.ssl.trustStoreType=Windows-ROOT` (user environment variable), or exclude `repo.maven.apache.org` from HTTPS scanning.
