# Studyield — Full-Stack Project Guide & Architecture Handbook

This guide provides a comprehensive breakdown of the Studyield Full-Stack platform. It is designed to help team members, developers, and candidates explain the project architecture, file connections, database design, and end-to-end data flow to an interviewer or technical lead.

---

## 📌 Executive Overview

**Studyield** is an enterprise-grade AI-powered learning platform designed to help students retain information efficiently. It incorporates modern evidence-based learning techniques including Spaced Repetition Flashcards, Feynman Teach-Back Evaluations, Step-by-Step Multimodal Problem Solving, AI Exam Cloning, Deep Research Synthesis, and Adaptive Learning Paths.

- **Frontend**: React 19.2, TypeScript 5.9, TailwindCSS 3.4, Vite 7.2 (Dev Server Port `5189`)
- **Backend**: Java 21/25, Spring Boot 3.4.2, Hibernate 6 ORM / JPA, Spring Security (JWT), Springdoc OpenAPI 2.8.5 (API Port `8080`, Context Path `/api`)
- **Database**: MySQL 8.0+ / 26.7 (`studyield` DB, Port `3306`)

---

## 🔄 End-to-End Full-Stack Data Flow (How Files Connect)

Here is the exact step-by-step lifecycle of a request (e.g. Creating a Flashcard or Submitting a Quiz):

```
┌────────────────────────────────┐       HTTP JSON       ┌──────────────────────────────┐
│  React 19 SPA (Port 5189)      │ ────────────────────> │  Spring Boot API Server      │
│  `frontend/src/pages/...`      │ <──────────────────── │  (Port 8080 /api)            │
└────────────────────────────────┘       JSON Response   └──────────────┬───────────────┘
                                                                        │
                                                                        ▼
                                                         ┌──────────────────────────────┐
                                                         │  JwtAuthenticationFilter     │
                                                         │  (Validates Bearer Token)    │
                                                         └──────────────┬───────────────┘
                                                                        │
                                                                        ▼
                                                         ┌──────────────────────────────┐
                                                         │  FlashcardController.java    │
                                                         │  (@RestController)           │
                                                         └──────────────┬───────────────┘
                                                                        │ Passes DTO
                                                                        ▼
                                                         ┌──────────────────────────────┐
                                                         │  FlashcardService.java       │
                                                         │  (@Service, @Transactional)  │
                                                         └──────────────┬───────────────┘
                                                                        │ Uses Entity & Builder
                                                                        ▼
                                                         ┌──────────────────────────────┐
                                                         │  FlashcardRepository.java    │
                                                         │  (Spring Data JPA Interface) │
                                                         └──────────────┬───────────────┘
                                                                        │ Hibernate ORM SQL
                                                                        ▼
                                                         ┌──────────────────────────────┐
                                                         │  MySQL Database (Port 3306)  │
                                                         │  `flashcards` Table          │
                                                         └──────────────────────────────┘
```

### Detailed Request Flow:
1. **User Interaction**: User clicks "Create Flashcard" in `frontend/src/pages/dashboard/AddFlashcardPage.tsx`.
2. **API Service Call**: `flashcardService.create()` in `frontend/src/services/api.ts` makes an HTTP `POST` request to `/api/study-sets/{id}/flashcards`.
3. **Axios Interceptor**: Outbound Axios request automatically attaches the user's JWT token in the `Authorization: Bearer <token>` header.
4. **Spring Security Filter**: Request passes through `JwtAuthenticationFilter.java` in `backend/src/main/java/com/studyield/backend/security/`. The filter validates the token signature via `JwtTokenProvider.java` and loads the user's principal into the Spring `SecurityContextHolder`.
5. **Controller Layer**: Request lands on `FlashcardController.java` (`@RestController`). The JSON body is automatically deserialized into a Java DTO (`CreateFlashcardRequest`).
6. **Service Layer**: Controller invokes `flashcardService.createFlashcard(studySetId, req)` in `FlashcardService.java` (`@Service`). Business logic is executed inside a `@Transactional` block.
7. **JPA Entity & Builder**: Service retrieves the parent `StudySet` entity and instantiates a new `Flashcard` entity using `Flashcard.builder()`.
8. **Repository & Hibernate ORM**: Service calls `flashcardRepository.save(card)` (`JpaRepository`). Hibernate ORM converts the Java entity into an SQL `INSERT INTO flashcards (...) VALUES (...)` statement.
9. **MySQL Execution**: MySQL JDBC Driver (`com.mysql.cj.jdbc.Driver`) executes the SQL query against the `studyield` database on `localhost:3306`.
10. **Response**: MySQL returns auto-generated UUID primary keys -> Hibernate returns saved `Flashcard` entity -> Service returns Entity to Controller -> Controller wraps it in `ResponseEntity.ok(...)` -> React receives JSON and updates UI state instantly.

---

## 🏢 Layered System Architecture

### 1. Backend Architecture (Spring Boot 3.4 & Hibernate)
The backend follows the standard **N-Tier Layered Architecture**:
- **Controller Layer** (`com.studyield.backend.controller`): 17 controllers handling HTTP routing under `/api`, input validation, status codes (`200 OK`, `401 Unauthorized`, `404 Not Found`).
- **Service Layer** (`com.studyield.backend.service`): 15 services enforcing business domain logic, rules, algorithms (e.g. Spaced Repetition interval calculation), and database transactions (`@Transactional`).
- **Repository Layer** (`com.studyield.backend.repository`): 23 interfaces extending `JpaRepository<Entity, UUID>`, eliminating raw SQL boilerplate while allowing custom derived query methods.
- **Entity Layer** (`com.studyield.backend.entity`): 23 pure Java JPA entities mapped to MySQL tables with explicit getters, setters, constructors, and builder inner classes for 100% JDK 21/25 compatibility.
- **Security & Config Layer** (`com.studyield.backend.security` / `config`): Configures stateless session management, CORS origins (`http://localhost:5189`), password hashing using BCrypt, JWT validation, and OpenAPI Swagger documentation.

### 2. Database Architecture (MySQL & Hibernate)
- **Engine**: MySQL InnoDB storage engine with full ACID transactional compliance.
- **Auto Schema DDL**: Spring Boot uses `spring.jpa.hibernate.ddl-auto=update` to synchronize JPA entity definitions with MySQL tables on application startup.
- **23 Entity Mappings**:
  - `User` 1-to-Many `StudySet`, `Note`, `Quiz`, `ExamClone`, `TeachBackSession`, `ResearchSession`, `LearningPath`, `DocumentEntity`, `Notification`, `Subscription`.
  - `StudySet` 1-to-Many `Flashcard`, `Note`, `Quiz`, `DocumentEntity`.
  - `Quiz` 1-to-Many `QuizQuestion`, `QuizAttempt`.
  - `ExamClone` 1-to-Many `ExamQuestion`, `ExamAttempt`.
  - `BlogPost` 1-to-Many `BlogComment`, `BlogRating`.

### 3. Frontend Architecture (React 19 & TypeScript 5.9)
- **Router Layer** (`App.tsx`): Declarative routing with `react-router-dom` managing 76 public and protected routes across 74 page containers.
- **Layout System** (`PublicLayout.tsx` / `DashboardLayout.tsx`): Shared structural wrappers containing responsive navigation sidebars, headers, mobile drawers, and user menus.
- **Context & State Management**:
  - `AuthContext.tsx`: Manages authentication state (login, register, logout, current user profile).
  - `8 Zustand Stores`: Manage localized feature state (`useGamificationStore`, `useNotesStore`, `useFlashcardsStore`, `useLiveQuizStore`, `useNotificationsStore`, `useProblemSolverStore`, `useStudySetsStore`).
- **API Client Abstraction** (`services/api.ts`): Centralized Axios instance with base URL `http://localhost:8080/api`, request/response interceptors for automatic JWT token injection, 401 token refresh, and full-screen global error handling.

---

## 🎙️ Interviewer Explanation Guide (How to Pitch & Explain)

If an interviewer asks you to explain this project, use this structured response:

### 1. High-Level Pitch (30 Seconds)
> "Studyield is an enterprise-grade full-stack AI-driven learning platform built with Spring Boot 3.4, Hibernate, MySQL 8.0, and React 19 TypeScript. It features spaced repetition flashcards, automated AI quiz generation, step-by-step multimodal problem solving, exam cloning, Feynman teach-back evaluation, and deep research synthesis. The application follows a clean 3-tier architecture with stateless JWT authentication, RESTful APIs, and full relational database persistence."

### 2. How Authentication Works
> "Authentication is stateless using JSON Web Tokens (JWT). When a user registers or logs in via `AuthController`, password comparison is performed using Spring Security's `BCryptPasswordEncoder`. Upon success, `JwtTokenProvider` signs a JWT containing the user ID and expiration. On subsequent requests, `JwtAuthenticationFilter` intercepts the request header, validates the signature, and sets the SecurityContext."

### 3. How Data Persistence Works
> "We use Spring Data JPA backed by Hibernate ORM connected to MySQL Server over JDBC. Tables and foreign key constraints are mapped declaratively using JPA annotations like `@Entity`, `@Table`, `@ManyToOne`, and `@JoinColumn`. Hibernate handles Object-Relational Mapping, while `JpaRepository` derived queries handle data retrieval without manual SQL."

### 4. Technical Challenge & Solution
> "One key technical challenge was ensuring complete compatibility with Java 25. Standard Lombok bytecode reflection failed on JDK 25 due to internal javac changes. To solve this cleanly, we refactored all 23 entities and DTOs into pure, standard Java classes with explicit getters, setters, constructors, and builder inner classes, guaranteeing 100% JVM compatibility without external annotation processing hacks."

---

## 🛠️ Verification Commands

```powershell
# Verify Backend Compilation (Windows)
cd backend
.\mvnw.cmd clean compile

# Run Backend with MySQL
.\mvnw.cmd spring-boot:run

# Verify Frontend Type Checking (Windows cmd / PowerShell)
cd ../frontend
cmd /c npm run build:check

# Build Frontend for Production
cmd /c npm run build

# Launch Frontend Dev Server (Port 5189)
cmd /c npm run dev
```

For Linux / macOS:

```bash
# Verify Backend Compilation
cd backend
./mvnw clean compile
./mvnw spring-boot:run

# Frontend Commands
cd ../frontend
npm run build:check
npm run build
npm run dev
```
