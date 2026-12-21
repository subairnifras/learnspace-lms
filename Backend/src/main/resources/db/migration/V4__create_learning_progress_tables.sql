-- =====================================================
-- LearnSpace LMS
-- Migration: V4
-- Description: Create learning progress table
-- Database: PostgreSQL
-- =====================================================


-- =====================================================
-- 1. LESSON PROGRESS TABLE
-- =====================================================

CREATE TABLE lesson_progress (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    student_id BIGINT NOT NULL,
    lesson_id BIGINT NOT NULL,

    is_completed BOOLEAN NOT NULL DEFAULT FALSE,

    completed_at TIMESTAMPTZ,

    last_accessed_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_lesson_progress_student
        FOREIGN KEY (student_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_lesson_progress_lesson
        FOREIGN KEY (lesson_id)
        REFERENCES lessons(id)
        ON DELETE RESTRICT,

    CONSTRAINT uk_lesson_progress_student_lesson
        UNIQUE (student_id, lesson_id),

    CONSTRAINT chk_lesson_progress_completion
        CHECK (
            (is_completed = TRUE AND completed_at IS NOT NULL)
            OR
            (is_completed = FALSE AND completed_at IS NULL)
        )
);