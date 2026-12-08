-- ============================================================
-- LearnSpace LMS
-- Migration: V9__enforce_grade_validation.sql
-- Purpose: Enforce assignment grading integrity
-- Database: PostgreSQL
-- ============================================================


-- ============================================================
-- 1. Serialize changes affecting grading integrity
-- ============================================================

CREATE TABLE grade_validation_guard (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    revision BIGINT NOT NULL DEFAULT 0
);

INSERT INTO grade_validation_guard (id)
VALUES (1);


CREATE OR REPLACE FUNCTION serialize_grade_validation()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    UPDATE grade_validation_guard
    SET revision = revision + 1
    WHERE id = 1;

    IF NOT FOUND THEN
        RAISE EXCEPTION
            'Grade validation guard is missing';
    END IF;

    RETURN NULL;
END;
$$;


-- ============================================================
-- 2. Lock assessment tables during migration
-- ============================================================

LOCK TABLE assignments, submissions, grades
IN SHARE ROW EXCLUSIVE MODE;


-- ============================================================
-- 3. Validate existing grade records
-- ============================================================

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM grades g
        JOIN submissions s
            ON s.id = g.submission_id
        JOIN assignments a
            ON a.id = s.assignment_id
        WHERE g.marks_obtained < 0
           OR g.marks_obtained > a.max_marks
    ) THEN
        RAISE EXCEPTION
            'Migration V9 failed: Invalid existing grades detected';
    END IF;
END;
$$;


-- ============================================================
-- 4. Create grade validation function
-- ============================================================

CREATE OR REPLACE FUNCTION validate_grade_marks()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_max_marks NUMERIC(7, 2);
BEGIN
    SELECT a.max_marks
    INTO v_max_marks
    FROM submissions s
    JOIN assignments a
        ON a.id = s.assignment_id
    WHERE s.id = NEW.submission_id;

    -- Existing foreign key handles invalid submission references.
    IF NOT FOUND THEN
        RETURN NEW;
    END IF;

    IF NEW.marks_obtained > v_max_marks THEN
        RAISE EXCEPTION
            'Marks obtained (%) cannot exceed assignment maximum marks (%)',
            NEW.marks_obtained,
            v_max_marks
        USING
            ERRCODE = '23514',
            CONSTRAINT = 'chk_grades_max_marks';
    END IF;

    RETURN NEW;
END;
$$;


-- ============================================================
-- 5. Create assignment maximum marks validation function
-- ============================================================

CREATE OR REPLACE FUNCTION validate_assignment_max_marks()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.max_marks IS NOT DISTINCT FROM OLD.max_marks THEN
        RETURN NEW;
    END IF;

    IF EXISTS (
        SELECT 1
        FROM submissions s
        JOIN grades g
            ON g.submission_id = s.id
        WHERE s.assignment_id = OLD.id
          AND g.marks_obtained > NEW.max_marks
    ) THEN
        RAISE EXCEPTION
            'Assignment maximum marks cannot be reduced to %. Existing grades exceed this value.',
            NEW.max_marks
        USING
            ERRCODE = '23514',
            CONSTRAINT = 'chk_assignments_existing_grades';
    END IF;

    RETURN NEW;
END;
$$;


-- ============================================================
-- 6. Create submission assignment validation function
-- ============================================================

CREATE OR REPLACE FUNCTION validate_submission_assignment()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_marks_obtained NUMERIC(7, 2);
    v_max_marks NUMERIC(7, 2);
BEGIN
    IF NEW.assignment_id IS NOT DISTINCT FROM OLD.assignment_id THEN
        RETURN NEW;
    END IF;

    SELECT marks_obtained
    INTO v_marks_obtained
    FROM grades
    WHERE submission_id = OLD.id;

    -- No grade exists for this submission.
    IF NOT FOUND THEN
        RETURN NEW;
    END IF;

    SELECT max_marks
    INTO v_max_marks
    FROM assignments
    WHERE id = NEW.assignment_id;

    -- Existing foreign key handles invalid assignment references.
    IF NOT FOUND THEN
        RETURN NEW;
    END IF;

    IF v_marks_obtained > v_max_marks THEN
        RAISE EXCEPTION
            'Submission cannot be moved: Existing grade (%) exceeds destination assignment maximum marks (%)',
            v_marks_obtained,
            v_max_marks
        USING
            ERRCODE = '23514',
            CONSTRAINT = 'chk_submissions_assignment_grade';
    END IF;

    RETURN NEW;
END;
$$;


-- ============================================================
-- 7. Create concurrency protection triggers
-- ============================================================

CREATE TRIGGER trg_grades_serialize_validation
BEFORE INSERT OR UPDATE OR DELETE
ON grades
FOR EACH STATEMENT
EXECUTE FUNCTION serialize_grade_validation();


CREATE TRIGGER trg_assignments_serialize_validation
BEFORE INSERT OR UPDATE OR DELETE
ON assignments
FOR EACH STATEMENT
EXECUTE FUNCTION serialize_grade_validation();


CREATE TRIGGER trg_submissions_serialize_validation
BEFORE INSERT OR UPDATE OR DELETE
ON submissions
FOR EACH STATEMENT
EXECUTE FUNCTION serialize_grade_validation();


-- ============================================================
-- 8. Create grade validation trigger
-- ============================================================

CREATE TRIGGER trg_validate_grade_marks
BEFORE INSERT OR UPDATE OF marks_obtained, submission_id
ON grades
FOR EACH ROW
EXECUTE FUNCTION validate_grade_marks();


-- ============================================================
-- 9. Create assignment validation trigger
-- ============================================================

CREATE TRIGGER trg_validate_assignment_max_marks
BEFORE UPDATE OF max_marks
ON assignments
FOR EACH ROW
EXECUTE FUNCTION validate_assignment_max_marks();


-- ============================================================
-- 10. Create submission validation trigger
-- ============================================================

CREATE TRIGGER trg_validate_submission_assignment
BEFORE UPDATE OF assignment_id
ON submissions
FOR EACH ROW
EXECUTE FUNCTION validate_submission_assignment();


-- ============================================================
-- End of migration V9
-- ============================================================