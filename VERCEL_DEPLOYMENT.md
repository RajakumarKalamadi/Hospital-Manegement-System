# Deploy MediCare to Vercel

This repository is configured as one Vercel project with a Vite frontend and a Spring Boot container backend. `/api/*` is routed to Spring Boot and all other paths go to the frontend.

## 1. Push the project to GitHub

Create a GitHub repository, then from this project folder run:

```powershell
git init
git add .
git commit -m "Prepare MediCare for Vercel"
git branch -M main
git remote add origin https://github.com/YOUR-USERNAME/YOUR-REPOSITORY.git
git push -u origin main
```

Do not commit `.env` or put passwords in source files. `.env.example` contains placeholders only.
The frontend `node_modules` folder is excluded because Vercel must install Linux-compatible dependencies from `frontend/package-lock.json`. If it was already committed, remove it from Git's index before pushing:

```powershell
git rm -r --cached frontend/node_modules
git add .gitignore vercel.json
git commit -m "Fix Vercel frontend build"
git push
```

## 2. Import it into Vercel

In Vercel, choose **Add New → Project**, import the GitHub repository, and leave **Root Directory** at the repository root. Keep the checked-in `vercel.json` configuration. Vercel builds both services from that root.

## 3. Add backend environment variables

In the Vercel project settings, add these variables for **Production**, **Preview**, and **Development** as needed, then redeploy:

| Variable | Value |
| --- | --- |
| `MEDICARE_DB_URL` | Your hosted MySQL JDBC URL, for example `jdbc:mysql://HOST:3306/medicare_db?useSSL=true&serverTimezone=UTC` |
| `MEDICARE_DB_USERNAME` | The username created by your MySQL provider |
| `MEDICARE_DB_PASSWORD` | That database user's password |
| `MEDICARE_JWT_SECRET` | Base64 text representing at least 32 random bytes |
| `PORT` | `8080` |
| `MEDICARE_BOOTSTRAP_ADMIN_EMAIL` | Optional: admin email for a new empty database |
| `MEDICARE_BOOTSTRAP_ADMIN_PASSWORD` | Optional: strong initial admin password for a new empty database |

Use a managed MySQL database reachable from Vercel. The local MySQL service in `docker-compose.yml` does not deploy with Vercel. Keep its database name `medicare_db` (or change the URL accordingly). Flyway applies the project's migrations at startup.

To create a JWT secret in Windows PowerShell 5.1, run this locally and paste only the printed result into Vercel:

```powershell
$bytes = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
[Convert]::ToBase64String($bytes)
```

Do not use the shown example database URL literally; replace `HOST` and use the connection options required by your provider. Keep the secret values private.

## 4. Set the backend port

Vercel sends container traffic to port `80` by default. This app listens on `8080`, so set the Vercel project's `PORT` environment variable to `8080` and redeploy.

## 5. Open the deployment

After the deployment is ready, open its Vercel URL. The frontend calls `/api` on that same domain. Check `/api/health` for the backend/database health response. If the deployment fails, open the deployment's Build Logs first, then Runtime Logs for startup or database errors.

## Notes

- Password reset by email requires SMTP settings; without them, email OTP delivery is not available.
- Vercel's container runtime is in beta and uses Vercel Functions compute/billing. Review the current plan limits and pricing before relying on it as a permanently free host.
