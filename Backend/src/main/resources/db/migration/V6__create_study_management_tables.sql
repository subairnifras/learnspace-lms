-- =====================================================
-- LearnSpace LMS
-- Migration: V6
-- Description: Create study management tables
-- Database: PostgreSQL
-- =====================================================


-- =====================================================
-- 1. CALENDAR EVENTS TABLE
-- =====================================================

CREATE TABLE calendar_events (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,

    title VARCHAR(255) NOT NULL,
    description TEXT,

    event_type VARCHAR(30) NOT NULL DEFAULT 'PERSONAL',

    start_at TIMESTAMPTZ NOT NULL,
    end_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_calendar_events_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_calendar_events_title
        CHECK (TRIM(title) <> ''),

    CONSTRAINT chk_calendar_events_type
        CHECK (
            event_type IN (
                'PERSONAL',
                'STUDY',
                'EXAM',
                'OTHER'
            )
        ),

    CONSTRAINT chk_calendar_events_dates
        CHECK (
            end_at IS NULL
            OR end_at >= start_at
        )
);


-- =====================================================
-- 2. STUDY PLANS TABLE
-- =====================================================

CREATE TABLE study_plans (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    student_id BIGINT NOT NULL,
    course_id BIGINT,

    title VARCHAR(255) NOT NULL,
    description TEXT,

    planned_date DATE NOT NULL,

    duration_minutes INTEGER NOT NULL DEFAULT 30,

    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    created_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_study_plans_student
        FOREIGN KEY (student_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_study_plans_course
        FOREIGN KEY (course_id)
        REFERENCES courses(id)
        ON DELETE SET NULL,

    CONSTRAINT chk_study_plans_title
        CHECK (TRIM(title) <> ''),

    CONSTRAINT chk_study_plans_duration
        CHECK (duration_minutes > 0),

    CONSTRAINT chk_study_plans_status
        CHECK (
            status IN (
                'PENDING',
                'IN_PROGRESS',
                'COMPLETED',
                'CANCELLED'
            )
        )
);


-- =====================================================
-- 3. CHECKLIST ITEMS TABLE
-- =====================================================

CREATE TABLE checklist_items (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    student_id BIGINT NOT NULL,

    title VARCHAR(255) NOT NULL,
    description TEXT,

    due_date DATE,

    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',

    is_completed BOOLEAN NOT NULL DEFAULT FALSE,

    completed_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_checklist_items_student
        FOREIGN KEY (student_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_checklist_items_title
        CHECK (TRIM(title) <> ''),

    CONSTRAINT chk_checklist_items_priority
        CHECK (
            priority IN (
                'LOW',
                'MEDIUM',
                'HIGH'
            )
        ),

    CONSTRAINT chk_checklist_items_completion
        CHECK (
            (is_completed = TRUE AND completed_at IS NOT NULL)
            OR
            (is_completed = FALSE AND completed_at IS NULL)
        )
);