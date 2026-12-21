-- =====================================================
-- LearnSpace LMS
-- Migration: V8
-- Description: Seed default application roles
-- Database: PostgreSQL
-- =====================================================


-- =====================================================
-- 1. DEFAULT APPLICATION ROLES
-- =====================================================

INSERT INTO roles (name, description)
VALUES
    (
        'ADMIN',
        'Manages users, roles, courses and system administration.'
    ),
    (
        'INSTRUCTOR',
        'Manages courses, lessons, assignments and student assessments.'
    ),
    (
        'STUDENT',
        'Accesses learning content, submits assignments and tracks learning progress.'
    )
ON CONFLICT (name) DO NOTHING;