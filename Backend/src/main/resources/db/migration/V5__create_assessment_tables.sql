-- =====================================================
-- LearnSpace LMS
-- Migration: V5
-- Description: Create assessment management tables
-- Database: PostgreSQL
-- =====================================================


-- =====================================================
-- 1. ASSIGNMENTS TABLE
-- =====================================================

CREATE TABLE assignments (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    course_id BIGINT NOT NULL,

    title VARCHAR(255) NOT NULL,
    description TEXT,
    instructions TEXT,

    due_at TIMESTAMPTZ NOT NULL,

    max_marks NUMERIC(7,2) NOT NULL,

    is_published BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_assignments_course
        FOREIGN KEY (course_id)
        REFERENCES courses(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_assignments_title
        CHECK (TRIM(title) <> ''),

    CONSTRAINT chk_assignments_max_marks
        CHECK (max_marks > 0)
);


-- =====================================================
-- 2. SUBMISSIONS TABLE
-- =====================================================

CREATE TABLE submissions (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    assignment_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,

    submission_text TEXT,
    file_url TEXT,

    submitted_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_submissions_assignment
        FOREIGN KEY (assignment_id)
        REFERENCES assignments(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_submissions_student
        FOREIGN KEY (student_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT uk_submissions_assignment_student
        UNIQUE (assignment_id, student_id),

    CONSTRAINT chk_submissions_content
        CHECK (
            COALESCE(TRIM(submission_text), '') <> ''
            OR
            COALESCE(TRIM(file_url), '') <> ''
        )
);


-- =====================================================
-- 3. GRADES TABLE
-- =====================================================

CREATE TABLE grades (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    submission_id BIGINT NOT NULL,
    graded_by BIGINT NOT NULL,

    marks_obtained NUMERIC(7,2) NOT NULL,

    feedback TEXT,

    graded_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_grades_submission
        FOREIGN KEY (submission_id)
        REFERENCES submissions(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_grades_graded_by
        FOREIGN KEY (graded_by)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT uk_grades_submission
        UNIQUE (submission_id),

    CONSTRAINT chk_grades_marks
        CHECK (marks_obtained >= 0)
);