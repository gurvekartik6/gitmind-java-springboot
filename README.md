# GitMind — repository intelligence workspace

GitMind connects a GitHub OAuth account to a React workspace backed by Java 21, Spring Boot, PostgreSQL and pgvector. It reads repository metadata and source, builds a bounded semantic index with Gemini, answers repository questions with source references, and supports a constrained GitHub operation planning and approval workflow.

## Repository layout

```text
GitMind/
├── backend/
│   ├── pom.xml
│   └── src/
│       └── main/
│           ├── java/com/gitmind/
│           └── resources/
├── frontend/
├── .gitignore
├── compose.yaml
└── README.md
```

The checkout directory is the project root. There is only one Maven module, at `backend/pom.xml`. The directory `backend/src/main/java/com/gitmind/` is the Java package path, not a nested Maven project. The frontend is independently built from `frontend/package.json`. Docker build files and safe environment examples are retained beside their corresponding modules.

In IntelliJ IDEA, open the checkout root and import only `backend/pom.xml` as a Maven project. Remove stale module registrations from Project Structure if upgrading an older local checkout. Do not generate a new Maven project under `backend/` or move Java files out of their package hierarchy.

## What is included

- GitHub OAuth login with PKCE, session fixation protection, HttpOnly cookies, CSRF, CORS and sanitized problem responses.
- Repository discovery with GitHub Link-header pagination; persistent per-user connections, disconnection, repository metadata, branches, commit history, file tree and UTF-8 source viewer.
- PostgreSQL migrations for users, repositories, vector chunks, index jobs, conversations, approvals and audit events.
- Bounded asynchronous indexing with progress, commit-pinned source collection, basic secret screening, batch Gemini embeddings, transactional index replacement and restart recovery.
- Semantic search with cosine similarity, repository summaries, source-grounded answers and persisted question/answer history.
- AI planning and manual proposals for issues, branches and pull requests; validated payloads, explicit approval, atomic execution claim and recorded outcomes. GitHub writes are disabled by default.
- Responsive React pages and components, loading and error states, retry controls, local API configuration and reduced-motion styling.

## Prerequisites

- JDK 21, Maven 3.9+, Node.js 22 (or a supported Vite Node release), npm.
- PostgreSQL 16 with the `vector` extension installed, or Docker Compose.
- A GitHub OAuth application. A Gemini API key is optional for repository-only use.

This archive uses Maven rather than bundling a wrapper binary. It deliberately contains no test source files, build outputs, dependencies, private keys, or populated application.properties.

## Local setup (Windows CMD)

Extract the archive to a new directory. Do not overwrite the only copy of an existing project or database. The archive is a clean source replacement, not a Git history export.

### 1. Database

For Docker, from the GitMind directory:

```cmd
copy .env.example .env
notepad .env
docker compose up -d db
```

Set `POSTGRES_PASSWORD` to a strong local password. Alternatively, create a fresh `gitmind_db` in your PostgreSQL server and ensure the role can create the `vector` extension. Use a new database name if your previous GitMind database already contains Flyway history or other application tables. The migrations target a fresh schema; do not blindly baseline or reset an existing database.

### 2. GitHub OAuth

Create or update an OAuth app at https://github.com/settings/developers:

- Homepage: `http://localhost:5173`
- Callback: `http://localhost:8080/login/oauth2/code/github`

Rotate any client secret that was previously committed or exposed.

### 3. Backend

```cmd
cd backend
copy src\main\resources\application.example.properties src\main\resources\application.properties
notepad src\main\resources\application.properties
mvn clean package
mvn spring-boot:run
```

Fill in PostgreSQL credentials and GitHub client ID/secret in the ignored local file. The backend defaults to OAuth `read:user`; public repository reads do not require broad write scopes. AI is optional: set `app.ai.api-key` to your own key and `app.ai.enabled=true` to use the configured Gemini models. Model availability and quota depend on your Google account. Leave writes disabled unless you explicitly want to permit GitHub changes.

### 4. Frontend (separate terminal)

```cmd
cd frontend
npm install
npm run build
npm run dev
```

Open http://localhost:5173. The default API URL is `http://localhost:8080`; to change it, copy `.env.example` to `.env.local` and edit `VITE_API_URL`. Frontend environment values are public, so never put credentials there. `npm install` generates the lockfile; review and commit it for reproducible builds. No lockfile is included because dependency downloads were unavailable during archive creation.

## Local session and reload verification

Use `http://localhost:5173` consistently (do not mix localhost and 127.0.0.1). Leave `VITE_API_URL` empty locally so Vite proxies API and OAuth initiation requests to port 8080. The registered GitHub callback stays `http://localhost:8080/login/oauth2/code/github`. Use HTTP-only cookies, SameSite=Lax and Secure=false only for local HTTP. After changing Vite config or environment, restart Vite. Clear old localhost site cookies once, then sign in. The backend logs "GitHub OAuth session established" on a successful callback; the Network panel should show 200 for /api/auth/me after login and refresh. A 401 before sign-in or after logout is expected; after login inspect whether the browser sends GITMIND_SESSION (never share its value). The backend stores sessions in memory: restarting the backend or reaching the session timeout requires login again. The frontend does not store OAuth tokens and does not treat network or server failures as sign-out.

## Database startup troubleshooting

If startup fails with PostgreSQL `relation "index_jobs" does not exist`, the connection may be healthy but the schema is not ready. `IndexService` explicitly depends on the Spring Boot Flyway initializer so recovery runs after migrations. Flyway must remain enabled; configure `spring.flyway.locations=classpath:db/migration`. A local application.properties overrides shared YAML defaults.

The original V1/V2 migrations are preserved without checksum changes. Check that they are present in `backend/target/classes/db/migration` after a clean compile. In the configured PostgreSQL database, run `SELECT current_database(), current_schema();` and `SELECT to_regclass('index_jobs');`. A null table result means the table is not visible in the current search path. If Flyway history exists, inspect it for successful V1 and V2 migrations. For a legacy GitMind database with incompatible migration history, use a new empty database (for example gitmind_v2) with pgvector available and update only the database name in local configuration. Keep the old database intact. Do not disable validation, baseline an unknown schema, edit migration checksums, or run Flyway clean to bypass an error.

## Diagnose a local login 404

Start Maven from the checkout root: `mvn -f backend/pom.xml clean spring-boot:run`. The startup log must report `GitMind API routes verified: 26 required mappings registered`. Check `curl -i http://localhost:8080/api/v1/health`; the JSON must include `"service":"GitMind"` and `"apiVersion":"v1"`. Then check `curl -i http://localhost:8080/api/auth/login` (302 to the OAuth route) and `curl -i http://localhost:8080/oauth2/authorization/github` (302 to GitHub). Do not follow redirects during these probes. A 404 from the health probe indicates the wrong application, URL, context path or stale build. Stop the old IntelliJ process and check port 8080 before restarting. The frontend now starts OAuth directly; the legacy login endpoint remains supported. Configure `VITE_API_URL` if the backend is mounted at a nondefault context path.

## User workflow

1. Sign in with GitHub. Open Settings and verify the live GitHub connection.
2. Open Repositories, browse available repositories, and connect one. Filters apply to the current page. Connected repository IDs are internal UUIDs, distinct from GitHub IDs.
3. Open Code explorer, select the repository, load source paths, view files, inspect branches and commits.
4. Enable AI in backend configuration if required. Review the data sharing notice and explicitly consent before indexing or sending a query. Wait for indexing to complete; the worker shows progress.
5. Use semantic search, generate a summary, or ask a question in AI assistant. Answers may be incomplete; inspect the source references. History is saved, but each question is retrieved independently (not a multi-turn conversational memory).
6. Open Agent workspace to manually draft an issue, branch, or pull request, or generate a draft with Gemini. Review all fields and submit. Open Approvals to reject or, when explicitly enabled, execute the operation.
7. Open Activity log for connection, indexing and operation audit records.

## Optional GitHub writes and private repositories

The default configuration does not grant GitHub write permissions. To allow operations on public repositories you control, change the OAuth scope to `read:user,public_repo`, set `app.github.writes-enabled=true`, restart and sign out/in to authorize the new scope. GitHub's `public_repo` scope is broad for public repositories; it is not a selected-repository permission. For private repositories, the legacy OAuth `repo` scope is broader still and is not recommended as a default. If you explicitly choose it, use only a trusted account and repositories you are authorized to share. GitHub enforces the account's provider-side permissions; GitMind additionally requires a user-owned connection and explicit approval. A GitHub App with granular installation permissions is the recommended next step for multi-user production operation.

Approvals are never automatically retried. If a process or network failure occurs during a write, check GitHub before proposing a replacement. An `EXECUTING` record after a crash requires manual reconciliation. A pull request uses already existing branches; the application does not generate and push code changes.

## API map

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/auth/login`, `/api/auth/me`, `/api/auth/csrf` | OAuth/session and CSRF |
| POST | `/api/auth/logout` | Sign out |
| GET | `/api/v1/health`, `/api/v1/settings` | Application health and capabilities |
| GET | `/api/v1/github/profile` | Live GitHub profile |
| GET | `/api/v1/github/repositories?page=1&size=20` | Discover repositories |
| GET/POST | `/api/v1/repositories` | List/connect |
| GET/DELETE | `/api/v1/repositories/{id}` | Inspect/disconnect |
| GET | `/api/v1/repositories/{id}/tree`, `/file`, `/branches`, `/commits` | Repository inspection |
| GET/POST | `/api/v1/repositories/{id}/index` | Index status/start |
| POST | `/api/v1/repositories/{id}/search`, `/summary`, `/chat` | AI retrieval and generation |
| GET | `/api/v1/repositories/{id}/chat` | Question history |
| POST | `/api/v1/agent/plan` | Draft operation |
| GET/POST | `/api/v1/approvals` | List/create proposals |
| POST | `/api/v1/approvals/{id}` | Approve/reject |
| GET | `/api/v1/audit` | Activity log |

## Architecture

```
React pages / reusable components / hooks
         | session cookie + CSRF
Spring Boot controllers
         | authenticated IdentityService
RepositoryService / IndexService / IntelligenceService / ApprovalService
         | JDBC + Flyway       | GitHub REST       | Gemini REST
PostgreSQL + pgvector        GitHub              Google AI
```

Backend packages: `auth` owns identity and sessions; `config` owns security and HTTP configuration; `github` owns the provider client and discovery; `repository` owns persisted connections and repository access; `ai` owns code selection, embeddings, indexing and retrieval; `agent` owns planning and approvals; `workspace` owns settings and audit endpoints; `common` owns sanitized errors. Frontend API contracts are centralized in `src/api`, reusable components in `src/components`, stateful pages in `src/pages`, and request lifecycle handling in `src/hooks`.

## Deployment notes

For deployment, use HTTPS and a same-site frontend/API arrangement (for example a shared domain with reverse proxy). Set the frontend origin and OAuth callback to their actual public URLs and set secure cookies to true. Separate unrelated hosting domains may block third-party cookies, even with CORS enabled; a same-site proxy or custom domains are preferable. Configure secrets through the hosting platform's environment settings rather than committing application.properties. Spring Boot supports environment-variable overrides (e.g. `SPRING_DATASOURCE_URL`, `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITHUB_CLIENT_SECRET`, `APP_AI_API_KEY`). Set `APP_FRONTEND_URL`, the GitHub registration fields, database credentials and session cookie options explicitly. Use a managed PostgreSQL instance that supports pgvector and a role with appropriate migration permissions. For first deployment, run one backend instance only. The worker and HTTP sessions are local to that instance.

Build the frontend with `npm run build` and publish `frontend/dist`. Set `VITE_API_URL` at build time. Build the backend with the included Dockerfile (backend as build context), or `mvn clean package` then `java -jar target/backend-1.0.0.jar`.

## Verification and limitations

This is an unverified source delivery, not a certified production release. Java files were syntax-parsed with JDK 21 and JavaScript/JSX files with the TypeScript parser; relative frontend imports were checked. Maven and npm dependency resolution, full compilation, browser testing, OAuth, database migrations and live Gemini/GitHub operations could not be executed in the archive environment. The first real build may reveal dependency or runtime errors. Dependency versions are pinned at the top level, but a resolved npm lockfile is not included.

The architecture intentionally uses Spring Boot 3.5.x, JDBC and direct Gemini REST calls rather than the previous remote Spring Boot 4.x/Spring AI/JPA combination. The agent uses LangGraph4j Core 1.8.20 for draft planning, validation and conditional review routing. The graph ends at the review boundary; the separate PostgreSQL-backed approval service handles human decisions and authorized execution. Durable LangGraph checkpoint/resume is not implemented. GitHub App installation authentication, streaming chat, advanced syntax highlighting, full repository-scale indexing, distributed workers, durable credential refresh, persistent cross-replica sessions, automated CI/security tests, and production deployment are not implemented or verified. Indexing is deliberately capped; search covers only the indexed subset. No code execution or arbitrary agent tools are allowed. Repository access is rechecked before source and AI operations; secret screening is heuristic and cannot guarantee removal of confidential information. Do not send sensitive or unauthorized source to Gemini. Use provider-approved retention settings, operational monitoring, backups, request throttling, dependency scanning and a dedicated security review before public deployment.

The repository was inspected via GitHub file access, but direct cloning was unavailable. This archive is a clean rebuild preserving the existing project concepts and user schema, not a byte-for-byte copy of your latest local code. The rebuilt source was committed to the existing GitHub repository. Local IDE metadata and populated credentials are excluded from the tracked source tree.

## Agent graph

`AgentWorkflow` compiles a LangGraph4j StateGraph once at startup: START → plan (Gemini) → validate (allowlisted fields) → review or unsupported → END. The graph holds only repository metadata, goal and draft, never access tokens. `AgentService` checks consent and repository access first. The UI shows completed graph stages and allows edits before explicitly submitting a database-backed proposal. `ApprovalService` rechecks ownership, scopes and provider permissions before any GitHub write. The graph itself cannot write to GitHub.

## Gemini troubleshooting

Use a supported generation model such as `gemini-3.5-flash-lite` and retain `gemini-embedding-001` for existing indexes. Set `app.ai.api-key` locally and enable AI. Existing application.properties values override defaults; update the chat model explicitly. Use Google AI Studio's model list and a minimal generation request to verify access. Provider HTTP errors are now differentiated; logs omit API keys and raw provider bodies. Do not change the embedding model without reindexing.
