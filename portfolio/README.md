# Portfolio builder: multi-user portfolio builder (single Spring Boot project)

One Spring Boot 3 / Java 17 project. The frontend is built into it with Thymeleaf templates, CSS and a little JS, so there is nothing else to run.

## Run it in Spring Tool Suite (STS)
1. Install JDK 17+, MySQL, and STS 4.
2. MySQL: make sure it is running. The database is created automatically (or run `CREATE DATABASE portfolio_db;`).
3. STS: **File > Import > Maven > Existing Maven Projects** and select this folder.
4. **Run > Run Configurations > Spring Boot App > PortfolioApplication > Environment tab**, add:
   - `JWT_SECRET` = any random string of 32+ characters (required)
   - `DB_PASSWORD` = your MySQL password (and `DB_USER`, `DB_URL` if they differ from the defaults)
   - `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` (required to sign in, see "Google sign-in" below)
   - Optional: `ADMIN_EMAIL` = the Google account that should be admin; `SEED_DEMO=true` + `DEMO_PASSWORD` for two sample users (asha@example.com, ravi@example.com)
5. Run, then open http://localhost:8080
6. Swagger: http://localhost:8080/swagger-ui.html

## Pages
`/` landing, `/login` (Continue with Google), `/googlelogin`, `/register` (redirects to Google), `/dashboard` (profile, sections, publish, account), `/dashboard/preview`, `/portfolio/{slug}` (public, published only), `/admin`.

## Endpoints
| Method | Path | Access |
|---|---|---|
| GET | `/api/portfolios/mine` | logged-in owner (cookie or Bearer JWT), else 401 |
| GET | `/api/public/portfolios/{slug}` | public, 404 if unpublished |
| GET | `/googlelogin`, `/googlelogin/callback` | public (Google sign-in) |
| POST | `/logout` | form post |
| POST | `/dashboard/profile`, `/dashboard/publish`, `/dashboard/account` | owner |
| POST | `/dashboard/sections`, `/dashboard/sections/{id}`, `/dashboard/sections/{id}/delete`, `/dashboard/sections/{id}/move` | owner (404 if not yours) |
| GET/POST | `/admin`, `/admin/users/{id}/toggle` | ADMIN only (403 otherwise) |

## Security notes
Sign-in is Google-only (OAuth 2.0 authorization code flow with `state` and `nonce`; the ID token's issuer, audience, expiry and verified email are checked). JWT in an HttpOnly SameSite=Lax cookie, CSRF protection on, identity always from the JWT, ownership enforced in the database query (`findByIdAndPortfolioOwnerId`). Set `COOKIE_SECURE=true` behind HTTPS.

Run the security tests with `mvn test` (H2 in-memory, `src/test/java/com/portfolio/OwnershipTest.java`).

## Added pages
`/explore` (published portfolios), `/templates` (template gallery), `/account` (account settings), and a reports table on `/admin` (logged-in visitors can report a published portfolio).


## Claude summary writer
Dashboard > "Write my summary with Claude": paste a few resume points and Claude drafts one short summary paragraph (not saved until you click Save profile). Set `ANTHROPIC_API_KEY` (and optionally `AI_MODEL`) as an environment variable. The key stays on the server. Limit: 10 drafts per user per hour.

## Portfolio analytics and messages (owner only)
- `/dashboard/analytics`: visits, unique visitors, page views, returning visitors, average time, section views, contact and link-click statistics, charts, date filters (data from `GET /api/analytics`).
- `/dashboard/messages` (and `GET /api/messages`): messages from the public contact form, unread/read status, reply by email (opens your mail app).
- Public page: contact form with spam protection (hidden field, minimum fill time, link limit, 3 messages per 10 minutes per connection), plus tracked Email, LinkedIn, GitHub and Resume buttons (set them in Profile).
- Tracking endpoints: `POST /t/hit`, `/t/event`, `/t/leave`. They only accept PUBLISHED portfolios, and the owner's own visits are ignored.
- Privacy: anonymous random browser id only; no IP, no names, no message text in analytics. Do-Not-Track and Global Privacy Control are respected. With `ANALYTICS_REQUIRE_CONSENT=true` (default) visitors see an Allow / No thanks notice first, so counts only include visitors who allowed it.
- A click on an email link is counted as a click only; it says nothing about delivery or reading.

## Google sign-in
1. In Google Cloud Console open **APIs & Services > Credentials**, and open your OAuth client (type: Web application).
2. Under **Authorized redirect URIs** add exactly `http://localhost:8080/googlelogin/callback` (and your real `BASE_URL` + `/googlelogin/callback` when deployed). If the consent screen is in *Testing* mode, add your Gmail under **Test users**.
3. Set the environment variables `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET`. Never put the secret or the downloaded `client_secret*.json` file in the project or in Git.
4. Open http://localhost:8080/login and click **Continue with Google**.

How it behaves: a new Google user gets an account and an empty portfolio automatically. An existing account with the same email is linked to that Google identity on first Google sign-in. If `ADMIN_EMAIL` is set, that verified Google email gets the ADMIN role. Old password logins, registration and password reset were removed, and the leftover `password_hash` column now holds a random value nobody knows.


## Admin Console
A separate admin dashboard lives at `/console` (overview, analytics, education, resume, profile views, projects, skills, experience, messages, settings). See [ADMIN_CONSOLE.md](ADMIN_CONSOLE.md).
