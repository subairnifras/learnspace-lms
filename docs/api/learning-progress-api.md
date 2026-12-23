# LearnSpace LMS — Learning Progress API

| Property | Value |
|---|---|
| Phase | 10.13 |
| API version | v1 |
| Document version | 1.0.1 |
| Date | 2026-12-22 |
| Status | All ten routes implemented and verified locally. |

## 1. Scope

Students record lesson access, change their own completion state, track published coursework and resume learning. Instructors monitor students in courses they own. Administrators have read-only oversight.

The implementation builds on [Course Management](course-management-api.md), [Enrollment Management](enrollment-management-api.md) and [FR-07](../database/requirements.md). It reuses [LessonProgress](../../Backend/src/main/java/com/learnspace/lms/entity/LessonProgress.java) and the existing schema. Phase 10 introduced no schema changes.

**Lesson completion and enrollment completion are separate.** Even at 100% lesson progress, these routes never call `Enrollment.complete()`. Required assessments, grades, certification and the criteria for verified course completion remain separate decisions.

## 2. Endpoint contract

[LessonProgressController](../../Backend/src/main/java/com/learnspace/lms/controller/LessonProgressController.java) serves the ten routes below. Every successful request returns HTTP 200 and the JSON representation shown below. A progress resource is addressed by the authenticated student and lesson, even before a row exists. Clients never supply a progress row ID.

| ID | Method | Path | Authority | Response |
|---|---|---|---|---|
| LP-01 | POST | /api/v1/lessons/{lessonId}/progress/access | STUDENT | LessonProgressResponse |
| LP-02 | PUT | /api/v1/lessons/{lessonId}/progress/complete | STUDENT | LessonProgressResponse |
| LP-03 | PUT | /api/v1/lessons/{lessonId}/progress/incomplete | STUDENT | LessonProgressResponse |
| LP-04 | GET | /api/v1/lessons/{lessonId}/progress | STUDENT | LessonProgressResponse |
| LP-05 | GET | /api/v1/courses/{courseId}/progress | STUDENT | CourseProgressResponse |
| LP-06 | GET | /api/v1/courses/{courseId}/progress/lessons | STUDENT | PageResponse<LessonProgressResponse> |
| LP-07 | GET | /api/v1/courses/{courseId}/progress/resume | STUDENT | ResumeResponse |
| LP-08 | GET | /api/v1/progress/my | STUDENT | PageResponse<CourseProgressResponse> |
| LP-09 | GET | /api/v1/courses/{courseId}/progress/students | Owning INSTRUCTOR or ADMIN | PageResponse<StudentProgressResponse> |
| LP-10 | GET | /api/v1/admin/progress | ADMIN | PageResponse<StudentProgressResponse> |

### Request conventions

- Send `Authorization: Bearer <access_token>` and `Accept: application/json`. Resolve identity and current roles through the existing database-backed principal.
- All ten routes are bodyless. Omit Content-Type. Reject any nonempty body, including whitespace and `{}`, with HTTP 400 `INVALID_REQUEST`.
- IDs accept ASCII decimal digits representing 1 through 9,223,372,036,854,775,807. Reject signs, surrounding whitespace, fractions, overflow and non-digits.
- Only LP-06, LP-08, LP-09 and LP-10 accept query parameters. Reject unknown or repeated parameters, including repeated identical values. No write accepts a student ID, completion flag, timestamp or course override.
- Responses use `Cache-Control: no-store` and UTC ISO 8601 timestamps. The server truncates lesson access and completion times to microseconds when the entity creates them, so PostgreSQL stores the same instants.
- GET requests never create rows, change timestamps or record access. Opening lesson content through the course API also leaves progress unchanged. Call LP-01 explicitly to record a visit.

## 3. Authorization and visibility

[SecurityConfig](../../Backend/src/main/java/com/learnspace/lms/config/SecurityConfig.java) matches each HTTP method and path and denies unmatched requests by default. Controller and service methods enforce roles. [LessonProgressAccessService](../../Backend/src/main/java/com/learnspace/lms/service/LessonProgressAccessService.java) checks eligibility and reporting scope. Multiple roles combine only for their authorized operations. An instructor or administrator who also has STUDENT must satisfy the same enrollment checks as any other student when using LP-01 through LP-08.

| Course and enrollment | Student reads | Student writes | Reporting population |
|---|---|---|---|
| PUBLISHED and ACTIVE | Yes | Yes | Included |
| PUBLISHED and COMPLETED | Yes | No | Included |
| ARCHIVED and ACTIVE or COMPLETED | Yes | No | Included |
| DRAFT, any enrollment | Concealed | Concealed | Excluded |
| Missing or CANCELLED enrollment | Concealed | Concealed | Excluded |

- Resolve the lesson, its module and its course together. Only published lessons in the authorized course are visible. Never infer eligibility from an existing progress row or from catalog visibility.
- A missing endpoint role returns HTTP 403. A missing or out-of-scope resource returns HTTP 404 with the same public error. Check visibility before reporting a state conflict. A visible read-only resource returns HTTP 409 on every write, including a no-op.
- LP-09 checks course ownership before querying students. Administrators may inspect any published or archived course. Another instructor's course, a draft or a missing course returns HTTP 404. An eligible empty roster returns an empty page.
- LP-10 applies administrative filters only to eligible records. Never use filter IDs to establish identity. Neither oversight route grants access to write on behalf of a student.
- Cancellation removes access and preserves progress. Reactivation restores access to eligible work. Unpublication hides the lesson and removes it from calculations and resume results. Republishing restores its saved state. No route deletes or reassigns progress.
- Enrollment history, including cancelled records, remains available under the enrollment API. Progress reporting is restricted to the population above.

## 4. Lesson state and write semantics

A missing row represents an unvisited lesson. Derive the state from the row and its completion flag. No additional database status column is required.

| State | Stored row | completed | completedAt | lastAccessedAt |
|---|---|---|---|---|
| NOT_STARTED | No | false | null | null |
| IN_PROGRESS | Yes | false | null | Set |
| COMPLETED | Yes | true | Set | Set |

| Operation | NOT_STARTED | IN_PROGRESS | COMPLETED |
|---|---|---|---|
| LP-01 Record access | Create IN_PROGRESS | Refresh access | Refresh access, retain completion |
| LP-02 Mark complete | Create COMPLETED | Set COMPLETED | Return unchanged |
| LP-03 Mark incomplete | Return unchanged, no insert | Return unchanged | Clear completion, return IN_PROGRESS |
| LP-04 Read lesson | Return NOT_STARTED | Return stored state | Return stored state |

LP-01 records a new visit each time. LP-02 and LP-03 are idempotent. A real completion or reversal also records access. Repeated PUT requests preserve both timestamps. Marking an unvisited lesson incomplete leaves it NOT_STARTED without inserting a row. Completing again after reversal sets a fresh completion time. The service checks permissions and lifecycle even when the requested state already matches.

## 5. Course progress and resume behaviour

### LP-05 Course summary

Count all currently published lessons in the course, including those without progress rows. Count a completion only when the same student has a completed record for a lesson in that set. Compute both counts from a consistent view.

`progressPercent = 100 × completedLessons / totalLessons`

[LessonProgressCalculation](../../Backend/src/main/java/com/learnspace/lms/service/LessonProgressCalculation.java) uses decimal arithmetic and rounds once to two decimal places with `HALF_UP`. An empty curriculum yields 0.00. Two of three lessons yield 66.67. A student who completes 19,999 of 20,000 lessons sees 100.00 but still has one lesson to resume. `ALL_COMPLETED` requires equal counts and at least one published lesson.

`lastAccessedAt` is the latest access among visible lessons or null. Adding, hiding or republishing lessons can change the percentage. A COMPLETED enrollment stays terminal even if its current percentage drops below 100.

### LP-06 Lesson breakdown

Start from the published curriculum and left join only the caller's progress. Include unvisited lessons. Order by module sort order, lesson sort order and lesson ID, all ascending. Apply the optional state filter before pagination. Counts in LP-05 remain independent of this filter.

### LP-07 Resume learning

[ResumeLearningPolicy](../../Backend/src/main/java/com/learnspace/lms/service/ResumeLearningPolicy.java) uses the visible course summary and the highest-ranked eligible lesson from the same database snapshot.

1. Choose the most recently accessed visible IN_PROGRESS lesson. Break equal timestamps by descending progress row ID.
2. Otherwise choose the first NOT_STARTED lesson in LP-06 curriculum order.
3. If all visible lessons are complete, return `ALL_COMPLETED` with a null lesson. If none are published, return `NO_PUBLISHED_LESSONS` with a null lesson.

Resume is a read-only navigation hint. For archived courses and completed enrollments, the student may review visible materials but cannot update progress.

### LP-08 Personal overview

Return one course summary for each eligible enrollment of the caller, including courses with zero recorded activity. Do not aggregate multiple students or expose another student's identity.

### LP-09 Course reporting and LP-10 administrative reporting

Return one student summary per eligible enrollment, including students with no progress. Use the same published-lesson calculation as LP-05. LP-09 fixes the course from the path. LP-10 combines all supplied filters with logical AND. A valid filter with no matches returns HTTP 200 and an empty page.

## 6. Pagination, sorting and filters

All four lists accept `page` (default 0) and `size` (default 20). Accept unsigned decimal integers only. Require page ≥ 0, size from 1 through 100 and page × size ≤ 2,147,483,647. Reject an invalid offset before running a query.

| Route | Additional filters | Allowed sortBy | Default order |
|---|---|---|---|
| LP-06 | state | Fixed curriculum order, no sort parameters | Section 5 |
| LP-08 | enrollmentStatus | courseCode, courseTitle, lastAccessedAt, progressPercent | lastAccessedAt desc |
| LP-09 | enrollmentStatus | studentId, lastAccessedAt, progressPercent | studentId asc |
| LP-10 | enrollmentStatus, studentId, courseId, instructorId | studentId, courseCode, courseTitle, lastAccessedAt, progressPercent | lastAccessedAt desc |

- `state` accepts exactly NOT_STARTED, IN_PROGRESS or COMPLETED. `enrollmentStatus` accepts exactly ACTIVE or COMPLETED. Omission includes all eligible values.
- LP-08 through LP-10 accept `sortDirection` as lowercase `asc` or `desc`. Omitted field and direction each use their route default. Map public fields to fixed query expressions. Sort percentages numerically, place null dates last in either direction and append enrollment ID in the same direction for ties.
- Apply visibility and filters before counting, ordering and pagination. Use the existing [PageResponse](../../Backend/src/main/java/com/learnspace/lms/dto/common/PageResponse.java) metadata. Empty and out-of-range pages have an empty `content` array and retain the correct filtered totals.

## 7. Response schemas and examples

Examples show the complete public field sets. IDs are positive 64-bit integers, counts are nonnegative integers, titles and codes are strings, and timestamps follow section 2. Include nullable fields explicitly. Do not serialize entities, credentials, email addresses, roles, lesson content, grades or submission details.

### LessonProgressResponse

LP-01 through LP-04 use this shape, as do LP-06 items. The lesson ID identifies the resource. `state` and the boolean `completed` must agree with section 4.

```http
PUT /api/v1/lessons/301/progress/complete HTTP/1.1
Authorization: Bearer <access_token>
Accept: application/json
```

```json
{
  "courseId": 101,
  "moduleId": 201,
  "lessonId": 301,
  "lessonTitle": "Requirements analysis",
  "state": "COMPLETED",
  "completed": true,
  "completedAt": "2026-12-22T10:15:00.123456Z",
  "lastAccessedAt": "2026-12-22T10:15:00.123456Z"
}
```

### CourseProgressResponse

LP-05 and each LP-08 item use this shape. The enrollment status is independent of the numeric progress percentage.

```json
{
  "courseId": 101,
  "courseCode": "SE101",
  "courseTitle": "Software Engineering",
  "enrollmentStatus": "ACTIVE",
  "totalLessons": 3,
  "completedLessons": 2,
  "progressPercent": 66.67,
  "lastAccessedAt": "2026-12-22T10:15:00.123456Z"
}
```

### ResumeResponse

LP-07 returns a `reason` and a nullable `lesson`. The lesson uses LessonProgressResponse. The four reasons are `LAST_IN_PROGRESS`, `NEXT_NOT_STARTED`, `ALL_COMPLETED` and `NO_PUBLISHED_LESSONS`, in accordance with section 5.

```json
{
  "reason": "NEXT_NOT_STARTED",
  "lesson": {
    "courseId": 101,
    "moduleId": 201,
    "lessonId": 303,
    "lessonTitle": "Design review",
    "state": "NOT_STARTED",
    "completed": false,
    "completedAt": null,
    "lastAccessedAt": null
  }
}
```

### StudentProgressResponse and page envelope

LP-09 and LP-10 items contain `student` with only ID, first name and last name, and `progress` with the CourseProgressResponse shape. Example for `GET /api/v1/courses/101/progress/students?enrollmentStatus=ACTIVE&page=0&size=20`.

```json
{
  "content": [
    {
      "student": { "id": 72, "firstName": "Alex", "lastName": "Silva" },
      "progress": {
        "courseId": 101,
        "courseCode": "SE101",
        "courseTitle": "Software Engineering",
        "enrollmentStatus": "ACTIVE",
        "totalLessons": 3,
        "completedLessons": 2,
        "progressPercent": 66.67,
        "lastAccessedAt": "2026-12-22T10:15:00.123456Z"
      }
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

## 8. Error contract

Use the existing `ApiErrorResponse` and `FieldValidationError` structures. Use public field names for validation errors. Never include rejected values, private record details, SQL or stack traces. Security filters may reject a request before MVC validation or method resolution.

| HTTP | Code | Condition |
|---|---|---|
| 400 | INVALID_REQUEST | Nonempty body |
| 400 | VALIDATION_ERROR | Invalid ID, unknown or repeated parameter, invalid filter, sort or pagination |
| 401 | UNAUTHORIZED | Missing, invalid or expired token |
| 403 | ACCESS_DENIED | Required role missing |
| 404 | RESOURCE_NOT_FOUND | Missing or concealed resource, including inaccessible student work |
| 405 | METHOD_NOT_ALLOWED | Unsupported method when MVC resolves the route |
| 409 | INVALID_RESOURCE_STATE | Write to visible archived course or completed enrollment |
| 500 | INTERNAL_SERVER_ERROR | Unexpected failure |

A missing progress row for an eligible lesson is a normal NOT_STARTED response. Concurrent first visits serialize on the enrollment row. Missing or concealed resources use `ProgressResourceNotFoundException` (404). Visible read-only writes use `ReadOnlyProgressException` (409). Both reuse the shared exception handlers.

```json
{
  "timestamp": "2026-12-22T10:20:00Z",
  "status": 409,
  "error": "Conflict",
  "code": "INVALID_RESOURCE_STATE",
  "message": "The operation is not allowed in the current resource state",
  "path": "/api/v1/lessons/301/progress/complete",
  "fieldErrors": []
}
```

## 9. Transactions and persistence

[LessonProgressService](../../Backend/src/main/java/com/learnspace/lms/service/LessonProgressService.java) uses read-only `REPEATABLE_READ` transactions for LP-04 through LP-10. Resume decisions, page content and totals use a consistent view even when other transactions change the curriculum or progress.

LP-01 through LP-03 each run in a `READ_COMMITTED` transaction.

1. The service resolves the student from the principal and looks up only the visible parent course ID before waiting for locks.
2. `CourseRepository.lockForProgress` takes a shared course lock (`FOR SHARE`). Students can work concurrently while archival and curriculum changes requiring an exclusive course lock must wait.
3. `EnrollmentRepository.lockForProgress` locks the student's enrollment for that course (`FOR UPDATE`). This serializes writes for that student and course even when no lesson progress row exists yet.
4. The service reloads the lesson within the locked course and checks publication, module and course relationships, ownership and enrollment eligibility. Hidden resources take precedence over read-only conflicts.
5. `LessonProgressRepository.lockProgress` locks an existing row by student, course and lesson (`FOR UPDATE`). The service applies the transition in section 4, flushes changes and reads back the visible projection so the response reflects persisted timestamp precision. Locks remain held until transaction completion. Failed writes roll back.

[LessonProgressRepository](../../Backend/src/main/java/com/learnspace/lms/repository/LessonProgressRepository.java) and [ProgressQueries](../../Backend/src/main/java/com/learnspace/lms/repository/ProgressQueries.java) use scoped projections for lesson reads and grouped queries for course summaries and reporting. The queries include eligible enrollments without activity and exclude unpublished lessons from both counts.

The database retains [V4 uniqueness and completion checks](../../Backend/src/main/resources/db/migration/V4__create_learning_progress_tables.sql), [V11 enrollment integrity](../../Backend/src/main/resources/db/migration/V11__enforce_enrollment_integrity.sql) and [V12 identity protection](../../Backend/src/main/resources/db/migration/V12__protect_academic_record_identity.sql). The service checks course and lesson publication separately because the active-enrollment trigger does not enforce them.

## 10. Local regression results

The full backend Maven regression passed on 2026-12-22 against the dedicated PostgreSQL database `learnspace_lms_test`. The run used the existing schema with Hibernate validation, Flyway disabled and SQL initialization disabled. No migrations ran.

| Scope | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| Full backend regression | 1,844 | 0 | 0 | 0 |
| Learning Progress suites included in that total | 218 | 0 | 0 | 0 |

The 218 tests include the 12 existing lesson progress repository tests. These are local results from Phase 10.13. No CI result is claimed.

| Coverage | Passed | What the tests verified |
|---|---:|---|
| [API integration](../../Backend/src/test/java/com/learnspace/lms/controller/LessonProgressApiIntegrationTest.java) | 27 | All ten routes, signed tokens, database roles, lifecycle changes, persisted timestamps, resume decisions, reporting, rollback and concurrent requests |
| [Controller](../../Backend/src/test/java/com/learnspace/lms/controller/LessonProgressControllerTest.java) | 44 | Endpoint permissions, body rejection, identifier and query validation, cache headers and error responses |
| Service | 17 | Lock order, idempotency, eligibility checks, scoped reads, reporting and failure propagation |
| [Transaction integration](../../Backend/src/test/java/com/learnspace/lms/service/LessonProgressTransactionIntegrationTest.java) | 5 | Service isolation, rollback after insert and update, retry and timestamp precision |
| Access and query policies | 48 | Ownership, combined roles, visibility, filters, pagination and deterministic sorting |
| Calculation and resume policies | 25 | Rounding boundaries, empty curricula, exact completion counts and all four resume reasons |
| Response DTOs, mapping and exception handling | 29 | Public field sets, nulls, timestamp consistency, student privacy and safe error messages |
| Repository and locking integration | 23 | Published counts, scoped queries, unvisited lessons, tied timestamps, transaction requirements and blocking across PostgreSQL connections |

### Concurrency coverage

The transaction integration tests commit their fixtures before calling the service without an outer test transaction. During resume and instructor reporting reads, a second PostgreSQL connection commits a lesson completion. The current request retains its original `REPEATABLE_READ` snapshot and the next request sees the completion.

For both a first completion and an update to existing progress, the tests verify `READ_COMMITTED` and force a failure after the database flush. The failed insert leaves no row. The failed update preserves the previous state and timestamps. Both cases retain the active enrollment and allow a successful retry. A separate test compares entity timestamps before and after a database refresh across creation, completion, access and reversal.

The API tests issued competing requests for first access, repeated completion, completion against reversal, and completion against cancellation, archival or lesson unpublication. They checked final row counts and completion timestamps after the requests finished. A separate rollback test verified that an uncommitted first visit left no progress row.

[LessonProgressLockIntegrationTest](../../Backend/src/test/java/com/learnspace/lms/repository/LessonProgressLockIntegrationTest.java) verified shared course reads, conflicts with exclusive course writers, serialization before the first progress insert and rollback of an existing progress update.
