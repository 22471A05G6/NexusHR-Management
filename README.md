# NexusHR-Management
The project focuses on reducing manual HR processes, improving workforce management, and enhancing employee experience through automation and real-time analytics. It uses modern technologies such as Java 21, Spring Boot, React, TypeScript, PostgreSQL, Redis, Docker, Kubernetes, and Spring AI to build a scalable, secure, and enterprise-ready system.

## Run the web app locally

The React client is in `frontend/` and talks to the Spring API at `http://localhost:8080` by default.

1. Copy `.env.example` to `.env` and set your local MySQL password, a random JWT secret, and an admin password. Keep `.env` private and untracked.
2. Start the backend and its configured MySQL database.
3. In a separate terminal, run `cd frontend`, `npm install`, then `npm run dev`.
4. Open the Vite URL (normally `http://localhost:5173`) and sign in with an account registered in the backend.

To point the client at another API, copy `frontend/.env.example` to `frontend/.env` and set `VITE_API_URL`. For a deployed frontend, configure the backend environment variable `CORS_ALLOWED_ORIGINS` with the exact frontend origin (or a comma-separated list of origins); the local default allows `http://localhost:5173` and `http://127.0.0.1:5173`.

## Railway deployment preparation

The repo has separate Dockerfiles for the API and frontend. In Railway, create a persistent MySQL service, an API service using the repository-root `Dockerfile`, and a frontend service using `frontend/Dockerfile` with its root directory set to `frontend`. Configure the API's `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`, and `CORS_ALLOWED_ORIGINS` as Railway variables. Configure the frontend's `VITE_API_URL` to the public API URL. Set the API health check to `/health`. Do not paste these secrets into GitHub or this chat. The deployment has not been published; Railway CLI/account access is not available in this workspace.

The frontend includes role/permission-gated module routes, automatic access-token refresh, and screens for employees, departments, attendance, leave, payroll, performance, and holidays. From `frontend/`, run `npm run build` to type-check and create the production bundle in `frontend/dist/`.

## Run with Docker Compose

Copy `.env.example` to `.env`, replace every sample value with strong secrets, then run `docker compose up --build`. The frontend is served at `http://localhost`, and the API is available at `http://localhost:8080`. Do not reuse the sample values in a deployment. For public hosting, set `VITE_API_URL` to the deployed API URL and `CORS_ALLOWED_ORIGINS` to the exact deployed frontend origin; the hosting platform must provide HTTPS and persistent MySQL storage.

Attendance check-ins on configured holidays are reported as `HOLIDAY`, not `LATE`; checking out on that date preserves the displayed holiday status while retaining a schema-compatible attendance value. Employees can search active feedback recipients by name or department, while HR/Admin department cards open a paginated member list. Feedback remains anonymous to viewers and is summarized per employee and review period.

Employees with a future joining date display as `ONBOARDING_PENDING` and cannot sign in before that date; their displayed status becomes `ACTIVE` on or after the joining date. Performance goals are assigned by HR/Admin, employees submit completion notes from their goal details, and HR/Admin review each goal with a 1–5 rating. HR can submit completion notes for goals assigned to their own account; those submissions are excluded from HR's review queue so an Admin can review them. The final score is calculated from the goal weights.

The notification center stores in-app leave and performance events and lets HR/Admin post announcements. The overview includes descriptive workforce indicators from recorded attendance, leave, performance and feedback. These indicators are not validated attrition predictions or a skills-gap assessment; the project does not claim model accuracy without labeled validation data.
