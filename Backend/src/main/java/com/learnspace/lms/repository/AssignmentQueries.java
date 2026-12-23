package com.learnspace.lms.repository;

/** Shared predicates keep assignment page content and generated counts in the same scope. */
final class AssignmentQueries {
    private AssignmentQueries() {}

    static final String BASE = "select a from Assignment a join a.course c where ";
    static final String OWNER = "c.id = :courseId and c.instructor.id = :instructorId ";
    static final String ADMIN = """
            (:courseId is null or c.id = :courseId)
            and (:instructorId is null or c.instructor.id = :instructorId)
            """;
    static final String STUDENT = """
            select a from Assignment a join a.course c join Enrollment e on e.course = c
            where a.published = true and e.student.id = :studentId
            """;
    static final String VISIBLE = STUDENT + """
            and e.status in (ACTIVE, COMPLETED) and c.status in (PUBLISHED, ARCHIVED)
            """;
    static final String UPCOMING = STUDENT + """
            and e.status = ACTIVE and c.status = PUBLISHED and a.dueAt > :now
            """;
    static final String COURSE_FILTER = " and (:courseId is null or c.id = :courseId) ";

    // A single caller-supplied instant applies to the entire page, including its count.
    static final String STATUS = """
            and (:status is null
                or (:status = 'DRAFT' and a.published = false)
                or (:status = 'OPEN' and a.published = true and a.dueAt > :now)
                or (:status = 'CLOSED' and a.published = true and a.dueAt <= :now))
            """;
    static final String FILTERS = """
            and locate(lower(coalesce(:search, '')), lower(a.title)) > 0
            and a.dueAt >= coalesce(:dueFrom, a.dueAt)
            and (cast(:dueTo as Instant) is null or a.dueAt < :dueTo)
            """;
}
