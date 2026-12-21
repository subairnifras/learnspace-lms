-- LearnSpace LMS
-- Migration: V10__enforce_finite_marks.sql
-- Purpose: Prevent special numeric values in marks.

ALTER TABLE assignments
ADD CONSTRAINT chk_assignments_finite_marks
CHECK (
    max_marks > 0
    AND max_marks < 'Infinity'::NUMERIC
);

ALTER TABLE grades
ADD CONSTRAINT chk_grades_finite_marks
CHECK (
    marks_obtained >= 0
    AND marks_obtained < 'Infinity'::NUMERIC
);