-- =====================================================
-- LearnSpace LMS
-- Migration: V7
-- Description: Create database performance indexes
-- Database: PostgreSQL
-- =====================================================


-- =====================================================
-- 1. AUTHENTICATION INDEXES
-- =====================================================

CREATE INDEX idx_user_roles_role_id
    ON user_roles (role_id);


-- =====================================================
-- 2. COURSE MANAGEMENT INDEXES
-- =====================================================

CREATE INDEX idx_courses_instructor_id
    ON courses (instructor_id);


-- =====================================================
-- 3. ENROLLMENT INDEXES
-- =====================================================

CREATE INDEX idx_enrollments_course_id
    ON enrollments (course_id);


-- =====================================================
-- 4. LEARNING PROGRESS INDEXES
-- =====================================================

CREATE INDEX idx_lesson_progress_lesson_id
    ON lesson_progress (lesson_id);


-- =====================================================
-- 5. ASSESSMENT INDEXES
-- =====================================================

CREATE INDEX idx_assignments_course_due_at
    ON assignments (course_id, due_at);


CREATE INDEX idx_submissions_student_id
    ON submissions (student_id);


CREATE INDEX idx_grades_graded_by
    ON grades (graded_by);


-- =====================================================
-- 6. STUDY MANAGEMENT INDEXES
-- =====================================================

CREATE INDEX idx_calendar_events_user_start_at
    ON calendar_events (user_id, start_at);


CREATE INDEX idx_study_plans_student_planned_date
    ON study_plans (student_id, planned_date);


CREATE INDEX idx_study_plans_course_id
    ON study_plans (course_id);


CREATE INDEX idx_checklist_items_student_completed
    ON checklist_items (student_id, is_completed);