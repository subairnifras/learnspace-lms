# LearnSpace LMS — Database Requirements

## 1. Project Overview

LearnSpace LMS is a web-based Learning Management System designed to provide students with an organized digital learning environment, instructors with course management capabilities, and administrators with system management functionality.

## 2. Technology Stack

| Component | Technology |
|---|---|
| Frontend | React, TypeScript, Vite |
| Backend | Spring Boot |
| Database | PostgreSQL |
| ORM | Spring Data JPA / Hibernate |
| Database Migration | Flyway |
| Authentication | Spring Security and JWT (Planned) |
| Version Control | Git and GitHub |
| CI/CD | GitHub Actions |

## 3. Database Objectives

- Maintain centralized application data.
- Ensure data integrity and consistency.
- Support secure user authentication and authorization.
- Manage courses and learning materials.
- Track student learning progress.
- Manage assignments, submissions, and grades.
- Support personal study management.
- Provide a scalable foundation for future development.

## 4. User Roles

### 4.1 Administrator (ADMIN)

- Manage user accounts.
- Manage user roles and permissions.
- Manage courses.
- Monitor system activities.
- Maintain system data.

### 4.2 Instructor (INSTRUCTOR)

- Create and manage courses.
- Create course modules and lessons.
- Create assignments and deadlines.
- Review student submissions.
- Assign grades and provide feedback.
- Monitor student learning progress.

### 4.3 Student (STUDENT)

- Manage personal profile.
- Enroll in available courses.
- Access enrolled course materials.
- Complete lessons.
- Track learning progress.
- Submit assignments.
- View grades and feedback.
- Manage personal study calendars.
- Create study plans.
- Manage study checklists.

## 5. Functional Requirements

### FR-01: User Management

The database shall store user account information, including names, email addresses, password hashes, account status, and timestamps.

### FR-02: Role Management

The database shall support multiple user roles and associate users with their assigned roles.

### FR-03: Course Management

The database shall store course information, including course titles, descriptions, instructors, and publication status.

### FR-04: Module Management

The database shall support organizing courses into multiple modules.

### FR-05: Lesson Management

The database shall store lessons associated with course modules and maintain their display order.

### FR-06: Enrollment Management

The database shall record student enrollments and prevent duplicate enrollments in the same course.

### FR-07: Learning Progress

The database shall track individual student lesson completion and support calculating overall course progress.

### FR-08: Assignment Management

The database shall store course assignments, descriptions, deadlines, and maximum marks.

### FR-09: Submission Management

The database shall store student assignment submissions and submission timestamps.

### FR-10: Grade Management

The database shall store awarded marks, instructor feedback, and grading information.

### FR-11: Calendar Management

The database shall store personal calendar events and scheduled learning activities.

### FR-12: Study Planner

The database shall allow students to create, update, and manage personal study plans.

### FR-13: Study Checklist

The database shall allow students to create checklist items and track their completion status.

### FR-14: Dashboard Statistics

The database shall support retrieving information required to calculate:

- Enrolled course count.
- Completed lesson count.
- Course completion percentage.
- Pending assignment count.
- Upcoming deadlines.
- Student grades.
- Study task completion.

## 6. Non-Functional Requirements

### NFR-01: Security

- Passwords must never be stored as plain text.
- Database credentials must not be committed to version control.
- Database access must follow the principle of least privilege.
- Application access must be controlled through role-based authorization.

### NFR-02: Data Integrity

- Every table must have a primary key.
- Relationships must use foreign key constraints.
- Required attributes must use NOT NULL constraints.
- Duplicate records must be prevented where applicable.
- Valid data ranges must be enforced using appropriate constraints.

### NFR-03: Performance

- Frequently queried columns should have appropriate indexes.
- Database queries should minimize unnecessary operations.
- Large query results should support pagination.

### NFR-04: Scalability

The database design must support future increases in users, courses, lessons, assignments, and submissions.

### NFR-05: Maintainability

- Database tables and columns must follow consistent naming conventions.
- Database schema changes must be managed using Flyway migrations.
- Database documentation must be maintained in the project repository.

### NFR-06: Reliability

- Database transactions must maintain data consistency.
- Database backup and recovery procedures must be established before production deployment.

## 7. Database Design Standards

| Category | Standard |
|---|---|
| Database Name | learnspace_lms |
| Database Engine | PostgreSQL |
| Table Naming | Plural snake_case |
| Column Naming | snake_case |
| Primary Keys | BIGINT identity or composite keys for association tables |
| Foreign Keys | Referenced entity name followed by _id |
| Date and Time | TIMESTAMPTZ |
| Normalization | Third Normal Form (3NF) |
| Schema Migration | Flyway |
| Character Encoding | UTF-8 |

## 8. Proposed Database Entities

| Entity | Description |
|---|---|
| users | Stores user accounts |
| roles | Stores available system roles |
| user_roles | Associates users with roles |
| courses | Stores course information |
| modules | Stores course modules |
| lessons | Stores learning materials |
| enrollments | Stores student course enrollments |
| lesson_progress | Tracks student lesson completion |
| assignments | Stores course assignments |
| submissions | Stores assignment submissions |
| grades | Stores marks and instructor feedback |
| calendar_events | Stores personal calendar events |
| study_plans | Stores personal study plans |
| checklist_items | Stores study checklist tasks |

## 9. Future Enhancements

The database may be extended in future development phases to support:

- Notifications.
- Discussion forums.
- Online quizzes.
- Certificates.
- Attendance tracking.
- Learning analytics.
- Course reviews.
- File and document management.
- Audit logs.

## 10. Document Status

- Project: LearnSpace LMS
- Phase: Phase 5 — Database Design
- Version: 1.0
- Status: Proposed — Pending Review
- Development Branch: feature/database-design