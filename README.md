# UArizona Scholarship Application Management System (UASAMS)

A full-stack Spring Boot web application developed for the **University of Arizona College of Engineering (SFWE 301)** to streamline, automate, and manage the scholarship creation, application, review, and award lifecycle.

---

## Tech Stack

- **Backend:** Java 17+, Spring Boot (Spring MVC, Spring Data JPA, Spring Security)
- **Frontend:** Server-Side Thymeleaf Templates (HTML/CSS)
- **Database:** H2 Embedded File Database (`jdbc:h2:file:./data/uasamsdb`)
- **Build Tool:** Apache Maven (with included Maven Wrapper `./mvnw`)

---

## Architecture & Project Structure

UASAMS follows standard Spring Boot MVC layered architecture (`org.team2.UASAMS`):

```text
UASAMS/
├── api-tests/                     # Reference Postman collection
├── data/                          # Embedded H2 database files (uasamsdb.mv.db)
├── uploads/applications/          # Uploaded applicant supporting documents
├── src/main/
│   ├── java/org/team2/UASAMS/
│   │   ├── Configs/               # Spring Security & file storage configuration
│   │   ├── Controllers/           # Spring MVC controllers serving Thymeleaf views
│   │   ├── Entities/              # JPA entities & domain enums (User, Scholarship, Application, etc.)
│   │   ├── Repos/                 # Spring Data JPA repositories
│   │   ├── Seed/                  # Database seeding profile (@Profile("seed"))
│   │   └── Services/              # Core business logic & transaction management
│   └── resources/
│       ├── application.properties # H2, JPA, and multipart upload settings
│       └── templates/             # Role-specific Thymeleaf HTML views & fragments
└── pom.xml
```

### Primary Subsystems

- **Authentication & Role-Based Access Control (RBAC):** Spring Security form-based authentication supporting `ROLE_GUEST`, `ROLE_STUDENT`, `ROLE_REVIEWER`, `ROLE_STAFF`, `ROLE_SUPPORT`, `ROLE_PROVIDER`, `ROLE_STEWARD`, and `ROLE_ADMIN`, plus student academic onboarding (`User` promotion to `StudentUser`).
- **Scholarship Management:** Lifecycle management (`DRAFT`, `OPEN`, `CLOSED`, `ARCHIVED`), eligible major restrictions, disbursement instructions, and per-scholarship dynamic questions (`TEXT`, `NUMBER`, `ENUM`).
- **Student Application & Document Portal:** Dynamic scholarship discovery/filtering, draft saving/deletion, deadline and status enforcement, and multipart file attachments (up to 10 MB per file / 25 MB per request).
- **Committee Review & Award Selection:** Reviewer dashboard for inspecting submitted applications, scoring (`1–10`) with comments, and persistence of panel award decisions (`AwardSelection`).

---

## Implemented Features & SRVM Traceability

The table below maps implemented backend capabilities to the **Software Requirements Verification Matrix (SRVM)** (`SFWE262-LLR-25` through `LLR-36`):

| Requirement ID | Feature | Implementation Summary | Verification Status |
| :--- | :--- | :--- | :--- |
| **SFWE262-LLR-25** | Credential Authentication | Validates user credentials against enabled accounts and routes to role-specific dashboards (`CustomSuccessHandler`). | **PASS** |
| **SFWE262-LLR-26** | Role-Based Access Control | Enforces endpoint-level permissions across Student, Reviewer, Faculty/Support, and Admin routes (returning HTTP `403 Forbidden` for unauthorized access). | **PASS** |
| **SFWE262-LLR-27** | Scholarship Records | Creates, retrieves, updates, and persists scholarship metadata (name, description, award amount, eligible majors, deadline, provider contact, disbursement instructions). | **PASS** |
| **SFWE262-LLR-28** | Configurable Questions | Stores required and optional questions (`TEXT`, `NUMBER`, `ENUM`) scoped independently to each scholarship. | **PASS** |
| **SFWE262-LLR-29** | Publication Lifecycle | Tracks `DRAFT`, `OPEN`, `CLOSED`, and `ARCHIVED` states and blocks new applications to non-open scholarships. | **PASS** |
| **SFWE262-LLR-30** | Submission Validation | Validates required questions/files upon submission, records submission timestamp, and displays confirmation feedback. | **PASS** |
| **SFWE262-LLR-31** | Deadline Enforcement | Rejects application submissions once system time passes the scholarship's configured deadline. | **PASS** |
| **SFWE262-LLR-32** | Document Association | Stores uploaded applicant files on disk (`uploads/applications`) linked to the application ID and restricts retrieval to authorized users. | **PASS** |
| **SFWE262-LLR-33** | Scholarship Search | Filters open scholarships by keyword, eligible major, and minimum/maximum award amount. | **PASS** |
| **SFWE262-LLR-34** | Applicant Search | Allows authorized faculty/staff to filter registered students by student ID, first/last name, major, minimum GPA, and birthday range. | **PASS** |
| **SFWE262-LLR-35** | Application Reviews | Stores reviewer ratings (`1–10`), comments, and auto-generated timestamps linked to the target application. | **PASS** |
| **SFWE262-LLR-36** | Award Decisions | Backend entity/service (`AwardSelection` & `AwardSelectionService`) persists final award decisions, decision dates, and statuses (`SELECTED`, `DISBURSED`, etc.) for closed scholarships. | **Backend Implemented** *(UI integration pending)* |

---

## Unimplemented Features & Future Enhancements

While the core backend domain model, persistence layer, and Spring MVC workflows were prioritized for the prototype, the following features from the initial project vision are planned for future iterations:

- **Award Selection UI Controller:** Exposing `AwardSelectionService` through dedicated Spring MVC endpoints so administrators/stewards can finalize and disburse awards directly from the web UI (`SFWE262-LLR-36`).
- **Automated Notifications System:** Email alerts and in-app notifications for upcoming deadlines, application submission confirmations, and award decisions.
- **Automated Eligibility Pre-Screening & Algorithmic Matching:** Automatic filtering/ranking of applicants based on GPA, major, and custom criteria prior to committee review.
- **Reporting & Analytics Engine:** Exportable candidate demographic reports, reviewer score aggregations, and disbursement tracking summaries.
- **Donor / Sponsor Self-Service Portal:** Dedicated UI workflows allowing external sponsors (`ROLE_PROVIDER`) to propose scholarships and monitor funding balances directly.

---

## Spring MVC Endpoints Overview

Because UASAMS uses server-side **Spring MVC** (`@Controller`) rather than stateless JSON REST APIs, endpoints accept standard HTML form/query parameters and return Thymeleaf views or HTTP redirects.

### Authentication, Onboarding & Dashboards
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/login` | Public | Renders the sign-in page. |
| `GET` / `POST` | `/register` | Public | Renders registration form and creates a base `User` (`ROLE_GUEST`). |
| `GET` / `POST` | `/student/signup` | Authenticated | Promotes a base `User` to a `StudentUser` with academic profile details (Student ID, Major, GPA, DOB, Graduation Date). |
| `GET` | `/guest/home` | Guest | Guest landing page with prompt to complete student profile onboarding. |
| `GET` | `/student/home` | Student | Student dashboard displaying academic profile and navigation. |
| `GET` | `/faculty/home` | Faculty / Staff / Admin | Staff & faculty portal landing page. |

### Student Scholarship Discovery & Applications
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/student/scholarships` | Lists `OPEN` scholarships with optional query filters (`keyword`, `major`, `minAward`, `maxAward`). |
| `POST` | `/student/applications/start/{scholarshipId}` | Starts a new `DRAFT` application or resumes an existing one for the scholarship. |
| `GET` | `/student/applications/{id}` | Displays the application form, dynamic scholarship questions, saved answers, and uploaded documents. |
| `POST` | `/student/applications/{id}/save` | Saves partial draft responses and multipart file uploads without submitting. |
| `POST` | `/student/applications/{id}/submit` | Validates required fields/files, enforces deadline, and marks the application `SUBMITTED`. |
| `POST` | `/student/applications/{id}/delete` | Deletes an unsubmitted `DRAFT` application. |

### Faculty & Support Scholarship / Applicant Management
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/faculty/applicants` | Searches registered students by `studentIdNum`, `firstName`, `lastName`, `major`, `minGpa`, `birthdayFrom`, and `birthdayTo`. |
| `GET` | `/support/scholarships` | Lists all scholarships across all statuses (`DRAFT`, `OPEN`, `CLOSED`, `ARCHIVED`). |
| `GET` / `POST` | `/support/scholarships/create` | Renders creation form and creates a new scholarship. |
| `GET` | `/support/scholarships/{scholarshipId}/edit` | Displays the unified scholarship editor, lifecycle controls, and question builder. |
| `POST` | `/support/scholarships/{scholarshipId}/update` | Updates scholarship details, eligible majors, deadline, and disbursement instructions. |
| `POST` | `/support/scholarships/{scholarshipId}/publish` | Transitions a valid scholarship to `OPEN`. |
| `POST` | `/support/scholarships/{scholarshipId}/close` | Transitions an `OPEN` scholarship to `CLOSED`. |
| `POST` | `/support/scholarships/{scholarshipId}/archive` | Transitions a `CLOSED` scholarship to `ARCHIVED`. |
| `POST` | `/support/scholarships/{scholarshipId}/questions/add` | Adds a `TEXT`, `NUMBER`, or `ENUM` question to the scholarship. |
| `POST` | `/support/scholarships/{scholarshipId}/questions/{questionId}/delete` | Removes a question from the scholarship. |

### Committee Reviewer Portal
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/reviewer` | Lists all `SUBMITTED` applications awaiting committee review. |
| `GET` | `/reviewer/applications/{id}` | Displays applicant profile, answers, attachments, and review form. |
| `POST` | `/reviewer/applications/{id}/review` | Creates or updates the reviewer's rating (`1–10`) and comments. |
| `POST` | `/reviewer/applications/{applicationId}/reviews/{reviewId}/delete` | Deletes an existing review evaluation. |

---

## Getting Started

### Prerequisites
- **Java Development Kit (JDK):** Version 17 or higher
- **Git** *(Maven is bundled via `./mvnw` / `mvnw.cmd`, so a global Maven installation is optional)*

### Installation & Setup

1. **Clone the repository:**
   ```bash
   git clone [<repository-url>](https://github.com/josephc8464/UASAMS)
   cd UASAMS
   ```

2. **(Optional) Reset the H2 Database for a Clean Refresh:**
   UASAMS uses a file-based H2 database stored in `./data/uasamsdb.mv.db`. Because `SeedData` skips initialization if records already exist, delete the existing database files whenever you want a clean reset:
   ```bash
   # macOS / Linux
   rm -f ./data/uasamsdb*

   # Windows (PowerShell)
   Remove-Item .\data\uasamsdb* -ErrorAction SilentlyContinue
   ```

3. **Run the application with the `seed` profile active:**
   ```bash
   # macOS / Linux
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=seed

   # Windows (CMD / PowerShell)
   mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=seed
   ```
   If you are running into issues getting the seed profile to work on Windows,
   you may need to include aprostrophes around the seed profile.
   ```bash
   # Windows (CMD / PowerShell)
   mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=seed"
   ```
   
5. **Access the Application & H2 Console:**
   - **Web Application:** `http://localhost:8080/login`
   - **H2 Database Console:** `http://localhost:8080/h2-console`
     - **JDBC URL:** `jdbc:h2:file:./data/uasamsdb`
     - **Username:** `sa`
     - **Password:** `password`

---

## Demo Accounts (Seed Data)

When started with `-Dspring-boot.run.profiles=seed` on an empty database, the following accounts are created (all accounts use the password **`password`**):

| Role(s) | Username | Email | Notes |
| :--- | :--- | :--- | :--- |
| **Admin / Steward / Reviewer** | `admin` | `admin@uasams.edu` | Full administrative & review privileges |
| **Reviewer** | `reviewer1` | `mchen@uasams.edu` | Committee reviewer (`Marcus Chen`) |
| **Reviewer / Staff** | `reviewer2` | `ppatel@uasams.edu` | Committee reviewer & staff (`Priya Patel`) |
| **Support / Staff** | `support1` | `support@uasams.edu` | Scholarship & applicant management (`Elena Gomez`) |
| **Provider / Sponsor** | `provider1` | `sponsor@aerocorp.com` | External scholarship sponsor (`David Raytheon`) |
| **Student (Software Eng.)** | `student1` | `arivera@uasams.edu` | Alex Rivera — GPA: `3.85`, 1 submitted app, 1 draft |
| **Student (CS & Eng.)** | `student2` | `mlin@uasams.edu` | Maya Lin — GPA: `3.94`, 1 submitted app, 1 disbursed award |
| **Student (Aerospace Eng.)** | `student3` | `jbrooks@uasams.edu` | Jordan Brooks — GPA: `3.42`, 1 submitted app |
| **Student (Biomedical Eng.)** | `student4` | `skowalski@uasams.edu` | Sophia Kowalski — GPA: `3.71` |
| **Student (Mechanical Eng.)** | `student5` | `loconnor@uasams.edu` | Liam O'Connor — GPA: `3.60`, 1 draft app |

---

## Contributors

**Team 2 — Awesome Sauce**  
University of Arizona — College of Engineering  
**Course:** SFWE 301 — Dr. Diana Saldaña Jiménez

- **Riceli Foster** *(Team Lead)* — Software Engineering
- **Joseph Corella** *(Back-End Lead)* — Computer Science & Engineering
- **Rachel Foreman** *(Systems Lead)* — Systems Engineering
- **Renee Harwood** *(Front-End Lead)* — Software Engineering
