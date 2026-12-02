# Admin Console upgrade

A separate, dark-navy **Admin Console** at `/console`, built into your existing Spring Boot project. The public portfolio and the classic `/dashboard` editor keep working as before.

> **Not compiled or run in the environment where this was written** (no Maven access there). The JavaScript was smoke-tested in jsdom against mocked API data; Java and templates were only syntax-checked. Run `mvn clean test` first (step 3 below) and send me any error.

## 1. What was found in your project (and how the request was mapped)

| Your request | What the project already is | What was done |
|---|---|---|
| "Portfolio website, React if configured" | Multi-user portfolio **builder**: Spring Boot 3 + Thymeleaf pages, vanilla JS, **no React** | Console is Thymeleaf pages + one vanilla JS file calling REST APIs. No new build tooling |
| Education / Projects / Skills / Experience records | Free-text `Section` rows (type + heading + body) | New structured tables. Public pages show both: your old sections and the new records |
| Admin login with BCrypt | **Google-only sign-in** (password login was removed on purpose; BCrypt bean is only a placeholder hash) | Kept as is. `/console/**` and `/api/admin/**` need a signed-in USER or ADMIN, JWT cookie + CSRF |
| Analytics, profile views | `PageView`, `Visitor`, `Event` tables + `/api/analytics` already exist | Reused. New API adds yearly/monthly series, visitor history, date-wise table |
| Messages | `ContactMessage` + `/dashboard/messages` | New console Messages page (read/unread, reply by email, delete) |

"Admin" here means **the owner of the portfolio**: every signed-in user manages only their own portfolio. The platform-wide `/admin` page (role ADMIN) is unchanged.

## 2. New and changed files

```
src/main/java/com/portfolio/
  model/      Education, CertificateFile, ResumeFile, Project, Skill, Experience          (new)
  repo/       EducationRepo, CertificateRepo, ResumeRepo, ProjectRepo, SkillRepo, ExperienceRepo   (new)
              PageViewRepo, EventRepo, ContactMessageRepo, PortfolioVisitorRepo           (extra query methods only)
  dto/        AdminDtos                       request/response records with validation    (new)
  service/    AdminContentService, ResumeService, AdminStatsService, PublicContentService, FileChecks   (new)
  web/admin/  ConsolePageController, EducationApi, ResumeApi, ContentApi, StatsApi, MessagesApi,
              SettingsApi, AdminApiExceptionHandler                                       (new)
  web/        PublicResumeController, PortfolioContent                                    (new)
              PortfolioViewBuilder, PublicController, DashboardController                 (changed: merge new records)
  security/   SecurityConfig  (+ same-origin frames for the PDF preview, explicit role rule for /console, /api/admin)
src/main/resources/
  templates/console/   _layout, overview, analytics, education, resume, profile-views,
                       projects, skills, experience, messages, settings                  (new)
  templates/           public.html, public-futuristic.html (timeline, projects, skills, experience, resume link), dashboard.html (link to console)
  static/css/console.css, static/js/console.js                                            (new)
  static/css/app.css   (+ timeline/card styles for the public page)
  application.properties   (+ 5 MB upload limits)
sql/schema.sql   (+ 6 new tables, reference only)
src/test/java/com/portfolio/AdminConsoleTest.java                                         (new)
```
No new Maven dependencies are needed: validation, Thymeleaf, Security, JPA and multipart are already in your `pom.xml`.

## 3. Integrate and run

1. Back up your database, then copy this project over yours (or copy the files above).
2. `application.properties` is unchanged except the upload limits. `spring.jpa.hibernate.ddl-auto=update` creates the six new tables on start-up (or run the end of `sql/schema.sql` yourself).
3. `mvn clean test` then `mvn spring-boot:run`.
4. Sign in with Google, open **http://localhost:8080/console** (also linked as "Admin console" in the classic dashboard).
5. Add education, upload a resume PDF, tick **Publish** in Settings, and open `/portfolio/<your-slug>`.

## 4. Pages

| Sidebar item | URL |
|---|---|
| Dashboard Overview | `/console` |
| Analytics | `/console/analytics` |
| Education | `/console/education` |
| Resume Management | `/console/resume` |
| Profile Views | `/console/profile-views` |
| Projects / Skills / Experience Management | `/console/projects`, `/console/skills`, `/console/experience` |
| Messages / Contact Requests | `/console/messages` |
| Settings | `/console/settings` |
| Logout | POST `/logout` (button in the sidebar) |

## 5. REST API (all JSON, signed-in owner only, CSRF header `X-XSRF-TOKEN` on writes)

| Method and path | Purpose |
|---|---|
| GET `/api/admin/overview` | cards, recent visitors/messages, activity, monthly chart |
| GET `/api/admin/stats/series` | last 12 months and last 5 years of views |
| GET `/api/admin/profile-views?from=&to=` | cards, visitor history, date-wise table (max 366 days) |
| GET `/api/analytics?preset=7d` | existing endpoint: daily/weekly series, clicks, sections |
| GET, POST `/api/admin/education`; PUT, DELETE `/api/admin/education/{id}` | education CRUD |
| POST, GET, DELETE `/api/admin/education/{id}/certificate` | certificate (PDF/PNG/JPG, 5 MB, owner-only) |
| GET, POST, DELETE `/api/admin/resume`; GET `/api/admin/resume/file?download=` | resume meta, upload/replace, delete, preview/download |
| GET `/portfolio/{slug}/resume` | **public** download of the latest resume (published portfolios) |
| GET, POST `/api/admin/projects`; PUT, DELETE `/{id}` | projects CRUD |
| GET, POST `/api/admin/skills`; PUT, DELETE `/{id}` | skills CRUD |
| GET, POST `/api/admin/experience`; PUT, DELETE `/{id}` | experience CRUD |
| GET `/api/admin/messages`; PUT `/{id}/status`; DELETE `/{id}` | contact messages |
| GET, PUT `/api/admin/settings` | profile, links, template, publish, account name |

Errors share one shape: `{"error": "message", "fields": {"name": "message"}}` with 400/401/403/404/409/413.

## 6. Behaviour worth knowing

* **Resume**: one PDF per portfolio. Re-uploading replaces it and raises the version (v1, v2, ...). Deleting removes it and the version counter restarts. The public button prefers the uploaded PDF, then the external "Resume link" from Settings.
* **Downloads count** the click on the public button (existing analytics event, only for visitors who allow analytics). Opening the link directly is not counted.
* **Total Profile Views** counts analytics page views (visitors who allow analytics, owner excluded). The raw page-load counter (`portfolios.views`) is kept in the API as `pageLoads`.
* **Privacy**: visitors are random browser ids shown as 8 characters; no IP address, name or user agent is stored.
* **Uploads** are checked by file content (PDF/PNG/JPEG signature), not by the name the browser sends, size-limited to 5 MB, and served with `nosniff`.
* **Certificates are private** (never shown on the public site).
* Education sort: newest first; an empty end year means "Present".

## 7. Manual test checklist

1. Open `/console` signed out: you are sent to the login page. `/api/admin/overview` returns 401.
2. Education: add, edit, delete; try end year before start year (error shown); upload a PDF certificate, view it, remove it.
3. Resume: upload a PDF (v1), upload another (v2), preview, download, delete. Upload a `.txt` renamed to `.pdf`: rejected.
4. Projects, skills, experience: add/edit/delete; try `javascript:` as a link (rejected).
5. Publish, open the public page in both templates, check the education timeline and **Download resume**.
6. Open the public page in a private window, accept analytics, then watch Profile Views and Analytics update.
7. Send a message through the contact form, then read, reply and delete it under Messages.
8. Resize to phone width: the sidebar becomes a slide-in menu.

## 9. Troubleshooting: "Forbidden" when saving or uploading
That is a 403 from the CSRF check. The app now uses its own cookie name (`PORTFOLIO-XSRF`) because browsers share cookies between all apps on `localhost`, and the console retries once with a fresh token. If it still happens:
1. Sign out, sign in again, hard-refresh (Ctrl+F5).
2. Clear cookies for `localhost` (Chrome: lock icon > Cookies and site data), or try an Incognito window.
3. Add `logging.level.org.springframework.security=DEBUG` to `application.properties`; the console then names the reason ("Invalid CSRF token found for ...").

## 10. If you still see "500 Internal Server Error"
The dialog now shows the real cause ("Server error: ..."), and the full stack trace is printed in the Eclipse **Console** tab (look for the last `Caused by:` line). The six new tables are named `pf_education`, `pf_projects`, `pf_skills`, `pf_experiences`, `pf_resume_files` and `pf_certificate_files`, so they cannot clash with tables from older projects in the same database. Tables created by the earlier version (`education`, `projects`, `skills`, ...) are no longer used and can be dropped.
