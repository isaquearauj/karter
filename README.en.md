# Karter

**Full-stack web management platform for car rental agencies** — end-to-end control over customers, fleet inventory, vehicle availability, rentals, returns, financial ledger, and operational KPIs, backed by session-based authentication, role-based access control, and a production-ready deployment pipeline.

[Português](README.md) | **English**

[![Live Demo](https://img.shields.io/badge/Live_Demo-Online-16A34A?logo=vercel&logoColor=white)](https://karter-tau.vercel.app)
[![CI](https://github.com/isaquearauj/karter/actions/workflows/ci.yml/badge.svg)](https://github.com/isaquearauj/karter/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 4](https://img.shields.io/badge/Spring_Boot-4.1-6DB33F?logo=springboot&logoColor=white)
![React 19](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=111827)
![TypeScript](https://img.shields.io/badge/TypeScript-Strict-3178C6?logo=typescript&logoColor=white)
![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL-17-4169E1?logo=postgresql&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-2563EB.svg)](LICENSE)

---

## Overview

**Karter** unifies the daily operations and financial oversight of a car rental agency in a single web application: customer and fleet records, instant vehicle availability lookup, contract creation, automated return pricing (on-time, early, or overdue), transactional revenue posting, and executive KPI tracking.

The project started as a team effort for a **Software Engineering & Processes** university course, run with **Scrum**, user-story backlogs, and pull-request code reviews. Once the academic backlog was complete, it was hardened into a production-ready platform featuring `HttpOnly` session authentication with SPA CSRF protection, role-based access control (`ADMIN` and `FUNCIONARIO`), user management, multi-stage Docker builds, an automated demo environment, and a GitHub Actions CI pipeline.

![Karter KPI dashboard — fleet occupancy rate, active and overdue rentals, financial summary, and 6-month chart](docs/screenshots/painel.png)
*Executive dashboard displaying fleet occupancy rate, active/overdue rentals, period net balance, and 6-month revenue vs. expense trends.*

---

## Demo & Credentials

**Try the live demo:** [https://karter-tau.vercel.app](https://karter-tau.vercel.app) *(hosted on **Vercel** + **Render** + **Neon**; API docs on [Swagger UI](https://karter-api.onrender.com/swagger-ui.html))*

Karter runs with a dedicated demo profile (`SPRING_PROFILES_ACTIVE=prod,demo` + `VITE_DEMO_MODE=true`), offering one-click demo sign-in, public self-registration (`FUNCIONARIO`), and automatic daily resets. See the full deployment guide in [docs/deploy.md](docs/deploy.md) *(in Portuguese)*.

### Demo & Local Development Accounts

| Role | Email | Password | Scope |
| --- | --- | --- | --- |
| **Administrator (`ADMIN`)** | `admin@karter.dev` | `karter123` | Full access, including KPI Dashboard, Financial Ledger, and User Management |
| **Staff (`FUNCIONARIO`)** | `funcionario@karter.dev` | `karter123` | Day-to-day operations: Customers, Vehicles, Fleet Availability, Rentals, and Returns |

> **Demo environment notes (`demo` profile):**
> - Sample data is automatically reset every day at **03:00 BRT (06:00 UTC)** to keep the sandbox clean.
> - On **Render's free tier**, the API container spins down after ~15 minutes of inactivity; the first request after idle takes roughly **50 seconds** (*cold start*) while the container wakes up.

---

## Screenshots

| Login screen (with quick demo sign-in) | Rentals & returns management |
| :---: | :---: |
| ![Login screen with quick demo access](docs/screenshots/login.png) | ![Rentals and returns management](docs/screenshots/locacoes.png) |
| **Financial control (revenues, expenses & balance)** | **User management & role-based access control** |
| ![Financial control — revenues, expenses, and balance](docs/screenshots/financeiro.png) | ![User management and role-based access control](docs/screenshots/usuarios.png) |

---

## Features

- **KPI Dashboard (`ADMIN`):** fleet occupancy rate, vehicle breakdown by status, active and overdue rentals, period revenues, expenses, net result, and a 6-month comparative chart.
- **Customers:** full CRUD and paginated search with uniqueness enforcement on national ID (`CPF`) and email (both at the service layer and via database constraints).
- **Vehicles:** fleet catalog with category (`Econômico`, `Hatch`, `Sedan`, `SUV`, `Utilitário`) and status (`Disponível`, `Alugado`, `Em manutenção`) filters, plus unique license plate validation.
- **Fleet Availability:** dedicated lookup screen to quickly find available vehicles filtered by category, model, or license plate.
- **Rentals & Returns:** contract creation with daily-rate snapshotting, overdue tracking, filterable history, and return processing that automatically calculates the final charge (on-time, early, or overdue with late fees/extra days) and sets the vehicle back to `Disponível`.
- **Financial Ledger (`ADMIN`):** manual revenue and expense entries by category, period totals and net balance, plus transactional automatic revenue generation whenever a rental is returned (protected from manual deletion).
- **Authentication, RBAC & User Management (`ADMIN` / `FUNCIONARIO`):** session login, self-service password change, role enforcement across API routes and UI navigation, and an admin console to create, edit, deactivate users, and reset passwords.

---

## Architecture & Engineering Decisions

```mermaid
flowchart LR
    BROWSER["Browser\n(React 19 SPA)"]
    PROXY["Same-Origin Proxy\nVercel / Nginx / Vite\n(/api/*)"]
    API["Spring Boot 4 (Java 21)\nSecurity + Domain Modules\n+ Actuator"]
    DB[("PostgreSQL 17\n+ Flyway")]

    BROWSER -- "HTTPS + HttpOnly Cookie\n+ X-XSRF-TOKEN" --> PROXY
    PROXY -- "REST / JSON" --> API
    API -- "Spring Data JPA / JDBC" --> DB
```

Complete UML diagrams (**class**, **component**, and **deployment**) are maintained in [docs/diagramas/README.md](docs/diagramas/README.md).

### Key Technical Decisions

- **`HttpOnly` Sessions + SPA CSRF over JWTs in `localStorage`:** frontend and backend are served under the same origin through a reverse proxy (Vite in dev, Nginx in Docker Compose, Vercel rewrites in the cloud). Session IDs live in `HttpOnly`, `SameSite=Lax` (and `Secure` under HTTPS) cookies—eliminating XSS token theft, enabling true server-side revocation, and rotating both the session ID and CSRF token (`XSRF-TOKEN` / `X-XSRF-TOKEN`) on login, logout, and password changes.
- **Instant Session Revocation Without Shared In-Memory State:** the `usuario` table tracks a `versao_sessao` counter incremented whenever an admin deactivates an account, changes a user's role, or resets a password. `ValidacaoSessaoFilter` checks this version on every authenticated request and immediately invalidates stale sessions with `401`.
- **Defense-in-Depth Authentication:** passwords are stored exclusively as BCrypt hashes with constant-time verification to prevent account enumeration via response content or timing, explicit enforcement of BCrypt's 72-byte UTF-8 ceiling, brute-force protection backed by a fixed-capacity `O(1)` LRU cache to prevent OOM attacks (returning `429` for 15 minutes after 5 consecutive failures), and standardized **RFC 9457 Problem Details** error responses across the entire API.
- **Domain & Financial Integrity:** every rental snapshots the vehicle's `valorDiaria` at pickup so historical contracts remain accurate even if fleet pricing changes later. Returning a vehicle computes the final amount (on-time, early, or overdue), releases the vehicle, and records a linked automatic revenue entry inside the same database transaction—protected against manual deletion.
- **Vertical Modular Architecture & Strict Design System:** code is organized by business capability and mirrored across `backend/src/main/java/br/com/karter/<module>` and `frontend/src/features/<module>`, enforcing strict `Controller → Service → Repository` boundaries and DTO-only (`record`) API contracts. The UI is built exclusively from reusable primitives (`PageHeader`, `DataTable`, `FormModal`, `ConfirmDialog`) and CSS design tokens with zero hardcoded colors.
- **Real PostgreSQL Test Suite in CI:** **269 automated tests** run on every pull request in GitHub Actions—**147 backend tests** (JUnit 5, Mockito, and **Testcontainers PostgreSQL 17** integration tests covering Flyway migrations, unique constraints, security rules, and domain workflows) and **122 frontend tests** (Vitest and Testing Library), alongside strict TypeScript checking (`tsc`) and linting (`oxlint`).

---

## Tech Stack

| Layer | Technologies |
| --- | --- |
| **Backend** | Java 21, Spring Boot 4.1 (Web MVC, Security, Data JPA, Validation, Actuator), Flyway, springdoc OpenAPI (Swagger UI) |
| **Database** | PostgreSQL 17, versioned Flyway migrations (`ddl-auto: validate`) |
| **Frontend** | React 19, TypeScript, Vite 8, Tailwind CSS v4, shadcn/ui (Radix UI), React Router, TanStack Query, React Hook Form, Zod |
| **Infra / DevOps** | Docker (non-root multi-stage builds), Docker Compose, Nginx 1.27, GitHub Actions CI, Render Blueprint (`render.yaml`), Vercel (`frontend/vercel.json`) |
| **Quality & Testing** | JUnit 5, Mockito, Testcontainers PostgreSQL, Vitest, Testing Library, `oxlint`, TypeScript `tsc -b` |

---

## Getting Started

### Option A — Full Stack with Docker (Production / Demo)

Prerequisites: Docker with Compose v2.

```bash
# 1. Create the environment file from the template and configure credentials
cp .env.prod.example .env.prod

# 2. Build and start PostgreSQL, API, and Nginx (frontend + /api reverse proxy)
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build

# 3. Verify the API health check
curl -fsS http://localhost:8081/actuator/health
```

The application is served at `http://localhost:8081` (or the port configured via `WEB_PORT`). For HTTPS, `COOKIE_SECURE`, and cloud hosting instructions, see [docs/deploy.md](docs/deploy.md).

### Option B — Local Development

Prerequisites: JDK 21+, Node 24 (`.nvmrc`), pnpm (`corepack enable`), and Docker. No `.env` file is required.

```bash
# 1. Start local PostgreSQL (127.0.0.1:5432)
docker compose up -d

# 2. Start the API at http://localhost:8080 (Swagger UI at /swagger-ui.html)
cd backend
./mvnw spring-boot:run

# 3. In another terminal, start the frontend at http://localhost:5173
cd frontend
pnpm install
pnpm dev
```

> On Windows, use `.\mvnw.cmd` instead of `./mvnw`. The API runs under the `dev` profile, automatically seeding sample data and the `admin@karter.dev` and `funcionario@karter.dev` accounts (password `karter123`) when tables are empty. For troubleshooting and optional settings, see [docs/configuracao.md](docs/configuracao.md).

### Tests & Quality Checks

```bash
# Backend (unit + Testcontainers PostgreSQL integration tests — requires Docker)
cd backend && ./mvnw test

# Frontend (typecheck, lint, and component/hook tests)
cd frontend && pnpm typecheck && pnpm lint && pnpm test
```

---

## Technical Documentation

Detailed project documentation is maintained in Portuguese inside `docs/`:

- [Documentation Index](docs/README.md) — architecture, database, backend, frontend, and testing standards
- [UML Diagrams](docs/diagramas/README.md) — class, component, and deployment diagrams in Mermaid
- [Security Standards](docs/seguranca.md) — session auth, SPA CSRF, RBAC, brute-force protection, and LGPD privacy rules
- [REST API Contract](docs/api.md) — endpoint conventions, pagination, DTOs, and Problem Details (RFC 9457)
- [Design System](docs/design-system.md) — color/typography tokens and reusable UI blocks
- [Local Setup Guide](docs/configuracao.md) — prerequisites, step-by-step setup, and troubleshooting
- [Deployment Guide](docs/deploy.md) — production Docker Compose and free cloud demo (Neon + Render + Vercel)

---

## Team & Project History

Karter's core domain was built collaboratively during the **Software Engineering & Processes** course using **Scrum**, user-story sprints, and pull-request reviews:

- **Isaque Araújo Gonçalves** — [@isaquearauj](https://github.com/isaquearauj)
- **Vitor Dias Oliveira** — [@vitor-oliveira474](https://github.com/vitor-oliveira474)
- **Adriano Ferro** — [@Adriano-Ferro](https://github.com/Adriano-Ferro)

### Delivery Timeline

| Phase | Highlights | Status |
| --- | --- | --- |
| **Scrum Backlog (Team)** | Customers (`SCRUM-11`) and Vehicles (`SCRUM-12`) CRUD, Fleet Availability (`SCRUM-13`), Rental Creation (`SCRUM-37–SCRUM-44`), Automated Return Pricing (`SCRUM-15`), Rental History & Overdue Tracking (`SCRUM-18`), Financial Ledger & Automatic Revenue (`SCRUM-16`), KPI Dashboard (`SCRUM-17`) | Completed |
| **Production & Portfolio Evolution** | `HttpOnly` session auth + SPA CSRF, RBAC (`ADMIN` / `FUNCIONARIO`), instant session revocation via `versao_sessao`, brute-force protection, User Management, multi-stage Dockerfiles + `docker-compose.prod.yml`, `demo` profile with daily auto-reset, Render/Vercel deploy setup, and GitHub Actions CI | Completed |

---

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.
