# Krest Victory Members Community - Backend

Java Spring Boot 3.2.5 / Java 21 backend API for the Krest Victory members community.

## Tech Stack

- Java 21
- Spring Boot 3.2.5 (Web, Data JPA, Security, Validation, Mail, Actuator)
- H2 file database (`./data/krestdb`)
- JWT authentication
- AWS S3 / S3-compatible storage
- Maven

## Getting Started

### Prerequisites

- Java 21+
- Maven 3.9+

### Configuration

Copy `.env.example` to `.env` and fill in your actual values (database, JWT secret, S3, SMTP, etc.).

### Run Locally

```bash
mvn spring-boot:run
```

Default profile: `dev` (uses H2 in-memory database).

### Build

```bash
mvn clean package -DskipTests
```

### Docker

```bash
docker build -t members-api .
docker run -p 8080:8080 --env-file .env members-api
```

### Test

```bash
mvn test
```

## API Endpoints

- `POST /api/auth/login` - Login
- `POST /api/auth/signup` - Register
- `POST /api/auth/logout` - Logout
- `GET /api/auth/me` - Current user
- `POST /api/auth/forgot-password` - Password reset request
- `POST /api/auth/reset-password` - Password reset confirm
- `GET /api/public/settings` - Public site settings
- `GET /api/members` - List members
- `GET /api/wallet/me` - Wallet balance
- `GET /api/wallet/transactions` - Wallet transactions
- `GET /api/transfers/sent` - Sent transfers
- `GET /api/transfers/received` - Received transfers
- `POST /api/transfers/initiate` - Initiate transfer
- `GET /api/bank/accounts` - Bank accounts
- `POST /api/bank/accounts` - Add bank account
- `GET /api/withdrawals` - Withdrawal requests
- `POST /api/withdrawals` - Create withdrawal request
- `POST /api/upload` - File upload
- `GET /api/sections/published` - Published site sections

## Admin Endpoints

- `POST /api/admin/members/{id}/adjust` - Adjust wallet
- `POST /api/admin/members/{id}/role` - Set role
- `POST /api/admin/members/{id}/active` - Set active status

## Deployment (Render)

Docker build on Render. Set all environment variables in the Render dashboard.
