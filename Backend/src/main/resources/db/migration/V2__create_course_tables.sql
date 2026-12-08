-- =====================================================
-- LearnSpace LMS
-- Migration: V2
-- Description: Create course management tables
-- Database: PostgreSQL
-- =====================================================


-- =====================================================
-- 1. COURSES TABLE
-- =====================================================

CREATE TABLE courses (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    instructor_id BIGINT NOT NULL,

    course_code VARCHAR(50) NOT NULL,
    title VARCHAR(255) NOT NULL,

    description TEXT,
    thumbnail_url TEXT,

    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_courses_course_code
        UNIQUE (course_code),

    CONSTRAINT fk_courses_instructor
        FOREIGN KEY (instructor_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_courses_status
        CHECK (
            status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')
        ),

    CONSTRAINT chk_courses_title
        CHECK (TRIM(title) <> ''),

    CONSTRAINT chk_courses_course_code
        CHECK (TRIM(course_code) <> '')
);


-- =====================================================
-- 2. MODULES TABLE
-- =====================================================

CREATE TABLE modules (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    course_id BIGINT NOT NULL,

    title VARCHAR(255) NOT NULL,
    description TEXT,

    sort_order INTEGER NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_modules_course
        FOREIGN KEY (course_id)
        REFERENCES courses(id)
        ON DELETE RESTRICT,

    CONSTRAINT uk_modules_course_sort_order
        UNIQUE (course_id, sort_order),

    CONSTRAINT chk_modules_sort_order
        CHECK (sort_order > 0),

    CONSTRAINT chk_modules_title
        CHECK (TRIM(title) <> '')
);


-- =====================================================
-- 3. LESSONS TABLE
-- =====================================================

CREATE TABLE lessons (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    module_id BIGINT NOT NULL,

    title VARCHAR(255) NOT NULL,

    content TEXT,
    video_url TEXT,
    resource_url TEXT,

    duration_minutes INTEGER NOT NULL DEFAULT 0,
    sort_order INTEGER NOT NULL,

    is_published BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_lessons_module
        FOREIGN KEY (module_id)
        REFERENCES modules(id)
        ON DELETE RESTRICT,

    CONSTRAINT uk_lessons_module_sort_order
        UNIQUE (module_id, sort_order),

    CONSTRAINT chk_lessons_duration
        CHECK (duration_minutes >= 0),

    CONSTRAINT chk_lessons_sort_order
        CHECK (sort_order > 0),

    CONSTRAINT chk_lessons_title
        CHECK (TRIM(title) <> '')
);