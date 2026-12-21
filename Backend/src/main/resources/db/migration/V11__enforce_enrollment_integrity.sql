-- ============================================================
-- LearnSpace LMS
-- V11: Enforce Enrollment Integrity
--
-- Objectives:
-- G01: Protect enrollments containing academic history.
-- G02: Prevent lesson progress without enrollment.
-- G03: Prevent submissions without enrollment.
-- G04: Prevent learning activity under inactive enrollment.
-- G05: Prevent submissions under inactive enrollment.
-- ============================================================


-- ============================================================
-- 1. Add course relationship columns
-- ============================================================

ALTER TABLE public.lessons
    ADD COLUMN course_id BIGINT;

ALTER TABLE public.lesson_progress
    ADD COLUMN course_id BIGINT;

ALTER TABLE public.submissions
    ADD COLUMN course_id BIGINT;


-- ============================================================
-- 2. Backfill existing records
-- ============================================================

UPDATE public.lessons l
SET course_id = m.course_id
FROM public.modules m
WHERE m.id = l.module_id;

UPDATE public.lesson_progress p
SET course_id = l.course_id
FROM public.lessons l
WHERE l.id = p.lesson_id;

UPDATE public.submissions s
SET course_id = a.course_id
FROM public.assignments a
WHERE a.id = s.assignment_id;


-- ============================================================
-- 3. Validate existing enrollment relationships
-- ============================================================

DO $$
BEGIN

    IF EXISTS (
        SELECT 1
        FROM public.lesson_progress p
        WHERE NOT EXISTS (
            SELECT 1
            FROM public.enrollments e
            WHERE e.student_id = p.student_id
              AND e.course_id = p.course_id
        )
    ) THEN
        RAISE EXCEPTION
            'Migration V11 failed: Lesson progress without matching enrollment';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM public.submissions s
        WHERE NOT EXISTS (
            SELECT 1
            FROM public.enrollments e
            WHERE e.student_id = s.student_id
              AND e.course_id = s.course_id
        )
    ) THEN
        RAISE EXCEPTION
            'Migration V11 failed: Submission without matching enrollment';
    END IF;

END $$;


-- ============================================================
-- 4. Make course relationships mandatory
-- ============================================================

ALTER TABLE public.lessons
    ALTER COLUMN course_id SET NOT NULL;

ALTER TABLE public.lesson_progress
    ALTER COLUMN course_id SET NOT NULL;

ALTER TABLE public.submissions
    ALTER COLUMN course_id SET NOT NULL;


-- ============================================================
-- 5. Create composite unique constraints
-- ============================================================

ALTER TABLE public.modules
    ADD CONSTRAINT uk_modules_id_course
    UNIQUE (id, course_id);

ALTER TABLE public.lessons
    ADD CONSTRAINT uk_lessons_id_course
    UNIQUE (id, course_id);

ALTER TABLE public.assignments
    ADD CONSTRAINT uk_assignments_id_course
    UNIQUE (id, course_id);


-- ============================================================
-- 6. Enforce course consistency
-- ============================================================

ALTER TABLE public.lessons
    ADD CONSTRAINT fk_lessons_module_course
    FOREIGN KEY (module_id, course_id)
    REFERENCES public.modules (id, course_id)
    ON DELETE RESTRICT
    ON UPDATE RESTRICT;

ALTER TABLE public.lesson_progress
    ADD CONSTRAINT fk_lesson_progress_lesson_course
    FOREIGN KEY (lesson_id, course_id)
    REFERENCES public.lessons (id, course_id)
    ON DELETE RESTRICT
    ON UPDATE RESTRICT;

ALTER TABLE public.submissions
    ADD CONSTRAINT fk_submissions_assignment_course
    FOREIGN KEY (assignment_id, course_id)
    REFERENCES public.assignments (id, course_id)
    ON DELETE RESTRICT
    ON UPDATE RESTRICT;


-- ============================================================
-- 7. Enforce mandatory enrollment relationships
-- ============================================================

ALTER TABLE public.lesson_progress
    ADD CONSTRAINT fk_lesson_progress_enrollment
    FOREIGN KEY (student_id, course_id)
    REFERENCES public.enrollments (student_id, course_id)
    ON DELETE RESTRICT
    ON UPDATE RESTRICT;

ALTER TABLE public.submissions
    ADD CONSTRAINT fk_submissions_enrollment
    FOREIGN KEY (student_id, course_id)
    REFERENCES public.enrollments (student_id, course_id)
    ON DELETE RESTRICT
    ON UPDATE RESTRICT;


-- ============================================================
-- 8. Create supporting indexes
-- ============================================================

CREATE INDEX idx_lessons_module_course
    ON public.lessons (module_id, course_id);

CREATE INDEX idx_lesson_progress_lesson_course
    ON public.lesson_progress (lesson_id, course_id);

CREATE INDEX idx_lesson_progress_student_course
    ON public.lesson_progress (student_id, course_id);

CREATE INDEX idx_submissions_assignment_course
    ON public.submissions (assignment_id, course_id);

CREATE INDEX idx_submissions_student_course
    ON public.submissions (student_id, course_id);


-- ============================================================
-- 9. Active enrollment validation function
-- ============================================================

CREATE FUNCTION public.validate_active_enrollment()
RETURNS TRIGGER
LANGUAGE plpgsql
SET search_path = pg_catalog, public
AS $$
DECLARE
    v_enrollment_status VARCHAR(20);
BEGIN

    -- Lock the matching enrollment until transaction completion.
    -- This prevents concurrent status changes from bypassing
    -- the active enrollment validation.

    SELECT e.status
    INTO v_enrollment_status
    FROM public.enrollments e
    WHERE e.student_id = NEW.student_id
      AND e.course_id = NEW.course_id
    FOR SHARE;

    -- Missing enrollment is rejected by the composite FK.

    IF NOT FOUND THEN
        RETURN NEW;
    END IF;

    IF v_enrollment_status <> 'ACTIVE' THEN
        RAISE EXCEPTION
            'Academic activity requires ACTIVE enrollment. Current status: %',
            v_enrollment_status
        USING
            ERRCODE = '23514',
            CONSTRAINT = CASE
                WHEN TG_TABLE_NAME = 'lesson_progress'
                THEN 'chk_lesson_progress_active_enrollment'
                ELSE 'chk_submissions_active_enrollment'
            END;
    END IF;

    RETURN NEW;

END;
$$;


-- ============================================================
-- 10. Lesson progress enrollment validation
-- ============================================================

CREATE TRIGGER trg_validate_lesson_progress_enrollment
BEFORE INSERT OR UPDATE
ON public.lesson_progress
FOR EACH ROW
EXECUTE FUNCTION public.validate_active_enrollment();


-- ============================================================
-- 11. Submission enrollment validation
-- ============================================================

CREATE TRIGGER trg_validate_submission_enrollment
BEFORE INSERT OR UPDATE
ON public.submissions
FOR EACH ROW
EXECUTE FUNCTION public.validate_active_enrollment();


-- ============================================================
-- 12. Database documentation
-- ============================================================

COMMENT ON COLUMN public.lessons.course_id IS
    'Course associated with the parent module.';

COMMENT ON COLUMN public.lesson_progress.course_id IS
    'Course associated with the lesson and student enrollment.';

COMMENT ON COLUMN public.submissions.course_id IS
    'Course associated with the assignment and student enrollment.';

COMMENT ON CONSTRAINT fk_lesson_progress_enrollment
ON public.lesson_progress IS
    'Requires a matching student-course enrollment and protects academic history.';

COMMENT ON CONSTRAINT fk_submissions_enrollment
ON public.submissions IS
    'Requires a matching student-course enrollment and protects submission history.';

COMMENT ON FUNCTION public.validate_active_enrollment() IS
    'Requires active enrollment for lesson progress and submission inserts or updates.';


-- ============================================================
-- End of V11 migration
-- ============================================================