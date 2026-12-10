# TuckedinPlace

Web platform for quiet-spot discovery (IT342 Project Increment 1: User Accounts and Authentication).

## Tech Stack
- Backend: Spring Boot 4.1.2, Java 17, Spring Security, JWT (jjwt 0.12.6), Spring Data JPA
- Frontend: React (Vite), React Router, Axios
- Database: MySQL

## Implemented Features
1. User account creation: field validation, duplicate-email prevention, BCrypt password hashing, role assignment (USER or OWNER)
2. Login and logout: JWT authentication, error messages for invalid credentials, logout that blacklists the token
3. Role-based dashboards: separate User, Business Owner, and Admin dashboards with role-specific navigation, and role-based access control enforced in both frontend routes and backend endpoints

## Prerequisites
- Java 17+
- Maven (or use the included `mvnw`)
- Node.js (LTS) and npm
- MySQL running on port 3306

## Setup and Run

### 1. Database and backend
1. Make sure MySQL is running. The `tuckedinplace` database is created automatically.
2. Open `backend/src/main/resources/application.properties` and set `spring.datasource.username` and `spring.datasource.password` to your MySQL login.
3. Run `backend.BackendApplication` from IntelliJ, or from the `backend` folder run `./mvnw spring-boot:run`.
4. The API runs at http://localhost:8080.

### 2. Frontend
1. Go to the `frontend` folder.
2. Create a `.env` file containing `VITE_API_URL=http://localhost:8080`.
3. Run `npm install`, then `npm run dev`.
4. Open http://localhost:5173.

## Accounts
- Register new User or Business Owner accounts from the Register page.
- Seeded admin account: `admin@tuckedinplace.com` / `Admin@12345` (admins cannot self-register).

## API Endpoints
| Method | Endpoint | Access |
|---|---|---|
| POST | /api/auth/register | Public |
| POST | /api/auth/login | Public |
| POST | /api/auth/logout | Authenticated |
| GET | /api/auth/me | Authenticated |
| GET | /api/user/dashboard | USER |
| GET | /api/owner/dashboard | OWNER |
| GET | /api/admin/dashboard | ADMIN |

## External systems and failure behavior
- **Nominatim (OpenStreetMap)**: the backend looks up the address of a new spot (2 s connect / 3 s read timeout). If it is down or slow the spot is saved without an address and a warning is logged.
- **Gmail SMTP**: reset emails use 5 s timeouts. If sending fails the error is logged and the reset link is written to the backend log; the user still sees the normal confirmation message.
- **OpenStreetMap tiles**: loaded by the browser for the map; no API key.

## Environment variables (backend)
| Variable | Required | Purpose |
|---|---|---|
| `JWT_SECRET` | Yes | Signing key for login tokens, at least 32 characters |
| `DB_USERNAME`, `DB_PASSWORD` | No (default `root` / empty) | MySQL login |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | No | Gmail address and app password for reset emails; without them the reset link is printed in the backend log |
| `CORS_ALLOWED_ORIGINS` | No (default `http://localhost:5173`) | Allowed frontend origin |
| `GEOCODER_USER_AGENT` | No | Identifying text sent to Nominatim |

Never commit these values. `.env` files are git-ignored.

## Running the backend tests
The tests use an in-memory H2 database and their own settings in `backend/src/test/resources/application.properties`, so MySQL and the variables above are not needed.

```
cd backend
./mvnw test          # Windows: .\mvnw.cmd test
```
In IntelliJ you can also open the Maven tab and run `backend > Lifecycle > test`.
The suite covers valid requests, validation errors (400), missing login (401), access to another user's data (403), missing records (404), duplicates (409) and the geocoding and mail services being unavailable.
