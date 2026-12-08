-- ============================================================
-- LearnSpace LMS
-- Migration: V12
-- Description: Protect academic record identity
--
-- Objectives:
-- 1. Prevent lesson progress reassignment.
-- 2. Prevent submission reassignment.
-- 3. Prevent grade reassignment.
-- 4. Protect academic record primary key identities.
-- 5. Preserve existing enrollment and grade validation.
-- ============================================================


-- ============================================================
-- 1. Academic record identity protection function
-- ============================================================

CREATE FUNCTION public.protect_academic_record_identity()
RETURNS TRIGGER
LANGUAGE plpgsql
SET search_path = pg_catalog, public
AS $function$
BEGIN

    CASE TG_TABLE_NAME

        -- ----------------------------------------------------
        -- Lesson progress identity protection
        -- ----------------------------------------------------

        WHEN 'lesson_progress' THEN

            IF NEW.id IS DISTINCT FROM OLD.id
               OR NEW.student_id IS DISTINCT FROM OLD.student_id
               OR NEW.lesson_id IS DISTINCT FROM OLD.lesson_id
               OR NEW.course_id IS DISTINCT FROM OLD.course_id
            THEN

                RAISE EXCEPTION
                    'Lesson progress identity cannot be modified'
                USING
                    ERRCODE = '23514',
                    CONSTRAINT = 'chk_lesson_progress_immutable_identity';

            END IF;


        -- ----------------------------------------------------
        -- Submission identity protection
        -- ----------------------------------------------------

        WHEN 'submissions' THEN

            IF NEW.id IS DISTINCT FROM OLD.id
               OR NEW.student_id IS DISTINCT FROM OLD.student_id
               OR NEW.assignment_id IS DISTINCT FROM OLD.assignment_id
               OR NEW.course_id IS DISTINCT FROM OLD.course_id
            THEN

                RAISE EXCEPTION
                    'Submission identity cannot be modified'
                USING
                    ERRCODE = '23514',
                    CONSTRAINT = 'chk_submissions_immutable_identity';

            END IF;


        -- ----------------------------------------------------
        -- Grade identity protection
        -- ----------------------------------------------------

        WHEN 'grades' THEN

            IF NEW.id IS DISTINCT FROM OLD.id
               OR NEW.submission_id IS DISTINCT FROM OLD.submission_id
            THEN

                RAISE EXCEPTION
                    'Grade identity cannot be modified'
                USING
                    ERRCODE = '23514',
                    CONSTRAINT = 'chk_grades_immutable_identity';

            END IF;


        -- ----------------------------------------------------
        -- Reject unsupported trigger usage
        -- ----------------------------------------------------

        ELSE

            RAISE EXCEPTION
                'Unsupported academic identity protection table: %',
                TG_TABLE_NAME;

    END CASE;

    RETURN NEW;

END;
$function$;


-- ============================================================
-- 2. Protect lesson progress identity
-- ============================================================

CREATE TRIGGER trg_lesson_progress_protect_identity
BEFORE UPDATE
ON public.lesson_progress
FOR EACH ROW
EXECUTE FUNCTION public.protect_academic_record_identity();


-- ============================================================
-- 3. Protect submission identity
-- ============================================================

CREATE TRIGGER trg_submissions_protect_identity
BEFORE UPDATE
ON public.submissions
FOR EACH ROW
EXECUTE FUNCTION public.protect_academic_record_identity();


-- ============================================================
-- 4. Protect grade identity
-- ============================================================

CREATE TRIGGER trg_grades_protect_identity
BEFORE UPDATE
ON public.grades
FOR EACH ROW
EXECUTE FUNCTION public.protect_academic_record_identity();


-- ============================================================
-- 5. Database documentation
-- ============================================================

COMMENT ON FUNCTION public.protect_academic_record_identity()
IS 'Prevents modification of established academic record identities while permitting legitimate non-identity updates.';

COMMENT ON TRIGGER trg_lesson_progress_protect_identity
ON public.lesson_progress
IS 'Prevents reassignment of lesson progress to another student, lesson or course.';

COMMENT ON TRIGGER trg_submissions_protect_identity
ON public.submissions
IS 'Prevents reassignment of submissions to another student, assignment or course.';

COMMENT ON TRIGGER trg_grades_protect_identity
ON public.grades
IS 'Prevents reassignment of grades to another submission.';


-- ============================================================
-- End of migration V12
-- ============================================================