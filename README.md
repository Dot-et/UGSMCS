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

1. **User Authentication and Authorization** — Secure login, password hashing, and role-based access control.
2. **Person Management** — Registration and management of students, university staff, and guests, including photograph capture.
3. **Material Management** — Registration and management of materials, categories, ownership types, approval status, and lifecycle states.
4. **Material Entry Management** — Recording materials entering the university with officer, date, and time.
5. **Material Exit Management** — Recording materials leaving the university and verifying authorization requirements.
6. **Quantity Balance Tracking** — Available quantity derived from the recorded current status of the material.
7. **Block Status Control** — Prevents exits when validation or authorization requirements are not satisfied, using defined block reasons.
8. **Authorization Management** — Per-category authorization rule configuration and verification recording.
9. **Transaction History** — Review and retrieval of previous entry and exit transactions.
10. **Audit Logging** — Recording important administrative and record-changing activities.
11. **System Administration** — Managing user accounts, categories, rules, and restricted administrative operations.

## User Roles

| Role | Responsibilities |
|---|---|
| Administrator | Manages users, permissions, categories, authorization rules, and administrative operations. |
| Security Officer | Registers people and materials, verifies information, and records material entry and exit transactions. |

## System Architecture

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
| PostgreSQL | Database management |
| Maven Wrapper (`mvnw`) | Backend build and dependency management |
| JUnit 5 + Mockito | Backend testing |
| Vitest + React Testing Library | Frontend testing setup |
| GitHub Actions | CI/CD pipeline |
| Git & GitHub | Version control and collaboration |
| Jira | Agile project tracking |

## Project Structure
UGSMCS/
├── backend/
│ ├── src/
│ │ ├── main/
│ │ │ ├── java/et/edu/dbu/ugsmcs/
│ │ │ │ ├── auth/
│ │ │ │ ├── audit/
│ │ │ │ ├── person/
│ │ │ │ ├── material/
│ │ │ │ ├── authorization/
│ │ │ │ ├── transaction/
│ │ │ │ └── shared/
│ │ │ └── resources/application.properties
│ │ └── test/
│ └── pom.xml
├── frontend/
│ ├── src/
│ │ ├── api/
│ │ ├── auth/
│ │ ├── components/
│ │ ├── pages/
│ │ └── types/
│ ├── package.json
│ └── vite.config.ts
├── .github/workflows/ci.yml
├── .gitignore
└── README.md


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
