# GitMind frontend

Run `npm ci` then `npm run dev`. Use Node compatible with the existing Vite 8 project. Set backend app.frontend-url=http://localhost:5173 and GitHub OAuth callback http://localhost:8080/login/oauth2/code/github. Optional frontend .env.local: VITE_API_URL=http://localhost:8080 (public URL only).

Live contracts verified from current backend source: GET /api/auth/login, GET /api/auth/me, GET /api/auth/csrf, POST /api/auth/logout, GET /api/v1/health. Authentication uses HttpOnly session cookies; writes fetch CSRF first. Confirm CSRF response field names against the backend DTO.

All contracts in src/api/contracts.js are proposed for later backend phases; screens surface missing endpoint errors and never fabricate repository or AI results. Expected collection responses are arrays; align DTOs with backend before enabling production use. Hash navigation avoids hosting rewrite requirements. Existing React/Vite dependencies retained; no new dependency or lockfile changes. Run npm run lint and npm run build locally.

Local application.properties is ignored by root .gitignore. If already tracked, git rm --cached backend/src/main/resources/application.properties (keeps local file). Rotate any previously exposed secret; ignoring does not erase history. Do not place backend secrets in VITE_ variables.
