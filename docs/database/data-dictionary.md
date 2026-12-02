# LearnSpace LMS — Data Dictionary

## 1. Overview

This document defines the attributes, data types, constraints, default values, and descriptions of all 14 proposed database tables in LearnSpace LMS.

## 2. Database Information

| Property | Value |
|---|---|
| Database Name | learnspace_lms |
| Database Engine | PostgreSQL |
| Schema | public |
| Total Application Tables | 14 |
| Migration Tool | Flyway |
| Normalization Target | Third Normal Form (3NF) |

## 3. Abbreviations

| Abbreviation | Meaning |
|---|---|
| PK | Primary Key |
| FK | Foreign Key |
| UK | Unique Key |
| NN | NOT NULL |
| ID | GENERATED ALWAYS AS IDENTITY |
| NULL | Nullable |
| NOW | CURRENT_TIMESTAMP |
| — | No explicit default |

All columns are required unless marked as nullable.

## 4. Authentication and Authorization

### 4.1 users

Purpose: Stores user accounts and profile information.

| Column | Data Type | Constraints | Default | Description |
|---|---|---|---|---|
| id | BIGINT | PK, ID | Auto-generated | Unique user identifier |
| first_name | VARCHAR(100) | NN | — | User's first name |
| last_name | VARCHAR(100) | NN | — | User's last name |
| email | VARCHAR(255) | NN, UK | — | Unique normalized email address |
| password_hash | VARCHAR(255) | NN | — | Securely hashed password |
| profile_image_url | TEXT | NULL | NULL | Profile image location |
| is_active | BOOLEAN | NN | TRUE | Account activation status |
| created_at | TIMESTAMPTZ | NN | NOW | Account creation timestamp |
| updated_at | TIMESTAMPTZ | NN | NOW | Last account update timestamp |

### 4.2 roles

Purpose: Stores available system roles.

| Column | Data Type | Constraints | Default | Description |
|---|---|---|---|---|
| id | BIGINT | PK, ID | Auto-generated | Unique role identifier |
| name | VARCHAR(50) | NN, UK | — | Role name |
| description | VARCHAR(255) | NULL | NULL | Role description |

Initial roles:

- ADMIN
- INSTRUCTOR
- STUDENT

### 4.3 user_roles

Purpose: Associates user accounts with system roles.

| Column | Data Type | Constraints | Default | Description |
|---|---|---|---|---|
| user_id | BIGINT | PK, FK, NN | — | References users.id |
| role_id | BIGINT | PK, FK, NN | — | References roles.id |
| assigned_at | TIMESTAMPTZ | NN | NOW | Role assignment timestamp |

Composite primary key: (user_id, role_id).

## 5. Course Management

### 5.1 courses

Purpose: Stores course information.

| Column | Data Type | Constraints | Default | Description |
|---|---|---|---|---|
| id | BIGINT | PK, ID | Auto-generated | Unique course identifier |
| instructor_id | BIGINT | FK, NN | — | References users.id |
| course_code | VARCHAR(50) | NN, UK | — | Unique course code |
| title | VARCHAR(255) | NN | — | Course title |
| description | TEXT | NULL | NULL | Course description |
| thumbnail_url | TEXT | NULL | NULL | Course thumbnail location |
| status | VARCHAR(20) | NN, CHECK | DRAFT | Course publication status |
| created_at | TIMESTAMPTZ | NN | NOW | Course creation timestamp |
| updated_at | TIMESTAMPTZ | NN | NOW | Last course update timestamp |

Allowed statuses: DRAFT, PUBLISHED, ARCHIVED.

### 5.2 modules

Purpose: Organizes course content into modules.

| Column | Data Type | Constraints | Default | Description |
|---|---|---|---|---|
| id | BIGINT | PK, ID | Auto-generated | Unique module identifier |
| course_id | BIGINT | FK, NN | — | References courses.id |
| title | VARCHAR(255) | NN | — | Module title |
| description | TEXT | NULL | NULL | Module description |
| sort_order | INTEGER | NN, CHECK > 0 | — | Module display position |
| created_at | TIMESTAMPTZ | NN | NOW | Module creation timestamp |
| updated_at | TIMESTAMPTZ | NN | NOW | Last module update timestamp |

Composite unique constraint: (course_id, sort_order).

### 5.3 lessons

Purpose: Stores individual learning materials.

| Column | Data Type | Constraints | Default | Description |
|---|---|---|---|---|
| id | BIGINT | PK, ID | Auto-generated | Unique lesson identifier |
| module_id | BIGINT | FK, NN | — | References modules.id |
| title | VARCHAR(255) | NN | — | Lesson title |
| content | TEXT | NULL | NULL | Lesson learning content |
| video_url | TEXT | NULL | NULL | Lesson video location |
| resource_url | TEXT | NULL | NULL | Additional learning resource location |
| duration_minutes | INTEGER | NN, CHECK >= 0 | 0 | Estimated lesson duration |
| sort_order | INTEGER | NN, CHECK > 0 | — | Lesson display position |
| is_published | BOOLEAN | NN | FALSE | Lesson publication status |
| created_at | TIMESTAMPTZ | NN | NOW | Lesson creation timestamp |
| updated_at | TIMESTAMPTZ | NN | NOW | Last lesson update timestamp |

Composite unique constraint: (module_id, sort_order).

## 6. Enrollment Management

### 6.1 enrollments

Purpose: Associates students with enrolled courses.

| Column | Data Type | Constraints | Default | Description |
|---|---|---|---|---|
| id | BIGINT | PK, ID | Auto-generated | Unique enrollment identifier |
| student_id | BIGINT | FK, NN | — | References users.id |
| course_id | BIGINT | FK, NN | — | References courses.id |
| status | VARCHAR(20) | NN, CHECK | ACTIVE | Enrollment status |
| enrolled_at | TIMESTAMPTZ | NN | NOW | Enrollment timestamp |
| completed_at | TIMESTAMPTZ | NULL | NULL | Course completion timestamp |

Allowed statuses: ACTIVE, COMPLETED, CANCELLED.

Composite unique constraint: (student_id, course_id).

## 7. Learning Progress

### 7.1 lesson_progress

Purpose: Tracks student lesson completion.

| Column | Data Type | Constraints | Default | Description |
|---|---|---|---|---|
| id | BIGINT | PK, ID | Auto-generated | Unique progress identifier |
| student_id | BIGINT | FK, NN | — | References users.id |
| lesson_id | BIGINT | FK, NN | — | References lessons.id |
| is_completed | BOOLEAN | NN | FALSE | Lesson completion status |
| completed_at | TIMESTAMPTZ | NULL | NULL | Lesson completion timestamp |
| last_accessed_at | TIMESTAMPTZ | NN | NOW | Most recent lesson access timestamp |

Composite unique constraint: (student_id, lesson_id).

Course completion percentages are calculated dynamically from published lessons and completed lesson progress records.

## 8. Assessment Management

### 8.1 assignments

Purpose: Stores course assignments and deadlines.

| Column | Data Type | Constraints | Default | Description |
|---|---|---|---|---|
| id | BIGINT | PK, ID | Auto-generated | Unique assignment identifier |
| course_id | BIGINT | FK, NN | — | References courses.id |
| title | VARCHAR(255) | NN | — | Assignment title |
| description | TEXT | NULL | NULL | Assignment description |
| instructions | TEXT | NULL | NULL | Submission instructions |
| due_at | TIMESTAMPTZ | NN | — | Assignment deadline |
| max_marks | NUMERIC(7,2) | NN, CHECK > 0 | — | Maximum available marks |
| is_published | BOOLEAN | NN | FALSE | Assignment publication status |
| created_at | TIMESTAMPTZ | NN | NOW | Assignment creation timestamp |
| updated_at | TIMESTAMPTZ | NN | NOW | Last assignment update timestamp |

### 8.2 submissions

Purpose: Stores student assignment submissions.

| Column | Data Type | Constraints | Default | Description |
|---|---|---|---|---|
| id | BIGINT | PK, ID | Auto-generated | Unique submission identifier |
| assignment_id | BIGINT | FK, NN | — | References assignments.id |
| student_id | BIGINT | FK, NN | — | References users.id |
| submission_text | TEXT | NULL | NULL | Written submission content |
| file_url | TEXT | NULL | NULL | Submitted file location |
| submitted_at | TIMESTAMPTZ | NN | NOW | Submission timestamp |

Composite unique constraint: (assignment_id, student_id).

At least one of submission_text or file_url must contain a valid, non-empty value.

### 8.3 grades

Purpose: Stores assignment marks and instructor feedback.

| Column | Data Type | Constraints | Default | Description |
|---|---|---|---|---|
| id | BIGINT | PK, ID | Auto-generated | Unique grade identifier |
| submission_id | BIGINT | FK, UK, NN | — | References submissions.id |
| graded_by | BIGINT | FK, NN | — | References users.id |
| marks_obtained | NUMERIC(7,2) | NN, CHECK >= 0 | — | Awarded marks |
| feedback | TEXT | NULL | NULL | Instructor feedback |
| graded_at | TIMESTAMPTZ | NN | NOW | Grading timestamp |
| updated_at | TIMESTAMPTZ | NN | NOW | Last grade update timestamp |

Awarded marks must not exceed the maximum marks of the associated assignment.

## 9. Study Management

### 9.1 calendar_events

Purpose: Stores personal calendar events.

| Column | Data Type | Constraints | Default | Description |
|---|---|---|---|---|
| id | BIGINT | PK, ID | Auto-generated | Unique event identifier |
| user_id | BIGINT | FK, NN | — | References users.id |
| title | VARCHAR(255) | NN | — | Event title |
| description | TEXT | NULL | NULL | Event description |
| event_type | VARCHAR(30) | NN, CHECK | PERSONAL | Event category |
| start_at | TIMESTAMPTZ | NN | — | Event start timestamp |
| end_at | TIMESTAMPTZ | NULL | NULL | Event end timestamp |
| created_at | TIMESTAMPTZ | NN | NOW | Event creation timestamp |
| updated_at | TIMESTAMPTZ | NN | NOW | Last event update timestamp |

Allowed event types: PERSONAL, STUDY, EXAM, OTHER.

When provided, end_at must be greater than or equal to start_at.

### 9.2 study_plans

Purpose: Stores personal student study plans.

| Column | Data Type | Constraints | Default | Description |
|---|---|---|---|---|
| id | BIGINT | PK, ID | Auto-generated | Unique study plan identifier |
| student_id | BIGINT | FK, NN | — | References users.id |
| course_id | BIGINT | FK, NULL | NULL | Optional reference to courses.id |
| title | VARCHAR(255) | NN | — | Study plan title |
| description | TEXT | NULL | NULL | Study plan description |
| planned_date | DATE | NN | — | Scheduled study date |
| duration_minutes | INTEGER | NN, CHECK > 0 | 30 | Planned study duration |
| status | VARCHAR(20) | NN, CHECK | PENDING | Study plan status |
| created_at | TIMESTAMPTZ | NN | NOW | Plan creation timestamp |
| updated_at | TIMESTAMPTZ | NN | NOW | Last plan update timestamp |

Allowed statuses: PENDING, IN_PROGRESS, COMPLETED, CANCELLED.

### 9.3 checklist_items

Purpose: Stores student study checklist tasks.

| Column | Data Type | Constraints | Default | Description |
|---|---|---|---|---|
| id | BIGINT | PK, ID | Auto-generated | Unique checklist item identifier |
| student_id | BIGINT | FK, NN | — | References users.id |
| title | VARCHAR(255) | NN | — | Checklist item title |
| description | TEXT | NULL | NULL | Checklist item description |
| due_date | DATE | NULL | NULL | Optional task deadline |
| priority | VARCHAR(20) | NN, CHECK | MEDIUM | Task priority |
| is_completed | BOOLEAN | NN | FALSE | Task completion status |
| completed_at | TIMESTAMPTZ | NULL | NULL | Task completion timestamp |
| created_at | TIMESTAMPTZ | NN | NOW | Task creation timestamp |
| updated_at | TIMESTAMPTZ | NN | NOW | Last task update timestamp |

Allowed priorities: LOW, MEDIUM, HIGH.

## 10. Foreign Key Reference Summary

| Table | Foreign Key | Referenced Table |
|---|---|---|
| user_roles | user_id | users.id |
| user_roles | role_id | roles.id |
| courses | instructor_id | users.id |
| modules | course_id | courses.id |
| lessons | module_id | modules.id |
| enrollments | student_id | users.id |
| enrollments | course_id | courses.id |
| lesson_progress | student_id | users.id |
| lesson_progress | lesson_id | lessons.id |
| assignments | course_id | courses.id |
| submissions | assignment_id | assignments.id |
| submissions | student_id | users.id |
| grades | submission_id | submissions.id |
| grades | graded_by | users.id |
| calendar_events | user_id | users.id |
| study_plans | student_id | users.id |
| study_plans | course_id | courses.id |
| checklist_items | student_id | users.id |

## 11. Data Validation Rules

- User email addresses must be unique and normalized.
- Passwords must be securely hashed.
- Course codes must be unique.
- Module and lesson display positions must be positive integers.
- Duplicate student enrollments must be prevented.
- Duplicate lesson progress records must be prevented.
- Duplicate assignment submission records must be prevented.
- Assignment maximum marks must be greater than zero.
- Awarded marks must be non-negative and must not exceed assignment maximum marks.
- Calendar event end times must not precede start times.
- Study plan durations must be positive.
- Completion timestamps must be consistent with completion status.
- Foreign key references must point to valid records.
- Role authorization and enrollment eligibility must be validated separately.
- updated_at timestamps must be maintained through application logic or database triggers.

## 12. Derived Data

The following values are calculated dynamically instead of being stored as redundant database columns.

| Derived Value | Calculation |
|---|---|
| Course progress | Completed published lessons / total published lessons × 100 |
| Assignment percentage | Awarded marks / maximum marks × 100 |
| Late submission | Submission timestamp exceeds assignment deadline |
| Pending assignments | Published assignments in eligible enrolled courses without submissions |
| Enrolled course count | Count of active and completed enrollments |
| Completed lesson count | Count of completed lesson progress records |
| Checklist completion | Completed tasks / total tasks × 100 |

Percentage calculations must handle empty datasets without division-by-zero errors.

## 13. Document Information

| Property | Value |
|---|---|
| Project | LearnSpace LMS |
| Phase | Phase 5 — Database Design |
| Version | 1.0 |
| Total Proposed Application Tables | 14 |
| Total Foreign Key References | 18 |
| Status | Proposed — Pending Review |
| Branch | feature/database-design |