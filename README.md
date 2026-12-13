# GitMind

**AI-powered GitHub repository intelligence and human-approved developer automation.**

Developed by **[Kartik Yadav Gurve](https://github.com/gurvekartik6)**

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.8-6DB33F?logo=springboot&logoColor=white)
![React](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-pgvector-4169E1?logo=postgresql&logoColor=white)
![LangGraph4j](https://img.shields.io/badge/LangGraph4j-1.8.20-334155)
![Gemini](https://img.shields.io/badge/Google-Gemini-4285F4?logo=google&logoColor=white)

[Overview](#overview) · [Features](#features) · [Architecture](#architecture) · [Getting started](#getting-started) · [API reference](#api-reference) · [Verification](#end-to-end-verification)

## Overview

Understanding an unfamiliar codebase often requires navigating multiple files, reading documentation, tracing dependencies and inspecting commit history. GitMind brings these activities into a single repository-aware workspace.

The application connects to GitHub using OAuth, retrieves authorized repository content, creates a semantic index using Gemini embeddings and PostgreSQL with pgvector, and answers questions with source references. A LangGraph4j planning workflow also helps developers prepare GitHub issues, branches and pull requests. External changes require explicit human approval.

GitMind is designed around three principles: evidence-based assistance, controlled automation and secure repository access.

## Features

| Module | Capabilities |
| --- | --- |
| Authentication | GitHub OAuth 2.0, session-based login, user profile and logout |
| Repository management | Discover, paginate, filter, connect and disconnect GitHub repositories |
| Code explorer | Browse source files, branches and commit history |
| Repository indexing | Asynchronous, bounded indexing with job progress and commit-pinned source retrieval |
| Semantic search | Retrieve relevant source chunks using cosine similarity and 768-dimensional embeddings |
| AI assistant | Repository summaries, source-grounded questions and answers, citations and saved history |
| Agent workspace | Gemini-assisted planning through LangGraph4j, editable operation drafts and allowlisted validation |
| Approval center | Explicit approval or rejection of issue, branch and pull request proposals |
| Activity log | Database-backed records of repository and automation activity |
| Settings | Inspect GitHub identity, granted OAuth scopes, AI configuration and write availability |

GitMind does not execute repository code or perform arbitrary shell commands. Its agent can propose only the supported GitHub operations.

## Technology stack

| Layer | Technology |
| --- | --- |
| Frontend | React 19.1.1, Vite 6.4.1, JavaScript, CSS |
| Backend | Java 21, Spring Boot 3.5.8, Spring MVC, Spring JDBC |
| Authentication | Spring Security, GitHub OAuth 2.0, PKCE, HTTP sessions |
| AI integration | Google Gemini REST API; configurable generation and embedding models |
| Agent orchestration | LangGraph4j Core 1.8.20 |
| Database | PostgreSQL, pgvector, Flyway, HikariCP |
| External integration | GitHub REST API |
| Build and runtime | Maven, npm, optional Docker Compose |

## Architecture

The backend is a modular Spring Boot monolith. The React frontend communicates with authenticated REST endpoints; credentials and provider tokens remain on the server.

```mermaid
flowchart TD
    U[Developer] --> UI[React workspace]
    UI --> API[Spring Boot REST API]
    API --> AUTH[Spring Security and identity]
    AUTH --> GH[GitHub OAuth and REST API]
    API --> REPO[Repository service]
    API --> IDX[Indexing service]
    API --> RAG[Search and AI assistant]
    API --> AG[LangGraph4j agent]
    REPO --> GH
    IDX --> GH
    IDX --> AI[Gemini API]
    RAG --> AI
    AG --> AI
    REPO --> DB[(PostgreSQL and pgvector)]
    IDX --> DB
    RAG --> DB
    AG --> REVIEW[Human approval service]
    REVIEW --> DB
    REVIEW --> GH
```

### Repository intelligence

```mermaid
flowchart LR
    A[Connected repository] --> B[Read commit-pinned source]
    B --> C[Filter and chunk files]
    C --> D[Gemini embeddings]
    D --> E[(pgvector index)]
    Q[Developer question] --> F[Query embedding]
    F --> E
    E --> G[Relevant source excerpts]
    G --> H[Gemini generation]
    H --> I[Answer and source citations]
```

Indexing is bounded by configurable file, byte and chunk limits. The service records job progress and replaces an existing index transactionally after successful processing. Searches are limited to the indexed source, rather than the entire repository.

### Agent and approval workflow

```mermaid
flowchart TD
    A[Developer goal] --> B[Gemini draft planning]
    B --> C[Validate allowlisted operation]
    C -->|Unsupported| D[No external action]
    C -->|Supported| E[Review editable draft]
    E --> F[Persist pending proposal]
    F --> G{Human decision}
    G -->|Reject| H[Rejected]
    G -->|Approve| I[Check ownership, scope and permissions]
    I --> J[Execute GitHub REST operation]
    J --> K[Record result and audit event]
```

LangGraph4j handles planning, validation and routing to the review boundary. The separate approval service persists proposals, claims execution atomically and records outcomes. It does not automatically retry external writes.

Supported operations:

- `CREATE_ISSUE` — create a GitHub issue with a title and description.
- `CREATE_BRANCH` — create a branch from an existing base branch.
- `CREATE_PULL_REQUEST` — open a pull request between existing branches.

## Project structure

```text
GitMind/
├── backend/
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/main/
│       ├── java/com/gitmind/
│       │   ├── BackendApplication.java
│       │   ├── auth/
│       │   ├── config/
│       │   ├── github/
│       │   ├── repository/
│       │   ├── ai/
│       │   ├── agent/
│       │   ├── workspace/
│       │   └── common/
│       └── resources/
│           ├── application.example.properties
│           ├── application.yml
│           └── db/migration/
├── frontend/
│   ├── src/
│   │   ├── api/
│   │   ├── components/
│   │   ├── hooks/
│   │   ├── pages/
│   │   └── App.jsx
│   ├── package.json
│   ├── vite.config.js
│   └── .env.example
├── compose.yaml
├── .gitignore
└── README.md
```

There is one Maven module at `backend/pom.xml`. The frontend is an independent npm project.

## Getting started

### Prerequisites

- JDK 21 and Maven 3.9+
- Node.js 22 and npm
- PostgreSQL with pgvector (Neon, a local installation or Docker)
- A GitHub OAuth application
- A Gemini API key for AI features

### 1. Clone the repository

```bash
git clone https://github.com/gurvekartik6/gitmind-java-springboot.git
cd gitmind-java-springboot
```

### 2. Configure PostgreSQL

**Option A — Neon (no Docker required)**

Create a database using [Neon](https://console.neon.tech/) and select its direct, non-pooled connection string. Run the following in the SQL editor for the chosen database:

```sql
CREATE EXTENSION IF NOT EXISTS vector;
```

Use a JDBC URL of the following form, with credentials configured separately:

```properties
spring.datasource.url=jdbc:postgresql://YOUR_NEON_HOST/gitmind_db?sslmode=require
spring.datasource.username=YOUR_DATABASE_USER
spring.datasource.password=YOUR_DATABASE_PASSWORD
```

**Option B — Local PostgreSQL or Docker**

A local PostgreSQL server must have pgvector installed before the extension can be enabled. Alternatively, copy the root `.env.example` to `.env`, set a strong `POSTGRES_PASSWORD`, and run:

```bash
docker compose up -d db
```

The included Compose configuration uses PostgreSQL 16 with pgvector on port 5432. If that port is occupied, choose an unused host port and update the JDBC URL. Preserve existing databases; use a fresh database for an incompatible migration history.

### 3. Create a GitHub OAuth application

Go to [GitHub Developer Settings](https://github.com/settings/developers) and register an OAuth App.

| Field | Local development value |
| --- | --- |
| Application name | GitMind |
| Homepage URL | `http://localhost:5173` |
| Authorization callback URL | `http://localhost:8080/login/oauth2/code/github` |

Keep the generated client secret private.

### 4. Configure the backend

From the repository root in Windows CMD:

```cmd
cd backend
copy src\main\resources\application.example.properties src\main\resources\application.properties
```

For macOS or Linux, use `cp src/main/resources/application.example.properties src/main/resources/application.properties`.

Edit the new local file and retain the template's remaining settings:

```properties
spring.application.name=gitmind
server.port=8080

# Database: replace with your own JDBC URL and credentials
spring.datasource.url=jdbc:postgresql://localhost:5432/gitmind_db
spring.datasource.username=postgres
spring.datasource.password=YOUR_DATABASE_PASSWORD

# Schema migrations
spring.flyway.enabled=true
spring.flyway.locations=classpath:db/migration
spring.flyway.validate-on-migrate=true
spring.flyway.baseline-on-migrate=false
spring.flyway.clean-disabled=true

# GitHub OAuth
spring.security.oauth2.client.registration.github.client-id=YOUR_CLIENT_ID
spring.security.oauth2.client.registration.github.client-secret=YOUR_CLIENT_SECRET
spring.security.oauth2.client.registration.github.scope=read:user
spring.security.oauth2.client.registration.github.redirect-uri=http://localhost:8080/login/oauth2/code/github
spring.security.oauth2.client.provider.github.user-name-attribute=id

# Frontend and local session
app.frontend-url=http://localhost:5173
server.servlet.session.timeout=30m
server.servlet.session.cookie.name=GITMIND_SESSION
server.servlet.session.cookie.http-only=true
server.servlet.session.cookie.secure=false
server.servlet.session.cookie.same-site=lax

# AI: enable only after configuring an available model and valid key
app.ai.enabled=false
app.ai.api-key=YOUR_GEMINI_API_KEY
app.ai.chat-model=gemini-3.5-flash-lite
app.ai.embedding-model=gemini-embedding-001

# Bounded indexing and external writes
app.index.max-files=40
app.index.max-file-bytes=64000
app.index.max-chunks=160
app.github.writes-enabled=false
```

Use [Google AI Studio](https://aistudio.google.com/) to obtain a Gemini API key and verify available models and quota. Set `app.ai.enabled=true` when ready. Model availability depends on the provider and account; changing the embedding model requires reindexing.

The current implementation uses direct Gemini REST calls, not Spring AI or JPA. Do not add obsolete `spring.ai.*` or `spring.jpa.*` settings.

### 5. Run the backend

From `backend/`:

```bash
mvn clean compile
mvn spring-boot:run
```

Alternatively, import `backend/pom.xml` in IntelliJ IDEA and run `com.gitmind.BackendApplication` using JDK 21.

Check [the health endpoint](http://localhost:8080/api/v1/health):

```json
{
  "status": "UP",
  "service": "GitMind",
  "apiVersion": "v1"
}
```

The startup route checker verifies 26 required controller mappings. Flyway initializes the schema before the index recovery service runs.

### 6. Run the frontend

Open another terminal at the repository root:

```bash
cd frontend
npm install
npm run dev
```

Open [http://localhost:5173](http://localhost:5173). Leave `VITE_API_URL` empty for the local Vite proxy. Restart Vite after changing its environment.

For a production build, run `npm run build`; output is written to `frontend/dist`.

## Usage

1. Sign in with GitHub and verify the account and granted scopes in Settings.
2. Open Repositories, find an authorized repository and connect it.
3. Open Explorer to inspect source files, branches and commits.
4. Enable AI, select the repository, review the consent notice and start indexing.
5. After indexing completes, generate a summary, search for relevant code or ask a repository question.
6. In Agent workspace, enter a goal or manually prepare an operation draft.
7. Review every proposed value before submitting it to Approvals.
8. Reject the proposal or explicitly approve an authorized write, then inspect Activity log and GitHub.

### Enable approved GitHub writes

GitHub writes are disabled by default. For testing on a public repository you control:

```properties
app.github.writes-enabled=true
spring.security.oauth2.client.registration.github.scope=read:user,public_repo
```

Restart the backend and sign in again. If GitHub does not grant the additional scope, revoke the application's previous authorization and reconnect. Confirm the actual granted scopes under Settings before approving any operation.

The `public_repo` scope applies broadly to public repositories; it is not restricted to one connected repository. Private repository access requires the broader `repo` scope. Use only permissions required for your workflow. A granular GitHub App integration is a future improvement.

## Database design

Flyway manages V1 and V2 migrations.

| Table | Responsibility |
| --- | --- |
| users | GitHub-linked identities |
| connected_repositories | Per-user repository connections and index metadata |
| code_chunks | Source excerpts, line ranges and vector(768) embeddings |
| index_jobs | Indexing status, progress and completion time |
| conversations | Questions, answers and source citations |
| approvals | Proposed operations, decisions and execution results |
| audit_events | User-level activity and operation records |

Repository records use internal UUIDs. A unique user/GitHub repository constraint prevents duplicate connections. A partial unique index prevents simultaneous active indexing jobs for the same repository.

## API reference

All protected endpoints require an authenticated session. State-changing requests require a valid CSRF token. Repository IDs in these paths are internal UUIDs.

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | `/api/v1/health` | Application health |
| GET | `/api/auth/login` | Redirect to GitHub OAuth |
| GET | `/api/auth/me` | Current user |
| GET | `/api/auth/csrf` | CSRF token |
| POST | `/api/auth/logout` | Logout |
| GET | `/api/v1/github/profile` | Live GitHub profile |
| GET | `/api/v1/github/repositories` | Paginated discovery |
| GET / POST | `/api/v1/repositories` | List or connect repositories |
| GET / DELETE | `/api/v1/repositories/{id}` | Inspect or disconnect |
| GET | `/api/v1/repositories/{id}/tree` | File tree |
| GET | `/api/v1/repositories/{id}/file` | Source file |
| GET | `/api/v1/repositories/{id}/branches` | Branches |
| GET | `/api/v1/repositories/{id}/commits` | Commits |
| GET / POST | `/api/v1/repositories/{id}/index` | Index status or start |
| POST | `/api/v1/repositories/{id}/summary` | Generate summary |
| POST | `/api/v1/repositories/{id}/search` | Semantic search |
| GET / POST | `/api/v1/repositories/{id}/chat` | History or question |
| POST | `/api/v1/agent/plan` | Generate operation draft |
| GET / POST | `/api/v1/approvals` | List or submit proposals |
| POST | `/api/v1/approvals/{id}` | Approve or reject |
| GET | `/api/v1/audit` | Activity log |
| GET | `/api/v1/settings` | Configured capabilities and granted scopes |

## End-to-end verification

Use a small public test repository you own, containing a README and a Java class with known behavior. Never use production repositories for initial write tests.

| Test | Expected outcome |
| --- | --- |
| Sign in and refresh the page | Session remains valid; /api/auth/me returns 200 |
| Discover and connect repository | Connection persists after refresh |
| Browse source, branches and commits | Results match GitHub |
| Index repository with consent | Job reaches COMPLETED; source chunks are persisted |
| Search for a known method | Relevant file and line range returned |
| Ask a question or generate summary | Response reflects source evidence |
| Reopen AI assistant | Saved questions are available |
| Generate issue draft and reject | REJECTED; no GitHub issue created |
| Approve a supported operation with write scope | Actual GitHub change and recorded result |
| Request unsupported operation | No external action |
| Repeat a resolved approval | Conflict or rejection, no duplicate execution |
| Logout and access protected endpoint | 401 Unauthorized |

Optional read-only database checks:

```sql
SELECT version, description, success
FROM flyway_schema_history ORDER BY installed_rank;

SELECT status, files_processed, chunks_processed
FROM index_jobs;

SELECT path, vector_dims(embedding) AS dimensions
FROM code_chunks;

SELECT operation, status FROM approvals;
```

The verification table describes expected behavior, not a published automated test report. Run these checks in the configured environment before relying on the application.

## Security and privacy

- OAuth tokens are kept server-side; browser authentication uses an HttpOnly session cookie.
- CSRF protection, CORS allowlisting, PKCE and session fixation protection are configured.
- Connected repository ownership and provider access are checked before protected operations.
- Scope validation uses normalized granted token scopes, not assumed permissions.
- External writes require enabled configuration, appropriate GitHub permissions and explicit approval.
- AI processing requires consent. Indexed source and queries are sent to Gemini; heuristic secret screening is not a guarantee against disclosure.
- Keep `application.properties`, local environment files, credentials and tokens out of version control. Rotate any previously exposed secret.
- For deployment, use HTTPS, secure cookies, managed secrets, backups, monitoring and a dedicated security review.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| 404 on login or health | Confirm backend port, application class and clean build; inspect startup route verification |
| 401 after refresh | Use localhost consistently, leave local Vite API URL empty, clear stale cookies once and sign in again |
| JDBC driver rejects URL | Use jdbc:postgresql:// with username and password in separate properties |
| vector extension unavailable | Install pgvector or use a compatible managed database such as Neon |
| Flyway checksum mismatch or missing index_jobs | Check compiled migration files and schema history; use a new database for incompatible legacy history |
| Gemini 400 / 403 / 404 | Check API key restrictions, enabled model and model access |
| Gemini 429 | Review provider quota and rate limits |
| Approval 403 | Check writes-enabled, actual granted scope and repository permissions |

Do not bypass migration validation or reset an existing database to resolve a startup error. If a GitHub write fails or remains EXECUTING after interruption, inspect GitHub before proposing a replacement.

## Deployment and future development

The frontend can be hosted as a static Vite build and the backend as a Spring Boot JAR or container. Use a same-site frontend/API arrangement for cookie-based authentication, set the actual OAuth callback and frontend URL, and supply secrets through environment variables. Keep one backend instance initially because HTTP sessions and indexing workers are process-local.

Current limitations and planned improvements:

- Granular GitHub App authorization and durable session storage.
- Distributed indexing workers, scalable indexing and incremental updates.
- Durable agent checkpoint/resume and richer developer automation.
- Streaming responses, multi-turn conversational memory and improved source visualization.
- Automated integration testing, CI/CD and production security hardening.

The current agent graph ends at the review boundary; it does not implement durable graph resumption, arbitrary code editing, commit creation or PR merging. A production deployment and full live integration test suite have not been independently verified.

## Developer

**Kartik Yadav Gurve**  
Developer of GitMind — a full-stack repository intelligence and developer automation project.

GitHub: [@gurvekartik6](https://github.com/gurvekartik6)

---

GitMind — Understand repositories. Ask with context. Automate with approval.
