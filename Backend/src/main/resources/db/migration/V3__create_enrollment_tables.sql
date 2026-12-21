-- =====================================================
-- LearnSpace LMS
-- Migration: V3
-- Description: Create enrollment management table
-- Database: PostgreSQL
-- =====================================================


-- =====================================================
-- 1. ENROLLMENTS TABLE
-- =====================================================

CREATE TABLE enrollments (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    student_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

    enrolled_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMPTZ,

    CONSTRAINT fk_enrollments_student
        FOREIGN KEY (student_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_enrollments_course
        FOREIGN KEY (course_id)
        REFERENCES courses(id)
        ON DELETE RESTRICT,

    CONSTRAINT uk_enrollments_student_course
        UNIQUE (student_id, course_id),

    CONSTRAINT chk_enrollments_status
        CHECK (
            status IN ('ACTIVE', 'COMPLETED', 'CANCELLED')
        ),

    CONSTRAINT chk_enrollments_completion
        CHECK (
            (status = 'COMPLETED' AND completed_at IS NOT NULL)
            OR
            (status IN ('ACTIVE', 'CANCELLED') AND completed_at IS NULL)
        ),

    CONSTRAINT chk_enrollments_completion_date
        CHECK (
            completed_at IS NULL
            OR completed_at >= enrolled_at
        )
);