# Uptime Monitor

A lightweight, full-stack uptime monitor: register URLs, have the backend ping each one on
its own configurable interval, and watch up/down status and response times update live in
the dashboard.

## Stack

- **Backend:** Java 21, Spring Boot 3 (Web, Data JPA, Validation), PostgreSQL, Flyway migrations
- **Frontend:** Angular 18 (standalone components, Signals), Angular Material, RxJS polling
- **Infra:** Docker Compose (Postgres + Spring Boot API + Nginx-served Angular app)

## Architecture

```
┌─────────────┐      poll every 5s      ┌──────────────┐      /api/*      ┌─────────────┐
│   Browser   │ ───────────────────────▶│  Angular SPA │ ───(nginx proxy)▶│  Spring Boot │
└─────────────┘                          │ (nginx:80)   │                  │   API (8080) │
                                          └──────────────┘                  └──────┬───────┘
                                                                                    │
                                                          ┌─────────────────────────┼───────────┐
                                                          │  @Scheduled tick (5s)   │  JPA        │
                                                          │  checks monitors whose  │             │
                                                          │  interval has elapsed   ▼             │
                                                          │                  ┌─────────────┐      │
                                                          └─────────────────▶│  PostgreSQL │◀─────┘
                                                                             └─────────────┘
```

The backend does **not** run one scheduled job per URL. A single tick (default every 5s,
configurable via `APP_SCHEDULER_TICK_MS`) scans all registered monitors and dispatches an
async HTTP check for any whose own `checkIntervalSeconds` has elapsed since its last check.
This keeps the scheduler O(1) jobs regardless of how many URLs are registered, while still
letting each URL have its own cadence.

A check counts as **up** only on a 2xx response. Any non-2xx status code, timeout (5s), DNS
failure, or connection refusal is recorded as **down**, along with the error detail.

## 1-Line Setup

```bash
docker compose up --build
```

This starts three containers:

| Service    | URL                     | Notes                                  |
|------------|-------------------------|-----------------------------------------|
| frontend   | http://localhost:4200   | Angular app, served by nginx            |
| backend    | http://localhost:8080   | Spring Boot REST API                    |
| postgres   | localhost:5432           | `uptime` / `uptime` / `uptime_monitor`  |

Open **http://localhost:4200** once the containers are up.

## Testing Steps (verifying up/down detection)

1. Run `docker compose up --build` and open http://localhost:4200.
2. Click **Add URL** and register a known-healthy URL:
   - URL: `https://example.com`
   - Interval: `10` seconds (so you don't have to wait long for the first check)
3. Click **Add URL** again and register a URL that cannot resolve/connect, to simulate a
   dead service:
   - URL: `http://localhost:9999/does-not-exist` (nothing listens on that port inside the
     backend container)
   - Interval: `10` seconds
4. Within one scheduler tick (a few seconds), the table updates on its own (the UI polls
   every 5s):
   - `https://example.com` → green **UP** badge, status code `200`, a response time in ms.
   - the broken URL → red **DOWN** badge, status code `—`, and the row highlighted red.
5. You can also drive the API directly to see the same result without the UI:
   ```bash
   curl -X POST http://localhost:8080/api/monitors \
     -H "Content-Type: application/json" \
     -d '{"url": "https://example.com", "name": "example", "checkIntervalSeconds": 10}'

   curl -X POST http://localhost:8080/api/monitors \
     -H "Content-Type: application/json" \
     -d '{"url": "http://localhost:9999/does-not-exist", "name": "broken", "checkIntervalSeconds": 10}'

   curl http://localhost:8080/api/monitors
   ```

## Running Tests Locally (outside Docker)

Backend (requires JDK 21 + Maven, or use the Maven wrapper if you add one):

```bash
cd backend
mvn test
```

Frontend (requires Node 20+):

```bash
cd frontend
npm ci
npm test -- --watch=false --browsers=ChromeHeadless
```

## API Reference

| Method | Path                | Body / Params                                      | Description                        |
|--------|----------------------|-----------------------------------------------------|-------------------------------------|
| POST   | `/api/monitors`      | `{ url, name?, checkIntervalSeconds? }`             | Register a URL to monitor           |
| GET    | `/api/monitors`      | —                                                    | List monitors with latest status    |
| DELETE | `/api/monitors/{id}` | —                                                    | Stop monitoring a URL               |

`checkIntervalSeconds` defaults to `60` and is clamped between `10` and `3600`.

## Configuration

Environment variables read by the backend (set in `docker-compose.yml`):

| Variable                        | Default                                    | Purpose                          |
|----------------------------------|--------------------------------------------|-----------------------------------|
| `SPRING_DATASOURCE_URL`          | `jdbc:postgresql://localhost:5432/uptime_monitor` | Postgres JDBC URL           |
| `SPRING_DATASOURCE_USERNAME`     | `uptime`                                    | Postgres user                    |
| `SPRING_DATASOURCE_PASSWORD`     | `uptime`                                    | Postgres password                |
| `APP_CORS_ALLOWED_ORIGINS`       | `http://localhost:4200`                     | Allowed frontend origin(s)       |
| `APP_SCHEDULER_TICK_MS`          | `5000`                                      | How often the scheduler scans for due checks |

## Deployment Sketch

See [`infra/main.tf`](infra/main.tf) for a hypothetical, illustrative Terraform sketch (not
meant to be applied as-is — no remote state, simplified security groups).

The shape of it, mapped from the local Compose topology:

- **ECR** repositories for the `backend` and `frontend` images, built by the same
  Dockerfiles used locally.
- **ECS Fargate** service running the Spring Boot API behind an **ALB**, reading DB
  credentials from **Secrets Manager** instead of docker-compose environment variables.
- **RDS PostgreSQL** replacing the `postgres` container, in a private subnet.
- **Frontend**: either a second small Fargate service running the same nginx image, or
  (cheaper, since it's just static files) an **S3 + CloudFront** distribution, with the
  ALB or CloudFront routing `/api/*` to the backend target group.
- A **VPC** with public subnets for the ALB and private subnets for the ECS tasks and RDS
  instance.

For an MVP at this scale, this is deliberately not "production hardened" — no autoscaling
policies, no WAF, no multi-AZ RDS — just the minimal topology that mirrors docker-compose
in a way that could be grown into a production setup later.

## AI Collaboration

See [`AI_LOG.md`](AI_LOG.md) for the AI tooling used, representative prompts, and a course
correction made during development.
