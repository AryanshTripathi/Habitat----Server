# Operations

Links to the services that run Habitat.

| Service | What it's for | Link |
|---|---|---|
| Render | Hosts the Spring service: deploys, logs, environment variables | https://dashboard.render.com/web/srv-db2glivlot8c73f4p6vg/deploys |
| Neon | Postgres database: tables, SQL editor, branches | https://console.neon.tech/app/org-shy-band-90925464/projects |
| cron-job.org | Scheduled pings to the server (limits Render cold starts) | https://console.cron-job.org/jobs |
| Live API | Deployed base URL used by the app | https://habitat-server.onrender.com |
| Client repo | Expo / React Native app | https://github.com/AryanshTripathi/Habitat----Client |

## Notes

- Render's free tier sleeps after a period of inactivity, so the first request can take up to a minute or two. The client allows for this.
- The cron job exists to keep the service warm. If the app feels slow to start, check that the job is enabled and succeeding.
## Environment variables (Render)

| Variable | Required | Purpose |
|---|---|---|
| `HABITAT_JWT_SECRET` | yes | Signs login tokens, 32+ bytes (`openssl rand -base64 48`). The server refuses to start without it. Rotating it logs every user out. |
| `HABITAT_CORS_ORIGINS` | recommended | Comma-separated browser origins allowed to call the API, e.g. the web app's URL. Defaults to any origin. |
| `HABITAT_MAX_FAILED_LOGINS` / `HABITAT_FAILED_LOGIN_WINDOW_SECONDS` | no | Sign-in brute-force limit per client address (default 10 failures per 900 s, then HTTP 429). |
| `HABITAT_JWT_EXPIRATION_MS` | no | Token lifetime (default 7 days). |
| `HABITAT_DEFAULT_TIMEZONE` | no | Zone used for "today" when a request has no `X-Timezone` header. |
| `JPA_SHOW_SQL` | no | `true` to log every SQL statement (off by default). |
| `H2_CONSOLE_ENABLED` | no | Local debugging only; never enable in production. |

The deployed service must be built from a branch that contains the auth endpoints, or sign-in and sign-up return 404.

## Endpoints

`/auth/register`, `/auth/login` (public) · `/habits`, `/schedule/today` · `/settings` (GET, PUT) · `/feedback` (POST) · `/account` (DELETE, needs the password) · `/health` (public, never touches the database).

The login rate limit is kept in memory, so it is per instance. If the API is ever scaled beyond one instance, move it to a shared store.
