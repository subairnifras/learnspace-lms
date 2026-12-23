package com.learnspace.lms.repository;

/** Shared HQL fragments keep eligibility identical in page and count queries. */
final class ProgressQueries {
    private ProgressQueries() {}

    private static final String ELIGIBLE = """
            where e.status in (ACTIVE, COMPLETED) and c.status in (PUBLISHED, ARCHIVED)
            """;
    private static final String LESSONS = """
            from Enrollment e join e.course c
            join Lesson l on l.course = c and l.published = true
            join l.module m on m.course = c
            """;
    private static final String STUDENT = ELIGIBLE + " and e.student.id = :studentId ";
    static final String VISIBLE = LESSONS + STUDENT;
    private static final String PROGRESS = """
            left join LessonProgress p on p.lesson = l and p.student = e.student and p.course = c
            """;
    static final String ROWS = LESSONS + PROGRESS + STUDENT;
    private static final String STATE = """
            case when p.id is null then 'NOT_STARTED'
                 when p.completed = true then 'COMPLETED' else 'IN_PROGRESS' end
            """;
    static final String LESSON = """
            select c.id as courseId, m.id as moduleId, l.id as lessonId, l.title as lessonTitle,
                   p.completedAt as completedAt, p.lastAccessedAt as lastAccessedAt,
            """ + STATE + " as state " + ROWS;
    static final String FILTER = " and c.id = :courseId and (:state is null or :state = " + STATE + ") ";

    // Start from enrollment so zero-activity students and empty courses remain visible.
    static final String SUMMARY = """
            e.id as enrollmentId, c.id as courseId, c.courseCode as courseCode,
            c.title as courseTitle, e.status as enrollmentStatus, count(l.id) as totalLessons,
            count(p.completedAt) as completedLessons, max(p.lastAccessedAt) as lastAccessedAt,
            coalesce(round(100.0BD * count(p.completedAt) / nullif(count(l.id), 0), 2), 0) as progressPercent
            """;
    private static final String BASE = " from Enrollment e join e.course c ";
    static final String COUNT = "select count(e) " + BASE + ELIGIBLE;
    static final String AGGREGATE = BASE
            + " left join Lesson l on l.course = c and l.published = true " + PROGRESS + ELIGIBLE;
    static final String GROUP = " group by e.id, e.status, c.id, c.courseCode, c.title ";
    static final String REPORT = """
            select e.student.id as studentId, e.student.firstName as firstName, e.student.lastName as lastName,
            """ + SUMMARY + AGGREGATE;
    static final String REPORT_GROUP = GROUP + ", e.student.id, e.student.firstName, e.student.lastName ";
    private static final String STATUS = " and (:status is null or e.status = :status) ";
    static final String MINE = STATUS + " and e.student.id = :studentId ";
    static final String OWNED = STATUS + " and c.id = :courseId and c.instructor.id = :instructorId ";
    static final String ADMIN = STATUS + """
            and (:studentId is null or e.student.id = :studentId)
            and (:courseId is null or c.id = :courseId)
            and (:instructorId is null or c.instructor.id = :instructorId)
            """;
}
