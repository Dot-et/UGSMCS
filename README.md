# University Gate Specific Material Control System (UGSMCS)

A centralized web-based application designed to manage and control the movement of selected materials entering and leaving Debre Berhan University.

![Project](https://img.shields.io/badge/Project-UGSMCS-blue)
![Java](https://img.shields.io/badge/Backend-Java%20%7C%20Spring%20Boot-green)
![Frontend](https://img.shields.io/badge/Frontend-React%20%7C%20TypeScript%20%7C%20Vite-blue)
![Database](https://img.shields.io/badge/Database-PostgreSQL-blue)
![CI/CD](https://img.shields.io/badge/CI%2FCD-GitHub%20Actions-brightgreen)
![University](https://img.shields.io/badge/University-Debre%20Berhan%20University-orange)

---

## Table of Contents

- [Project Overview](#project-overview)
- [Problem Statement](#problem-statement)
- [Objectives](#objectives)
- [Key Features](#key-features)
- [User Roles](#user-roles)
- [System Architecture](#system-architecture)
- [Technology Stack](#technology-stack)
- [Project Structure](#project-structure)
- [Team Contributions and Branching](#team-contributions-and-branching)
- [System Requirements](#system-requirements)
- [Installation and Setup](#installation-and-setup)
- [Configuration](#configuration)
- [Running the Application](#running-the-application)
- [Testing](#testing)
- [CI/CD Pipeline](#cicd-pipeline)
- [System Workflow](#system-workflow)
- [Security](#security)
- [Deployment](#deployment)
- [Team Members](#team-members)
- [Future Improvements](#future-improvements)

---

## Project Overview

The University Gate Specific Material Control System (UGSMCS) is a centralized web-based application developed to improve the management and control of selected materials entering and leaving Debre Berhan University through its main gate.

The system enables authorized security officers and administrators to register people, manage material records, record entry and exit transactions, monitor available material quantities, and verify authorization before materials leave the university.

UGSMCS maintains centralized records of people, materials, transactions, and authorization activities to improve accountability, accuracy, and efficiency in university gate operations.

## Problem Statement

Traditional manual methods of controlling materials at university gates can result in inaccurate records, difficulties tracking material movements, unauthorized material removal, and limited transaction monitoring.

UGSMCS addresses these challenges by providing a centralized digital platform for recording, monitoring, and controlling material movements.

## Objectives

### General Objective

To develop a centralized web-based system that improves the management, monitoring, and control of selected materials entering and leaving Debre Berhan University.

### Specific Objectives

- Provide secure user authentication and access management.
- Register and manage students, staff, and guests.
- Register and manage selected materials.
- Record material entry and exit transactions.
- Monitor available material quantities.
- Verify authorization before material exit.
- Prevent unauthorized material removal.
- Maintain transaction history and audit records.
- Improve accountability and operational efficiency.

## Key Features

1. **User Authentication and Authorization** — Secure login, BCrypt password hashing, and role-based access control.
2. **Person Management** — Registration and management of students, university staff, and guests, including photograph upload.
3. **Material Management** — Registration and management of materials, categories, ownership types, approval status, and lifecycle states.
4. **Material Entry Management** — Recording materials entering the university with officer, date, and time.
5. **Material Exit Management** — Recording materials leaving the university and verifying authorization requirements.
6. **Quantity Balance Tracking** — Available quantity derived from the recorded current status of the material.
7. **Block Status Control** — Prevents exits when validation or authorization requirements are not satisfied, using the 8 defined block reasons.
8. **Authorization Management** — Per-category authorization rule configuration and verification recording.
9. **Transaction History** — Review and retrieval of previous entry and exit transactions.
10. **Audit Logging** — Recording administrative and record-changing activities.
11. **System Administration** — Managing user accounts, categories, rules, and restricted administrative operations.

## User Roles

| Role | Responsibilities |
|---|---|
| Administrator | Manages users, permissions, categories, authorization rules, and administrative operations. |
| Security Officer | Registers people and materials, verifies information, and records material entry and exit transactions. |

## System Architecture

```
          Authorized Users
      (Administrator / Security Officer)
                    |
                    v
               Web Browser
                    |
                    v
          React + TypeScript (Vite)
               Frontend
                    |
                    v
            Spring Boot REST API
                    |
                    v
              PostgreSQL Database
```

### Architecture Components

- **Frontend** — Provides the user interface (React + TypeScript + Vite).
- **Backend** — Handles business logic, authentication, authorization, and transaction processing (Java 17 + Spring Boot).
- **Database** — Stores user, person, material, transaction, and audit information (PostgreSQL).

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 17 | Backend programming language |
| Spring Boot 4.2 | Backend framework |
| Spring Security | Authentication and role-based authorization |
| React | Frontend UI library |
| TypeScript | Frontend programming language |
| Vite | Frontend build tool and dev server |
| PostgreSQL 18 | Database management |
| Maven Wrapper (`mvnw`) | Backend build and dependency management |
| JUnit 5 + Mockito | Backend testing |
| Vitest + React Testing Library | Frontend testing setup |
| GitHub Actions | CI/CD pipeline |
| Docker | Backend deployment image |
| Render | Hosting (backend + database + frontend) |
| Git & GitHub | Version control and collaboration |
| Jira | Agile project tracking |

## Project Structure

```
UGSMCS/
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/et/edu/dbu/ugsmcs/
│   │   │   │   ├── auth/
│   │   │   │   ├── audit/
│   │   │   │   ├── person/
│   │   │   │   ├── material/
│   │   │   │   ├── authorization/
│   │   │   │   ├── transaction/
│   │   │   │   └── shared/
│   │   │   └── resources/application.properties
│   │   └── test/                     ← 189 JUnit tests
│   └── pom.xml
├── frontend/
│   ├── src/
│   │   ├── api/
│   │   ├── auth/
│   │   ├── components/
│   │   ├── pages/
│   │   └── types/
│   ├── package.json
│   └── vite.config.ts
├── .github/workflows/ci.yml
├── Dockerfile
├── .gitignore
└── README.md
```

## Team Contributions and Branching

Each team member developed their module incrementally using dedicated branches and Jira tasks.

| Member | GitHub Account | Module | Branches Pushed |
|---|---|---|---|
| Member 1 | `Dot-et` | Auth, Users, Audit, Security | `member1-auth-entities`, `member1-auth-login`, `member1-auth-admin`, `member1-audit` |
| Member 2 | `silencesoza` | Person & Responsible Entity | `member2-person-entities`, `member2-person-service`, `member2-person-photo`, `member2-person-ui` |
| Member 3 | `neju-123` | Material, Categories, Authorization Rules | `member3-material-entities`, `member3-material-service`, `member3-authz-rules`, `member3-material-ui` |
| Member 4 | `eidu1219-droid` | Gate Entry/Exit, Transactions, History | `member4-tx-entities`, `member4-gate-rules`, `member4-gate-service`, `member4-history` |

All branches were merged into `main`.

## System Requirements

Before running the application, ensure that the following software is installed:

- Java Development Kit (JDK) 17+
- Node.js 22+ and npm
- PostgreSQL 14+
- Git
- Visual Studio Code or another suitable IDE
- Modern web browser (Chrome, Edge, Firefox)

## Installation and Setup

### Step 1: Clone the Repository

```bash
git clone https://github.com/silencesoza/UGSMCS.git
cd UGSMCS
```

### Step 2: Set Up the Database

Create a PostgreSQL database:

```sql
CREATE DATABASE ugsmcs;
```

### Step 3: Set Up the Backend

```bash
cd backend
./mvnw clean install
```

On Windows:

```powershell
cd backend
.\mvnw.cmd clean install
```

### Step 4: Set Up the Frontend

Open another terminal:

```bash
cd frontend
npm install
```

## Configuration

Configure the PostgreSQL connection in:

`backend/src/main/resources/application.properties`

Example:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/ugsmcs
spring.datasource.username=YOUR_DATABASE_USERNAME
spring.datasource.password=YOUR_DATABASE_PASSWORD
spring.datasource.driver-class-name=org.postgresql.Driver
spring.jpa.hibernate.ddl-auto=update
```

Or via environment variables (recommended; used on Render):

```
SPRING_DATASOURCE_URL
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
SPRING_JPA_HIBERNATE_DDL_AUTO=update
ADMIN_PASSWORD
```

Do not upload passwords or sensitive credentials to GitHub.

## Running the Application

### Start the Backend

From the backend directory:

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

The backend runs at `http://localhost:8080`.

### Start the Frontend

From the frontend directory:

```bash
npm run dev
```

The frontend runs at `http://localhost:5173`.

The backend, frontend, and database must be running and correctly configured for the application to operate.

## Testing

### Backend Tests (JUnit 5 + Mockito + Spring Boot Test)

```bash
cd backend
./mvnw test
```

On Windows:

```powershell
cd backend
.\mvnw.cmd test
```

Result: **189 tests run, 0 failures, 0 errors, 0 skipped — BUILD SUCCESS**.

To run one module's tests individually:

```powershell
.\mvnw.cmd test -Dtest=AuthServiceTest
.\mvnw.cmd test -Dtest=PersonServiceTest
.\mvnw.cmd test -Dtest=MaterialRecordServiceTest
.\mvnw.cmd test -Dtest=GateRulesTest
.\mvnw.cmd test -Dtest=GateServiceTest
.\mvnw.cmd test -Dtest=TransactionQueryServiceTest
```

### Frontend Build Verification

```bash
cd frontend
npm install
npx vite build
```

## CI/CD Pipeline

The GitHub Actions workflow is defined in `.github/workflows/ci.yml` and runs automatically on every push and pull request to `main`.

Jobs:

- **Backend Build & Package** — Sets up JDK 17 and runs `./mvnw clean package -DskipTests`.
- **Frontend Build & Verify** — Sets up Node.js 22, runs `npm install`, and verifies the production build with `npx vite build`.
- **Deployment Gate** — Runs on `main` pushes after both build jobs succeed.

View workflow runs at:

https://github.com/silencesoza/UGSMCS/actions

## System Workflow

### User Login

1. The user opens the application.
2. The user enters login credentials.
3. The backend verifies the credentials using BCrypt.
4. The system identifies the user's role.
5. The user accesses the permitted functions.

### Material Entry

1. The security officer identifies the person.
2. The material information is checked.
3. The entry transaction is recorded.
4. The material status is updated to inside.
5. The system saves the transaction.

### Material Exit

1. The security officer identifies the person and material.
2. The system checks the current status and validation rules (FR-3.8.16 order).
3. Authorization requirements are verified if required by the category.
4. The system processes an authorized transaction or blocks the exit with a defined block reason.
5. The transaction is recorded.

## Security

UGSMCS considers the following security and data integrity requirements:

- Secure user authentication (BCrypt password hashing).
- Role-Based Access Control (Administrator / Security Officer).
- Input validation.
- Authorization verification before exit.
- Quantity balance validation.
- Block status validation.
- Restricted administrative operations.
- Transaction history.
- Audit logging.
- Database integrity.
- Session cookie hardening for cross-site deployment (`SameSite=None; Secure`).

## Deployment

The application is deployed on **Render**:

- **Frontend:** https://ugsmcs-frontend.onrender.com
- **Backend:** https://ugsmcs-1.onrender.com
- **Database:** Render PostgreSQL 18 (Oregon, free tier)

Architecture:

- **Backend** — Docker Web Service (`eclipse-temurin:17`), built from the `Dockerfile` in repo root.
- **Frontend** — Render Static Site built with `npx vite build`.
- **Database** — Render PostgreSQL, co-located in Oregon (US West) for internal connectivity.

Environment variables are configured on Render (never committed):

- **Backend:** `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `SPRING_JPA_HIBERNATE_DDL_AUTO`, `ADMIN_PASSWORD`
- **Frontend:** `VITE_API_BASE_URL=https://ugsmcs-1.onrender.com`

> **Render free tier notes:** the backend sleeps after inactivity (first request may take ~30–60 s); uploaded photos are stored on an ephemeral disk and are lost on redeploy.

## Team Members

Debre Berhan University  
College of Computing  
Department of Software Engineering

| No. | Name | GitHub Account | Module |
|---|---|---|---|
| 1 | Yeshi Geleta | `Dot-et` | Auth, Users, Audit, Security |
| 2 | Soza Tamrat | `silencesoza` | Person & Responsible Entity |
| 3 | Nejat Shimels | `neju-123` | Material, Categories, Authorization Rules |
| 4 | Eden Kindew | `eidu1219-droid` | Gate Entry/Exit, Transactions, History |

## Future Improvements

- Integration with the university Student Information System (SIS).
- Integration with the Human Resource Management System.
- Advanced reporting and analytics.
- Support for additional university gates.
- Improved notification and monitoring functionality.
- Automated database backup and recovery.
- Enhanced administrative dashboard.

---

## Acknowledgment

We would like to express our appreciation to Debre Berhan University, the College of Computing, and the Department of Software Engineering for their academic support and guidance throughout the development of this project.

---

**University Gate Specific Material Control System (UGSMCS)**  
*Developed by Software Engineering Students, Debre Berhan University — 2026.*