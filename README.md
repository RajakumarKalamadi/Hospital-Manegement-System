# MediCare

MediCare is a Java 21, Spring Boot 4.1.2 REST API with a React and Vite client. It is a modular monolith backed by MySQL 8.

## Local development

Create a Base64 JWT key with 32 random bytes and set the database credentials before starting the backend:

```powershell
$env:MEDICARE_DB_USERNAME = "medicare_app"
$env:MEDICARE_DB_PASSWORD = "your-database-password"
$env:MEDICARE_JWT_SECRET = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
$env:MEDICARE_FRONTEND_ORIGIN = "http://localhost:5173"
```

The current database is migrated with Flyway and checked by Hibernate. Existing populated databases are baselined at schema version 1; new databases use the V1 schema and V2 feature migration. Back up a database before its first migration.

Start the API from the project root:

```powershell
.\mvnw.cmd spring-boot:run
```

Start the React client in another terminal:

```powershell
cd frontend
npm ci
npm run dev
```

The frontend uses `http://localhost:8080/api` by default. Set `VITE_API_URL` before building if the API runs elsewhere.

## First administrator

Public registration always creates a patient account. For a fresh deployment, set both `MEDICARE_BOOTSTRAP_ADMIN_EMAIL` and `MEDICARE_BOOTSTRAP_ADMIN_PASSWORD` before the first backend start. The password must contain 12–72 characters. The bootstrap creates an admin only when that email is not already registered, and it does not reset an existing password. The `ADMIN`, `DOCTOR`, and `PATIENT` role rows are created when missing.

## API outline

- `POST /api/auth/register` and `POST /api/auth/login` return a 15-minute JWT.
- Send it as `Authorization: Bearer <token>` on protected requests.
- Patients can book, view, reschedule, and cancel their own appointments and view their own profile, consultation history, prescriptions, invoices, and notifications.
- Doctors can view and update their own appointments and create consultation notes and prescriptions for their own completed appointments.
- Admin-only routes manage users, roles, patient data, appointment searches, doctor and scheduling changes, invoices, and recorded manual payments.
- Admins can add a doctor from the portal. `POST /api/doctors/onboard` creates the DOCTOR login and doctor profile in one transaction.
- Public reads include doctor and department directories and doctor schedules.
- In-app notifications are generated for appointment requests, status changes, reschedules, and one-day reminders.

## Implemented modules

The backend includes account registration/login, BCrypt passwords, JWT validation, role-based endpoint protection, profile access checks, doctor and department management, availability and breaks, appointment booking/rescheduling/cancellation/status changes, consultations, structured prescriptions, billing records, in-app notifications, dashboards, and Flyway schema migrations.

## External integrations and deployment limits

- Payments are recorded as manual settlements. A payment gateway is not configured.
- Email delivery and password reset are not enabled because no SMTP or mail provider is configured. Appointment reminders are in-app notifications while the backend is running.
- Patient and doctor aggregate routes are protected by ownership checks. Admin can access all records.
- JWT refresh tokens and immediate token revocation are not implemented. Access tokens expire after 15 minutes.
- Production deployment still needs HTTPS termination, managed secrets, database backup/restore procedures, and environment-specific monitoring. Do not expose the Vite development server in production.

## Database time handling

Appointment times use `LocalDateTime` and the MySQL column is `DATETIME(6)`. The live MySQL session is on the system timezone `India Standard Time`. A transactionally rolled-back JPA round-trip test using the current configuration preserved 09:15 as 09:15. Existing appointment rows 8 and 9 currently store 03:30. Those historical values were left unchanged because the available evidence does not establish whether every older row should be adjusted. New inserts should be rechecked with the API and MySQL before any historical data correction.

## Verification

Run backend tests with:

```powershell
.\mvnw.cmd test
```

Run the frontend production build with:

```powershell
cd frontend
npm run build
npm audit
```
