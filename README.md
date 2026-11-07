<div align="center">

# 🎓 Studyield — Full-Stack AI-Powered Learning Platform

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.2-brightgreen?logo=springboot)](https://spring.io/projects/spring-boot)
[![Java](https://img.shields.io/badge/Java-21%2F25-orange?logo=openjdk)](https://www.oracle.com/java/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0%2B-blue?logo=mysql)](https://www.mysql.com/)
[![React](https://img.shields.io/badge/React-19.2-61DAFB?logo=react)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.9-blue?logo=typescript)](https://www.typescriptlang.org/)
[![TailwindCSS](https://img.shields.io/badge/TailwindCSS-3.4-38B2AC?logo=tailwindcss)](https://tailwindcss.com/)
[![Vite](https://img.shields.io/badge/Vite-8.2-646CFF?logo=vite)](https://vite.dev/)
[![License](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)

*An enterprise-grade, full-stack web application for automated flashcard generation, multi-step AI problem solving, exam cloning, teach-back evaluation, deep research synthesis, and adaptive learning paths.*

[Features](#-key-features) • [Architecture](#-system-architecture) • [Database Schema](#-database-schema--er-diagram) • [Getting Started](#-getting-started) • [API Reference](#-api-endpoints)

</div>

---

## ✨ Key Features

- 🎴 **Spaced Repetition Flashcards**: Supercharge memory retention with customizable flashcard sets, ratings, and interactive study/match modes.
- 🤖 **AI Study Buddy & Chat**: Real-time interactive AI tutoring powered by contextual learning models with chat history persistence.
- 🧮 **Step-by-Step Problem Solver**: Multimodal mathematical, scientific, and logical problem solving with step breakdowns, camera scan, hint mode, concept maps, formula cards, and batch execution.
- 📝 **AI Exam Cloning**: Automatically generate realistic practice exams, mock tests tailored to course curricula, review queues, badges, leaderboards, and live collaborative exam sessions.
- 👨‍🏫 **Teach-Back Feynman Technique**: Active recall evaluation where students teach concepts back to an AI evaluator with instant scoring and feedback.
- 🔬 **Deep Research Synthesis**: Generate structured academic synthesis reports, literature summaries, multi-stage progress tracking, and report exports.
- 🗺️ **Adaptive Learning Paths**: Multi-step structured learning trajectories with customizable milestones and progress tracking.
- 📄 **Smart Document Management**: PDF/Image OCR text extraction, document storage, and automated note generation.
- 📊 **Gamification & Analytics**: Earn XP points, level up, unlock achievement badges, maintain daily study streaks, and view progress heatmaps with Recharts.
- 📰 **Blog & Knowledge Hub**: Full-featured blog with category navigation, article ratings, and interactive commenting.

---

## 🏗️ System Architecture

Studyield follows a **Decoupled 3-Tier Enterprise Architecture**:

```
                       +-----------------------------------+
                       |    React 19 + TypeScript SPA      |
                       |      (Vite Server - Port 5189)    |
                       +-----------------+-----------------+
                                         |
                                 REST API (JSON / JWT)
                                         |
                       +-----------------v-----------------+
                       |    Spring Boot 3.4 API Server     |
                       |   (Spring MVC, Security, JPA)     |
                       |       (Context Path: /api)        |
                       +-----------------+-----------------+
                                         |
                                 Hibernate ORM (JDBC)
                                         |
                       +-----------------v-----------------+
                       |    MySQL Relational Database      |
                       |       (Port 3306 / InnoDB)        |
                       +-----------------------------------+
```

---

## 📊 Database Schema & ER Diagram

The backend maps **23 JPA entities** directly to MySQL tables:

```mermaid
erDiagram
    USERS ||--o{ STUDY_SETS : owns
    USERS ||--o{ NOTES : creates
    USERS ||--o{ QUIZZES : creates
    USERS ||--o{ QUIZ_ATTEMPTS : submits
    USERS ||--o{ EXAM_CLONES : generates
    USERS ||--o{ EXAM_ATTEMPTS : completes
    USERS ||--o{ EXAM_BOOKMARKS : saves
    USERS ||--o{ USER_EXAM_BADGES : earns
    USERS ||--o{ PROBLEM_SOLVING_SESSIONS : solves
    USERS ||--o{ PROBLEM_BOOKMARKS : saves
    USERS ||--o{ TEACH_BACK_SESSIONS : records
    USERS ||--o{ RESEARCH_SESSIONS : conducts
    USERS ||--o{ LEARNING_PATHS : follows
    USERS ||--o{ DOCUMENTS : uploads
    USERS ||--o{ NOTIFICATIONS : receives
    USERS ||--o{ SUBSCRIPTIONS : subscribes

    STUDY_SETS ||--o{ FLASHCARDS : contains
    STUDY_SETS ||--o{ NOTES : organizes
    STUDY_SETS ||--o{ QUIZZES : generates
    STUDY_SETS ||--o{ DOCUMENTS : attaches

    QUIZZES ||--o{ QUIZ_QUESTIONS : contains
    QUIZZES ||--o{ QUIZ_ATTEMPTS : tracks

    EXAM_CLONES ||--o{ EXAM_QUESTIONS : contains
    EXAM_CLONES ||--o{ EXAM_ATTEMPTS : tracks

    BLOG_POSTS ||--o{ BLOG_COMMENTS : receives
    BLOG_POSTS ||--o{ BLOG_RATINGS : rates

    USERS {
        uuid id PK
        string email UK
        string password
        string name
        string role
        int xp_points
        int level
        int streak_count
        timestamp created_at
    }

    STUDY_SETS {
        uuid id PK
        uuid user_id FK
        string title
        string description
        string subject
        string visibility
    }

    FLASHCARDS {
        uuid id PK
        uuid study_set_id FK
        text front
        text back
        string hint
        json tags_json
    }

    NOTES {
        uuid id PK
        uuid user_id FK
        uuid study_set_id FK
        string title
        text content
        string tags
        boolean is_pinned
    }

    QUIZZES {
        uuid id PK
        uuid user_id FK
        uuid study_set_id FK
        string title
        string description
        int time_limit_minutes
        boolean is_ai_generated
    }

    QUIZ_QUESTIONS {
        uuid id PK
        uuid quiz_id FK
        text question
        json options_json
        int correct_answer_index
        text explanation
    }

    QUIZ_ATTEMPTS {
        uuid id PK
        uuid user_id FK
        uuid quiz_id FK
        int score
        int total_questions
        double percentage
    }

    EXAM_CLONES {
        uuid id PK
        uuid user_id FK
        string title
        string description
        string exam_type
        int total_questions
        string difficulty
    }

    EXAM_QUESTIONS {
        uuid id PK
        uuid exam_clone_id FK
        text question
        json options_json
        int correct_answer_index
        text explanation
    }

    EXAM_ATTEMPTS {
        uuid id PK
        uuid user_id FK
        uuid exam_clone_id FK
        int score
        int total_questions
        double percentage
    }

    PROBLEM_SOLVING_SESSIONS {
        uuid id PK
        uuid user_id FK
        text problem_text
        string subject
        json solution_json
    }

    TEACH_BACK_SESSIONS {
        uuid id PK
        uuid user_id FK
        string topic
        text explanation
        text ai_feedback
        int score
    }

    RESEARCH_SESSIONS {
        uuid id PK
        uuid user_id FK
        string topic
        string depth
        text synthesis_report
        string status
    }

    LEARNING_PATHS {
        uuid id PK
        uuid user_id FK
        string title
        string description
        string target_role
        json milestones_json
    }

    DOCUMENTS {
        uuid id PK
        uuid user_id FK
        uuid study_set_id FK
        string title
        string filename
        string file_url
        long file_size
        string file_type
        text extracted_text
    }

    NOTIFICATIONS {
        uuid id PK
        uuid user_id FK
        string title
        string message
        string type
        boolean is_read
    }

    SUBSCRIPTIONS {
        uuid id PK
        uuid user_id FK
        string plan
        string status
        timestamp current_period_start
        timestamp current_period_end
    }

    BLOG_POSTS {
        uuid id PK
        string title
        string slug UK
        string excerpt
        text content
        string author
        string category
    }

    BLOG_COMMENTS {
        uuid id PK
        uuid post_id FK
        string author_name
        string author_email
        text content
    }

    BLOG_RATINGS {
        uuid id PK
        uuid post_id FK
        string user_ip
        int rating
    }
```

---

## ⚡ Getting Started

### Prerequisites

- **Java JDK**: `21` or `25`
- **Node.js**: `v18.0.0+`
- **MySQL Server**: `8.0+`
- **Build Tools**: Maven Wrapper (`mvnw.cmd` / `./mvnw`) & `npm`

---

### Step 1: Database Setup

Ensure MySQL Server is running on port `3306`, then create the database:

```sql
CREATE DATABASE IF NOT EXISTS studyield;
```

---

### Step 2: Backend Setup (Spring Boot)

Open a terminal and navigate to the backend directory:

AI features use Groq's `openai/gpt-oss-120b` by default. Create a key on the
[Groq Free plan](https://console.groq.com/keys), copy `backend/.env.example` to
`backend/.env`, and fill in `GROQ_API_KEY`. Start the backend from `backend/`;
Spring Boot loads that directory's `.env` automatically. This file is Git-ignored.
Use plain `KEY=value` lines without shell `export` or surrounding quotes. Deployment
environment variables override the file. Never put provider keys in frontend code.

Groq currently lists 30 requests/minute, 1,000 requests/day, 8,000 tokens/minute,
and 200,000 tokens/day for this model on its Free plan; the first limit reached
applies. Check your [account limits](https://console.groq.com/settings/limits).
The optional OpenRouter fallback uses `openrouter/free` and remains disabled
unless you add `OPENROUTER_API_KEY`; its free-model capacity is lower and model
selection can vary. Explicit model overrides or a paid provider account can incur
charges. With no configured key, some features retain the original demo-content
fallbacks. A configured provider failure now returns an error rather than silently
claiming that sample content came from the provider.

For deployment, set `JWT_SECRET` to a private, random value of at least 64 characters.
Local development generates a new signing secret on each backend restart, which
invalidates old login tokens. The `h2` profile uses an in-memory database and loses
its data when stopped; use it only for disposable local testing.

```bash
cd backend

# Windows PowerShell / CMD
.\mvnw.cmd clean compile
.\mvnw.cmd spring-boot:run

# Linux / macOS
./mvnw clean compile
./mvnw spring-boot:run
```

> **Backend API Base URL**: `http://localhost:8080/api`  
> **Swagger API Documentation**: `http://localhost:8080/api/swagger-ui.html`

---

### Step 3: Frontend Setup (React + Vite)

Open a second terminal and navigate to the frontend directory:

```bash
cd frontend

# Install dependencies
npm install

# Check TypeScript definitions
npm run build:check

# Start Vite Development Server
npm run dev
```

> **Frontend Application URL**: `http://localhost:5189/`

The development server proxies `/api` to `http://127.0.0.1:8080`. Production hosting
must route `/api` to the backend, or supply `VITE_API_URL` when building the frontend.
The bundled static Nginx configuration does not configure a backend reverse proxy.

### Local regression checks

Start the backend with disposable data, from `backend/`:

```bash
JAVA_HOME=/path/to/jdk-21 sh mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

From the repository root run `python3 scripts/e2e_api.py`. It creates synthetic
accounts and data, exercises real AI calls, and consumes the configured provider's
quota. Never run this script against a production database. It checks authentication,
user isolation, study sets, reviews, notes, documents, preferences, chat and streaming,
quiz grading/history, exams, problem solving, teach-back, research, learning paths,
PDF/text imports, validation, and password changes. Image OCR and audio transcription
were additionally checked with synthetic PNG/WAV files through the live Groq API.

Run `sh mvnw test` in `backend/`, and `npm run build`, `npm run lint`, and `npm audit`
in `frontend/` for unit, compiler, lint, and dependency checks.

Passing these checks does not certify every advertised screen. Known incomplete
areas include live Socket.IO quizzes/collaborative exams (no server implementation),
subscription and knowledge-base routes, Google/Apple login, email recovery and
verification, account deletion, website/YouTube extraction, blog interactions,
analytics activity/retention tracking, quiz formats other than multiple choice,
and several exam/batch-solver helpers. Some of those handlers still return placeholders;
website/YouTube output must not be treated as an extracted source. Research currently
generates an AI synthesis and suggested links, rather than performing verified web
retrieval. MySQL persistence, production hosting, and multiple-device sessions need
separate validation. Lint currently reports 13 warnings, with no errors.

---

## 📂 Project Structure

```
Srijas Project/
├── backend/
│   ├── pom.xml                                  # Maven dependencies (JDK 21/25, Spring Boot 3.4.2)
│   └── src/main/java/com/studyield/backend/
│       ├── config/                              # CORS, Security & Swagger OpenAPI configs
│       ├── controller/                          # 17 REST API Endpoints (@RestController)
│       ├── dto/                                 # Request & Response Payload DTOs (9 modules)
│       ├── entity/                              # 23 JPA Relational Entities (Builder pattern)
│       ├── repository/                          # 23 Spring Data JPA Interfaces
│       ├── security/                            # JWT Token Provider, UserDetails & Filters
│       └── service/                             # 15 Business Logic Services (@Service)
└── frontend/
    ├── package.json                             # Dependencies & scripts
    ├── vite.config.ts                           # Vite configuration (Port 5189)
    └── src/
        ├── App.tsx                              # React Router 7 setup (76 defined routes)
        ├── components/                          # UI Primitives & Feature components
        ├── config/                              # Centralized API endpoint registry
        ├── contexts/                            # Global AuthContext provider
        ├── layouts/                             # Public & Dashboard Layout wrappers
        ├── pages/                               # 74 Page View containers (Public & Dashboard)
        ├── services/                            # Axios API client with auto-refresh interceptors
        ├── stores/                              # 8 Zustand state stores
        └── types/                               # TypeScript domain model definitions
```

---

## 📡 Core API Endpoints

| Category | Method | Endpoint | Description |
| :--- | :--- | :--- | :--- |
| **Auth** | `POST` | `/api/auth/register` | Register a new user account |
| **Auth** | `POST` | `/api/auth/login` | Authenticate user & return JWT token |
| **Auth** | `GET` | `/api/users/me` | Fetch authenticated user profile |
| **Users** | `GET` | `/api/users/me/stats` | Retrieve user XP, level, and streak stats |
| **Study Sets** | `GET` | `/api/study-sets` | List all study sets owned by user |
| **Study Sets** | `POST` | `/api/study-sets` | Create a new study set |
| **Flashcards** | `GET` | `/api/study-sets/{id}/flashcards` | List flashcards for a study set |
| **Flashcards** | `POST` | `/api/study-sets/{id}/flashcards` | Add flashcard to study set |
| **Quizzes** | `POST` | `/api/quizzes/generate` | Generate AI-driven quiz |
| **Quizzes** | `POST` | `/api/quizzes/{id}/attempts` | Submit quiz attempt answers |
| **Exam Clones**| `POST` | `/api/exam-clones` | Create AI cloned practice exam |
| **Exam Clones**| `POST` | `/api/exam-clones/{id}/attempt` | Submit practice exam attempt |
| **Problem Solver** | `POST` | `/api/problem-solver` | Execute multi-step problem solver |
| **Teach-Back** | `POST` | `/api/teach-back` | Initialize Feynman teach-back session |
| **Teach-Back** | `POST` | `/api/teach-back/{id}/submit` | Submit explanation for AI scoring |
| **Research** | `POST` | `/api/research` | Synthesize deep research report |
| **Learning Paths**| `GET` | `/api/learning-paths` | Fetch user learning trajectories |
| **Documents** | `POST` | `/api/documents` | Upload and parse document content |
| **Notifications** | `GET` | `/api/notifications` | List user notifications |
| **Blog** | `GET` | `/api/blog` | Fetch public blog posts |

---

## 📄 License

Distributed under the MIT License. See `LICENSE` for more information.
