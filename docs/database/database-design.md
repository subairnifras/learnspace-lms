# LearnSpace LMS — Database Design

## 1. Overview

This document defines the proposed relational database architecture for LearnSpace LMS using PostgreSQL.

The database is designed to support authentication, authorization, course management, student enrollment, learning progress, assessments, and personal study management.

## 2. Database Configuration

| Property | Value |
|---|---|
| Database Name | learnspace_lms |
| Database Engine | PostgreSQL |
| Database Schema | public |
| ORM | Spring Data JPA / Hibernate |
| Migration Tool | Flyway |
| Normalization Target | Third Normal Form (3NF) |
| Character Encoding | UTF-8 |

## 3. Database Conventions

- Tables use plural snake_case names.
- Columns use snake_case names.
- Primary identifiers use BIGINT identity columns unless a composite key is appropriate.
- Foreign keys use descriptive names ending in _id.
- Timestamps use TIMESTAMPTZ.
- Passwords are stored as secure hashes.
- Database schema changes are managed through Flyway.
- Columns are NOT NULL unless explicitly marked as nullable.
- Identity columns use GENERATED ALWAYS AS IDENTITY.

## 4. Authentication and Authorization

### 4.1 users

Stores user account and profile information.

| Column | Data Type | Constraints / Default |
|---|---|---|
| id | BIGINT | PK, Identity |
| first_name | VARCHAR(100) | NOT NULL |
| last_name | VARCHAR(100) | NOT NULL |
| email | VARCHAR(255) | UNIQUE, NOT NULL |
| password_hash | VARCHAR(255) | NOT NULL |
| profile_image_url | TEXT | Nullable |
| is_active | BOOLEAN | DEFAULT TRUE |
| created_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |
| updated_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |

Business rules:

- Every user must have a unique email address.
- Email addresses must be normalized before storage.
- Passwords must never be stored as plain text.
- Inactive accounts must not be permitted to authenticate.

### 4.2 roles

Stores available system roles.

| Column | Data Type | Constraints / Default |
|---|---|---|
| id | BIGINT | PK, Identity |
| name | VARCHAR(50) | UNIQUE, NOT NULL |
| description | VARCHAR(255) | Nullable |

Initial role records:

- ADMIN
- INSTRUCTOR
- STUDENT

### 4.3 user_roles

Associates users with one or more roles.

| Column | Data Type | Constraints / Default |
|---|---|---|
| user_id | BIGINT | PK, FK → users.id |
| role_id | BIGINT | PK, FK → roles.id |
| assigned_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |

Composite primary key: (user_id, role_id).

Relationship: Many-to-many between users and roles.

## 5. Course Management

### 5.1 courses

Stores course information.

| Column | Data Type | Constraints / Default |
|---|---|---|
| id | BIGINT | PK, Identity |
| instructor_id | BIGINT | FK → users.id |
| course_code | VARCHAR(50) | UNIQUE, NOT NULL |
| title | VARCHAR(255) | NOT NULL |
| description | TEXT | Nullable |
| thumbnail_url | TEXT | Nullable |
| status | VARCHAR(20) | DEFAULT DRAFT |
| created_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |
| updated_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |

Allowed status values:

- DRAFT
- PUBLISHED
- ARCHIVED

### 5.2 modules

Stores sections or modules belonging to courses.

| Column | Data Type | Constraints / Default |
|---|---|---|
| id | BIGINT | PK, Identity |
| course_id | BIGINT | FK → courses.id |
| title | VARCHAR(255) | NOT NULL |
| description | TEXT | Nullable |
| sort_order | INTEGER | CHECK > 0 |
| created_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |
| updated_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |

Unique constraint: (course_id, sort_order).

### 5.3 lessons

Stores learning materials belonging to course modules.

| Column | Data Type | Constraints / Default |
|---|---|---|
| id | BIGINT | PK, Identity |
| module_id | BIGINT | FK → modules.id |
| title | VARCHAR(255) | NOT NULL |
| content | TEXT | Nullable |
| video_url | TEXT | Nullable |
| resource_url | TEXT | Nullable |
| duration_minutes | INTEGER | DEFAULT 0, CHECK >= 0 |
| sort_order | INTEGER | CHECK > 0 |
| is_published | BOOLEAN | DEFAULT FALSE |
| created_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |
| updated_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |

Unique constraint: (module_id, sort_order).

## 6. Enrollment Management

### 6.1 enrollments

Stores student enrollment records.

| Column | Data Type | Constraints / Default |
|---|---|---|
| id | BIGINT | PK, Identity |
| student_id | BIGINT | FK → users.id |
| course_id | BIGINT | FK → courses.id |
| status | VARCHAR(20) | DEFAULT ACTIVE |
| enrolled_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |
| completed_at | TIMESTAMPTZ | Nullable |

Unique constraint: (student_id, course_id).

Allowed status values:

- ACTIVE
- COMPLETED
- CANCELLED

## 7. Learning Progress

### 7.1 lesson_progress

Tracks individual student lesson completion.

| Column | Data Type | Constraints / Default |
|---|---|---|
| id | BIGINT | PK, Identity |
| student_id | BIGINT | FK → users.id |
| lesson_id | BIGINT | FK → lessons.id |
| is_completed | BOOLEAN | DEFAULT FALSE |
| completed_at | TIMESTAMPTZ | Nullable |
| last_accessed_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |

Unique constraint: (student_id, lesson_id).

Course completion percentage is calculated dynamically using the number of completed published lessons divided by the total number of published lessons, multiplied by 100.

Courses without published lessons return zero percent progress.

## 8. Assessment Management

### 8.1 assignments

Stores course assignments and deadlines.

| Column | Data Type | Constraints / Default |
|---|---|---|
| id | BIGINT | PK, Identity |
| course_id | BIGINT | FK → courses.id |
| title | VARCHAR(255) | NOT NULL |
| description | TEXT | Nullable |
| instructions | TEXT | Nullable |
| due_at | TIMESTAMPTZ | NOT NULL |
| max_marks | NUMERIC(7,2) | CHECK > 0 |
| is_published | BOOLEAN | DEFAULT FALSE |
| created_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |
| updated_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |

### 8.2 submissions

Stores student assignment submissions.

| Column | Data Type | Constraints / Default |
|---|---|---|
| id | BIGINT | PK, Identity |
| assignment_id | BIGINT | FK → assignments.id |
| student_id | BIGINT | FK → users.id |
| submission_text | TEXT | Nullable |
| file_url | TEXT | Nullable |
| submitted_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |

Unique constraint: (assignment_id, student_id).

At least one of submission_text or file_url must contain a valid submission.

Late submission status is calculated by comparing submitted_at with the assignment deadline.

### 8.3 grades

Stores awarded marks and instructor feedback.

| Column | Data Type | Constraints / Default |
|---|---|---|
| id | BIGINT | PK, Identity |
| submission_id | BIGINT | UNIQUE, FK → submissions.id |
| graded_by | BIGINT | FK → users.id |
| marks_obtained | NUMERIC(7,2) | CHECK >= 0 |
| feedback | TEXT | Nullable |
| graded_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |
| updated_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |

Business rules:

- Each submission can have a maximum of one grade record.
- Awarded marks must not exceed the assignment's maximum marks.
- Only authorized instructors may grade submissions.

## 9. Study Management

### 9.1 calendar_events

Stores personal calendar events.

| Column | Data Type | Constraints / Default |
|---|---|---|
| id | BIGINT | PK, Identity |
| user_id | BIGINT | FK → users.id |
| title | VARCHAR(255) | NOT NULL |
| description | TEXT | Nullable |
| event_type | VARCHAR(30) | DEFAULT PERSONAL |
| start_at | TIMESTAMPTZ | NOT NULL |
| end_at | TIMESTAMPTZ | Nullable |
| created_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |
| updated_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |

Allowed event types:

- PERSONAL
- STUDY
- EXAM
- OTHER

When provided, end_at must be greater than or equal to start_at.

Assignment deadlines are retrieved directly from the assignments table rather than duplicated as calendar records.

### 9.2 study_plans

Stores personal study plans.

| Column | Data Type | Constraints / Default |
|---|---|---|
| id | BIGINT | PK, Identity |
| student_id | BIGINT | FK → users.id |
| course_id | BIGINT | Nullable, FK → courses.id |
| title | VARCHAR(255) | NOT NULL |
| description | TEXT | Nullable |
| planned_date | DATE | NOT NULL |
| duration_minutes | INTEGER | DEFAULT 30, CHECK > 0 |
| status | VARCHAR(20) | DEFAULT PENDING |
| created_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |
| updated_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |

Allowed status values:

- PENDING
- IN_PROGRESS
- COMPLETED
- CANCELLED

### 9.3 checklist_items

Stores personal study checklist tasks.

| Column | Data Type | Constraints / Default |
|---|---|---|
| id | BIGINT | PK, Identity |
| student_id | BIGINT | FK → users.id |
| title | VARCHAR(255) | NOT NULL |
| description | TEXT | Nullable |
| due_date | DATE | Nullable |
| priority | VARCHAR(20) | DEFAULT MEDIUM |
| is_completed | BOOLEAN | DEFAULT FALSE |
| completed_at | TIMESTAMPTZ | Nullable |
| created_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |
| updated_at | TIMESTAMPTZ | DEFAULT CURRENT_TIMESTAMP |

Allowed priority values:

- LOW
- MEDIUM
- HIGH

## 10. Entity Relationships

| Parent Entity | Child Entity | Relationship |
|---|---|---|
| users | user_roles | One-to-Many |
| roles | user_roles | One-to-Many |
| users | courses | One-to-Many |
| users | enrollments | One-to-Many |
| courses | enrollments | One-to-Many |
| courses | modules | One-to-Many |
| modules | lessons | One-to-Many |
| users | lesson_progress | One-to-Many |
| lessons | lesson_progress | One-to-Many |
| courses | assignments | One-to-Many |
| assignments | submissions | One-to-Many |
| users | submissions | One-to-Many |
| submissions | grades | One-to-Zero-or-One |
| users | grades | One-to-Many |
| users | calendar_events | One-to-Many |
| users | study_plans | One-to-Many |
| courses | study_plans | Optional One-to-Many |
| users | checklist_items | One-to-Many |

## 11. Proposed Database Indexes

| Table | Indexed Columns |
|---|---|
| user_roles | role_id |
| courses | instructor_id |
| enrollments | course_id |
| lesson_progress | lesson_id |
| assignments | course_id, due_at |
| submissions | student_id |
| grades | graded_by |
| calendar_events | user_id, start_at |
| study_plans | student_id, planned_date |
| study_plans | course_id |
| checklist_items | student_id, is_completed |

Primary key and unique constraints automatically create supporting indexes in PostgreSQL. Duplicate indexes should be avoided.

## 12. Referential Integrity

- Foreign key constraints must enforce valid entity relationships.
- Deletion of academic records must be restricted where historical data must be preserved.
- User accounts should normally be deactivated instead of permanently deleted.
- Published courses should normally be archived instead of permanently deleted.
- Association records may use cascading deletion where appropriate.
- Final foreign key deletion policies must be defined in Flyway migrations.

## 13. Database Business Rules

- Only authorized instructors may manage their assigned courses.
- Only eligible students may enroll in courses.
- Students must be enrolled in a course before recording lesson progress or submitting assignments.
- Duplicate enrollments and lesson progress records are prohibited.
- Grade values must not exceed assignment maximum marks.
- Completion timestamps must be consistent with completion status.
- Allowed status and priority values must be enforced using database constraints.
- Cross-table business rules must be enforced through transactional application logic or appropriate database mechanisms.
- updated_at timestamps must be maintained through application logic or database triggers.

## 14. Database Normalization

The database is designed to target Third Normal Form (3NF).

### First Normal Form (1NF)

- Each column contains atomic values.
- Repeating groups are avoided.
- Each record has a primary key.

### Second Normal Form (2NF)

- Non-key attributes depend on the entire primary key.
- Many-to-many relationships use association tables.

### Third Normal Form (3NF)

- Non-key attributes do not depend on other non-key attributes.
- User roles are stored separately.
- Courses, modules, and lessons are stored independently.
- Course progress percentages are calculated rather than stored redundantly.
- Assignment deadlines are not duplicated in personal calendar records.

## 15. Database Security

- Use secure password hashing.
- Store database credentials in environment variables or secure configuration.
- Use parameterized queries.
- Implement role-based access control.
- Apply least-privilege database permissions.
- Prevent unauthorized access to academic and personal records.
- Establish database backup and recovery procedures before production deployment.

## 16. Document Information

| Property | Value |
|---|---|
| Project | LearnSpace LMS |
| Phase | Phase 5 — Database Design |
| Version | 1.0 |
| Total Proposed Tables | 14 |
| Status | Proposed — Pending Review |
| Branch | feature/database-design |