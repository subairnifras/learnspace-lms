# LearnSpace LMS — Entity Relationship Diagram

## 1. Overview

This document represents the proposed relational database structure of LearnSpace LMS.

The database consists of 14 entities organized into six functional modules:

- Authentication and Authorization
- Course Management
- Enrollment Management
- Learning Progress
- Assessment Management
- Study Management

## 2. Complete Entity Relationship Diagram

```mermaid
erDiagram

    USERS {
        BIGINT id PK
        VARCHAR first_name
        VARCHAR last_name
        VARCHAR email UK
        VARCHAR password_hash
        TEXT profile_image_url
        BOOLEAN is_active
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }

    ROLES {
        BIGINT id PK
        VARCHAR name UK
        VARCHAR description
    }

    USER_ROLES {
        BIGINT user_id PK, FK
        BIGINT role_id PK, FK
        TIMESTAMPTZ assigned_at
    }

    COURSES {
        BIGINT id PK
        BIGINT instructor_id FK
        VARCHAR course_code UK
        VARCHAR title
        TEXT description
        TEXT thumbnail_url
        VARCHAR status
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }

    MODULES {
        BIGINT id PK
        BIGINT course_id FK
        VARCHAR title
        TEXT description
        INTEGER sort_order
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }

    LESSONS {
        BIGINT id PK
        BIGINT module_id FK
        VARCHAR title
        TEXT content
        TEXT video_url
        TEXT resource_url
        INTEGER duration_minutes
        INTEGER sort_order
        BOOLEAN is_published
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }

    ENROLLMENTS {
        BIGINT id PK
        BIGINT student_id FK
        BIGINT course_id FK
        VARCHAR status
        TIMESTAMPTZ enrolled_at
        TIMESTAMPTZ completed_at
    }

    LESSON_PROGRESS {
        BIGINT id PK
        BIGINT student_id FK
        BIGINT lesson_id FK
        BOOLEAN is_completed
        TIMESTAMPTZ completed_at
        TIMESTAMPTZ last_accessed_at
    }

    ASSIGNMENTS {
        BIGINT id PK
        BIGINT course_id FK
        VARCHAR title
        TEXT description
        TEXT instructions
        TIMESTAMPTZ due_at
        NUMERIC max_marks
        BOOLEAN is_published
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }

    SUBMISSIONS {
        BIGINT id PK
        BIGINT assignment_id FK
        BIGINT student_id FK
        TEXT submission_text
        TEXT file_url
        TIMESTAMPTZ submitted_at
    }

    GRADES {
        BIGINT id PK
        BIGINT submission_id FK, UK
        BIGINT graded_by FK
        NUMERIC marks_obtained
        TEXT feedback
        TIMESTAMPTZ graded_at
        TIMESTAMPTZ updated_at
    }

    CALENDAR_EVENTS {
        BIGINT id PK
        BIGINT user_id FK
        VARCHAR title
        TEXT description
        VARCHAR event_type
        TIMESTAMPTZ start_at
        TIMESTAMPTZ end_at
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }

    STUDY_PLANS {
        BIGINT id PK
        BIGINT student_id FK
        BIGINT course_id FK
        VARCHAR title
        TEXT description
        DATE planned_date
        INTEGER duration_minutes
        VARCHAR status
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }

    CHECKLIST_ITEMS {
        BIGINT id PK
        BIGINT student_id FK
        VARCHAR title
        TEXT description
        DATE due_date
        VARCHAR priority
        BOOLEAN is_completed
        TIMESTAMPTZ completed_at
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }

    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigned_to

    USERS ||--o{ COURSES : teaches

    COURSES ||--o{ MODULES : contains
    MODULES ||--o{ LESSONS : contains

    USERS ||--o{ ENROLLMENTS : enrolls
    COURSES ||--o{ ENROLLMENTS : receives

    USERS ||--o{ LESSON_PROGRESS : tracks
    LESSONS ||--o{ LESSON_PROGRESS : records

    COURSES ||--o{ ASSIGNMENTS : contains

    ASSIGNMENTS ||--o{ SUBMISSIONS : receives
    USERS ||--o{ SUBMISSIONS : submits

    SUBMISSIONS ||--o| GRADES : receives
    USERS ||--o{ GRADES : awards

    USERS ||--o{ CALENDAR_EVENTS : creates

    USERS ||--o{ STUDY_PLANS : creates
    COURSES |o--o{ STUDY_PLANS : associated_with

    USERS ||--o{ CHECKLIST_ITEMS : creates
```

## 3. Relationship Cardinalities

| Parent Entity | Child Entity | Cardinality |
|---|---|---|
| users | user_roles | One-to-Many |
| roles | user_roles | One-to-Many |
| users | courses | One-to-Many |
| courses | modules | One-to-Many |
| modules | lessons | One-to-Many |
| users | enrollments | One-to-Many |
| courses | enrollments | One-to-Many |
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

## 4. Many-to-Many Relationships

### 4.1 Users and Roles

A user can have multiple roles, and a role can be assigned to multiple users.

Association table: user_roles.

### 4.2 Students and Courses

A student can enroll in multiple courses, and a course can contain multiple students.

Association table: enrollments.

### 4.3 Students and Lessons

A student can record progress for multiple lessons, and each lesson can have progress records for multiple students.

Association table: lesson_progress.

### 4.4 Students and Assignments

A student can submit multiple assignments, and each assignment can receive submissions from multiple students.

Association table: submissions.

## 5. Composite Constraints

| Table | Constraint | Columns |
|---|---|---|
| user_roles | Composite Primary Key | user_id, role_id |
| modules | Unique | course_id, sort_order |
| lessons | Unique | module_id, sort_order |
| enrollments | Unique | student_id, course_id |
| lesson_progress | Unique | student_id, lesson_id |
| submissions | Unique | assignment_id, student_id |

## 6. Optional Relationships

- A submission may exist without a grade until an instructor evaluates it.
- A study plan may exist without an associated course.
- A user may exist without enrollments, submissions, or personal study records.
- A course may exist without modules, assignments, or enrollments.

## 7. ER Diagram Legend

| Symbol | Meaning |
|---|---|
| PK | Primary Key |
| FK | Foreign Key |
| UK | Unique Key |
| One-to-One | Exactly one related record |
| One-to-Many | One parent with multiple possible child records |
| Many-to-Many | Multiple records associated through an intermediate table |
| Optional | A related record is not mandatory |

## 8. Design Considerations

- Course completion percentages are calculated dynamically.
- Assignment deadlines are retrieved directly from assignments.
- User roles are maintained separately from user accounts.
- Duplicate enrollments and lesson progress records are prevented.
- Each submission can receive a maximum of one grade.
- Academic records should be preserved where necessary.
- Referential integrity is maintained through foreign key constraints.
- Role authorization and enrollment eligibility require additional application-level or database-level validation.

## 9. Document Information

| Property | Value |
|---|---|
| Project | LearnSpace LMS |
| Phase | Phase 5 — Database Design |
| Diagram Type | Entity Relationship Diagram |
| Diagram Tool | Mermaid |
| Database | PostgreSQL |
| Total Entities | 14 |
| Total Direct Relationships | 18 |
| Version | 1.0 |
| Status | Proposed — Pending Review |
| Branch | feature/database-design |