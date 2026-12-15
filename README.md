# GrowTogether — AI-Powered Social Networking & Personal Growth Platform

GrowTogether is a full-stack web application built with **Java 21, Spring Boot, Spring Security (JWT), Spring Data JPA, Hibernate, MySQL, React.js, and Tailwind CSS**. It helps people connect, share learning milestones, create and track personal goals, maintain daily streaks, earn achievement badges, message peers 1-to-1, and get AI-powered guidance from **Grow AI**.

---

## Project Structure

```text
GrowTogether/
├── backend/                  # Spring Boot REST API + Spring Security + JPA + MySQL
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/growtogether/
│       │   ├── config/       # SecurityConfig, WebMvcConfig, DataSeeder
│       │   ├── controller/   # REST Controllers (Auth, Users, Posts, Goals, AI, Messages, Notifications, Admin)
│       │   ├── dto/          # Java 21 Record DTOs with Jakarta Validation
│       │   ├── entity/       # 13 JPA Entities (users, profiles, posts, goals, badges, messages, etc.)
│       │   ├── exception/    # GlobalExceptionHandler & custom exceptions
│       │   ├── repository/   # Spring Data JPA repositories
│       │   ├── security/     # JwtService, JwtAuthenticationFilter, TokenBlacklistService
│       │   └── service/      # Business logic & Grow AI integration
│       ├── main/resources/
│       │   ├── application.yml
│       │   ├── application-h2.yml
│       │   └── schema-mysql.sql
│       └── test/             # JUnit 5 & Mockito unit + MockMvc integration tests
├── frontend/                 # React.js + Vite + Tailwind CSS SPA
│   ├── package.json
│   └── src/
│       ├── api/client.js     # Axios JWT client & API helpers
│       ├── components/       # AppLayout, Avatar, PostCard, ProtectedRoute, StatusAlert
│       ├── context/          # AuthContext
│       └── pages/            # 12 Pages (Landing, Register, Login, Feed, Profile, Explore, Goals, Grow AI, Messages, Notifications, Settings, Admin)
├── .gitignore
└── README.md
```

---

## Key Features

- **Authentication & Security:** Registration, Login, Logout (JWT token revocation), BCrypt password hashing, Forgot/Reset Password flow, Change Password, protected routes, and Role-based access (`USER`, `ADMIN`).
- **User Profiles:** Edit bio, headline, skills, interests, location, website; upload profile/cover images; follow/unfollow users; view followers, following, posts, streaks, and earned badges.
- **Social Feed & Explore:** Create, edit, delete posts; upload images; like/unlike; comment; share posts; search users & posts; filter by category; report inappropriate posts.
- **Goals & Progress Tracking:** Create goals with deadlines and custom units, log daily activity, automatic daily streak calculation, 14-day activity report, goal completion, and automatic achievement badges.
- **Grow AI Assistant:** Personalized goal suggestions, skill recommendations, daily motivation, multi-week learning plans, goal progress coaching, and post writing assistance.
  - Supports **Live AI** when `GEMINI_API_KEY` or `OPENAI_API_KEY` is configured.
  - Runs in a clearly labeled **Demo Mode** when no API key is configured.
- **1-to-1 Messaging & Notifications:** Conversation threads with timestamps, unread counters, notifications for follows/likes/comments/shares/messages/achievements/goal reminders.
- **Admin Dashboard:** View platform statistics, manage users (enable/disable, role updates), moderate reported posts (dismiss or remove), and monitor recent activity.

---

## Database Setup (MySQL 8.0)

1. Ensure MySQL 8.0 is running on `localhost:3306`.
2. Optionally run `backend/src/main/resources/schema-mysql.sql` in MySQL Workbench / CLI, or let Hibernate create/update tables automatically (`createDatabaseIfNotExist=true` is enabled in `application.yml`).
3. Configure credentials via environment variables (defaults are `root` / `root`):

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/growtogether?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
```

---

## Running Locally (PowerShell)

### 1. Start the Backend (Spring Boot)

With **MySQL**:
```powershell
cd backend
mvn spring-boot:run
```

Or quick start with in-memory **H2** (no MySQL required for local testing):
```powershell
cd backend
mvn spring-boot:run "-Dspring-boot.run.profiles=h2"
```

*(Optional)* Enable **Live Grow AI** before starting the backend:
```powershell
$env:GEMINI_API_KEY="your_gemini_api_key"
# or
$env:OPENAI_API_KEY="your_openai_api_key"
```

Backend runs on: `http://localhost:8080`

### 2. Start the Frontend (React + Vite)

```powershell
cd frontend
npm install
npm run dev
```

Frontend runs on: `http://localhost:5173`

---

## Demo Accounts (Seeded Automatically on First Startup)

| Role | Email | Username | Password |
| :--- | :--- | :--- | :--- |
| **Admin** | `admin@growtogether.app` | `admin` | `Admin@123` |
| **User** | `priya@growtogether.app` | `priya_dev` | `User@123` |
| **User** | `rohan@growtogether.app` | `rohan_ai` | `User@123` |
| **User** | `maya@growtogether.app` | `maya_ux` | `User@123` |

---

## Running Tests

Run the backend JUnit 5, Mockito, and Spring Boot integration tests:
```powershell
cd backend
mvn test
```

---

## Core API Endpoints

- **Auth:** `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/logout`, `POST /api/auth/forgot-password`, `POST /api/auth/reset-password`, `POST /api/auth/change-password`, `GET /api/auth/me`
- **Users:** `GET /api/users/me`, `PUT /api/users/me`, `POST /api/users/me/avatar`, `GET /api/users/{username}`, `POST /api/users/{id}/follow`, `DELETE /api/users/{id}/follow`, `GET /api/users/search`
- **Posts:** `GET /api/posts/feed`, `GET /api/posts/explore`, `POST /api/posts`, `POST /api/posts/with-image`, `PUT /api/posts/{id}`, `DELETE /api/posts/{id}`, `POST /api/posts/{id}/like`, `POST /api/posts/{id}/comments`, `POST /api/posts/{id}/share`, `POST /api/posts/{id}/report`
- **Goals:** `GET /api/goals`, `POST /api/goals`, `PUT /api/goals/{id}`, `DELETE /api/goals/{id}`, `POST /api/goals/{id}/progress`, `GET /api/goals/report`, `GET /api/goals/badges`
- **Grow AI:** `GET /api/ai/status`, `POST /api/ai/goal-suggestions`, `POST /api/ai/skill-recommendations`, `POST /api/ai/daily-motivation`, `POST /api/ai/learning-plan`, `POST /api/ai/goal-coach`, `POST /api/ai/post-assist`
- **Messages:** `GET /api/messages/conversations`, `GET /api/messages/conversation/{partnerId}`, `POST /api/messages`, `GET /api/messages/unread-count`
- **Notifications:** `GET /api/notifications`, `PATCH /api/notifications/{id}/read`, `PATCH /api/notifications/read-all`, `POST /api/notifications/check-reminders`
- **Admin:** `GET /api/admin/dashboard`, `GET /api/admin/users`, `PATCH /api/admin/users/{id}`, `GET /api/admin/reports`, `POST /api/admin/reports/{id}/resolve`
