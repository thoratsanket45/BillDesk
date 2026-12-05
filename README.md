# BillDesk — Multi-Tenant SaaS Billing Platform

BillDesk is a production-ready, multi-tenant SaaS billing application built with **Java 17**, **Spring Boot 3**, **PostgreSQL + Flyway**, **Thymeleaf + Bootstrap 5**, **Razorpay**, and **OpenPDF**. Any business (hotel, restaurant, general store, salon, medical shop, etc.) can register, preload starter items, subscribe for ₹499 / 30 days, and generate GST-compliant bills and PDF invoices.

---

## Key Features
- **Multi-Tenant Isolation**: Every business is a tenant (`business_id`). `business_id` is always resolved from the authenticated user's session (`TenantContext`), never from URLs or form fields.
- **Auth & Onboarding**: Registration, login, logout, forgot/reset password (SHA-256 hashed tokens, 30-minute expiry), and business setup with automatic starter items by business type.
- **Items, Customers & Billing**: Manage catalog items (price + GST %), customers, and create multi-line bills with custom or catalog items, pre-tax proportional discount, server-side GST calculation, and sequential per-business bill numbers (`0001`, `0002`, ...).
- **PDF Invoices & Reports**: Download A4 PDF invoices via OpenPDF, filter bill history by date range and customer, view monthly revenue, and track today's bills and subscription days left on the dashboard.
- **Razorpay Subscription Gate**: ₹499 / 30-day subscription. Server creates the Razorpay order, and only a signature-verified Razorpay webhook (`POST /webhooks/razorpay`) marks the payment as `PAID` and activates/extends the subscription. Expired/inactive accounts are blocked from billing routes and redirected to `/subscription/renew`.
- **Platform Admin Panel**: Role-based `/admin` dashboard to inspect all businesses, subscriptions, and payments, and manually extend or deactivate subscriptions.

---

## Environment Variables

Copy `.env.example` to `.env` and set your values:

| Variable | Description | Example |
|---|---|---|
| `DB_URL` | PostgreSQL JDBC URL | `jdbc:postgresql://localhost:5432/billdesk` |
| `DB_USERNAME` | PostgreSQL username | `billdesk` |
| `DB_PASSWORD` | PostgreSQL password | `strong_password` |
| `APP_BASE_URL` | Public base URL (used in reset links) | `http://localhost:8080` |
| `APP_ADMIN_EMAIL` | Seeded platform admin email | `admin@billdesk.local` |
| `APP_ADMIN_PASSWORD` | Seeded platform admin password | `ChangeMeAdmin123!` |
| `RAZORPAY_KEY_ID` | Razorpay **Test Mode** Key ID | `rzp_test_xxxxxxxxxxxxxx` |
| `RAZORPAY_KEY_SECRET` | Razorpay **Test Mode** Key Secret | `your_test_key_secret` |
| `RAZORPAY_WEBHOOK_SECRET` | Razorpay Webhook Secret | `your_webhook_secret` |
| `MAIL_HOST` | Optional SMTP host (logs reset link if empty) | `smtp.gmail.com` |
| `MAIL_PORT` | SMTP port | `587` |
| `MAIL_USERNAME` | SMTP username | `user@example.com` |
| `MAIL_PASSWORD` | SMTP password / app password | `app_password` |

---

## Run Locally (Maven + PostgreSQL)

1. Create a PostgreSQL database named `billdesk`.
2. Export environment variables (PowerShell example):
   ```powershell
   $env:DB_URL="jdbc:postgresql://localhost:5432/billdesk"
   $env:DB_USERNAME="billdesk"
   $env:DB_PASSWORD="your_db_password"
   $env:APP_ADMIN_EMAIL="admin@billdesk.local"
   $env:APP_ADMIN_PASSWORD="ChangeMeAdmin123!"
   $env:RAZORPAY_KEY_ID="rzp_test_xxxxxxxxxxxxxx"
   $env:RAZORPAY_KEY_SECRET="your_test_key_secret"
   $env:RAZORPAY_WEBHOOK_SECRET="your_webhook_secret"
   mvn spring-boot:run
   ```
3. Open `http://localhost:8080`.

---

## Run with Docker Compose

1. Create `.env` from `.env.example` and fill in your values.
2. Start PostgreSQL + BillDesk:
   ```bash
   docker compose up --build
   ```
3. Open `http://localhost:8080`.

---

## Configure Razorpay Test Mode & Webhook

1. Log in to the [Razorpay Dashboard](https://dashboard.razorpay.com/) and switch to **Test Mode**.
2. Go to **Account & Settings → API Keys → Generate Test Key** and set `RAZORPAY_KEY_ID` (`rzp_test_...`) and `RAZORPAY_KEY_SECRET`.
3. For local webhook testing, expose port `8080` using a tunnel such as `ngrok`:
   ```bash
   ngrok http 8080
   ```
4. In Razorpay Dashboard → **Account & Settings → Webhooks → Add New Webhook**:
   - **Webhook URL**: `https://<your-ngrok-domain>/webhooks/razorpay`
   - **Secret**: set a strong secret and put the exact same value in `RAZORPAY_WEBHOOK_SECRET`
   - **Active Events**: select `payment.captured` and `order.paid`

---

## Run Tests

```bash
mvn test
```

Includes:
- `BillCalculationServiceTest`: unit tests for server-side line totals, proportional pre-tax discount, and GST calculation.
- `SubscriptionServiceTest`: unit tests for 30-day activation, extension, and deactivation.
- `TenantIsolationIntegrationTest`: Spring Boot MockMvc integration tests verifying one tenant cannot view, download PDF, edit, or delete another tenant's bills, items, or customers, and cannot access `/admin`.

---

## Production Deployment Checklist

- Run behind a TLS-terminating reverse proxy (Nginx, Caddy, or cloud load balancer) with HTTPS enabled (`server.forward-headers-strategy: native` is already configured).
- Set strong unique values for `DB_PASSWORD`, `APP_ADMIN_PASSWORD`, and `RAZORPAY_WEBHOOK_SECRET`.
- Switch `RAZORPAY_KEY_ID` / `RAZORPAY_KEY_SECRET` to Live keys only when ready for production payments.
- Configure SMTP (`MAIL_HOST`, `MAIL_USERNAME`, `MAIL_PASSWORD`) so password reset emails are delivered.
