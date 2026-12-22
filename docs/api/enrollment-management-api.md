# LearnSpace LMS — Student Enrollment Management API

| Property | Value |
|---|---|
| Phase | 9.12 |
| API version | v1 |
| Document version | 1.1.1 |
| Status | All eight routes implemented and verified locally |
| Updated | 2026-12-22 |
| Audience | Backend, frontend and QA |

## 1. Scope and compatibility

Students can join published courses, inspect their enrollment history, cancel an active enrollment and reactivate a cancelled one. Instructors can review their own course rosters. Administrators have read-only oversight.

The eight routes below complement [Course Management](course-management-api.md). The existing `GET /api/v1/courses/enrolled` continues to return **course summaries** for eligible learning access. `GET /api/v1/enrollments/my` returns **enrollment records**, including cancelled records. Seeing a record never grants access to protected course content.

The implementation reuses [Enrollment](../../Backend/src/main/java/com/learnspace/lms/entity/Enrollment.java), [EnrollmentRepository](../../Backend/src/main/java/com/learnspace/lms/repository/EnrollmentRepository.java) and the current database schema. It introduces no migration, physical deletion, arbitrary status update, manual completion, bulk enrollment or third-party enrollment operation.

## 2. Request conventions

- Send `Authorization: Bearer <access_token>` and accept `application/json`. Use the existing JWT authentication flow and current database-backed principal.
- All eight routes are bodyless. Omit the body and Content-Type. Reject a non-empty body, including `{}`, with HTTP 400 `INVALID_REQUEST`.
- Resource IDs are decimal integers from 1 through 9,223,372,036,854,775,807. Reject signs, fractions, whitespace, overflow and non-digits with HTTP 400 when validation is reached.
- Only the three collection reads accept query parameters, as specified in section 6. Never accept a student ID, status, timestamp or ownership override on a write.
- Return timestamps as ISO 8601 UTC instants. Return `Cache-Control: no-store` on enrollment responses, including errors.
- New enrollments use PostgreSQL microsecond precision for `enrolledAt`. Creation, retrieval, cancellation and reactivation return the same original timestamp.
- On successful enrollment, browser clients from allowed CORS origins can read the `Location` response header. It contains the relative URL of the new enrollment.

## 3. Business rules

| ID | Rule |
|---|---|
| ENR-BR01 | Self-enrollment requires an authenticated user with the explicit STUDENT role. |
| ENR-BR02 | Resolve the acting student from the authenticated principal on every self-service operation. |
| ENR-BR03 | Only PUBLISHED courses accept new enrollment. |
| ENR-BR04 | DRAFT courses are unavailable to students. Conceal private drafts with HTTP 404. |
| ENR-BR05 | ARCHIVED courses prohibit new enrollment, cancellation and reactivation. Preserve eligible read access. |
| ENR-BR06 | Allow at most one enrollment per student and course across all statuses. |
| ENR-BR07 | Create an ACTIVE record with server-generated ID and enrolledAt. Set completedAt to null. |
| ENR-BR08 | Student authority permits access only to the caller's own records. |
| ENR-BR09 | Only the owning student may cancel an ACTIVE enrollment in a PUBLISHED course. |
| ENR-BR10 | CANCELLED removes protected learning access through that enrollment. |
| ENR-BR11 | Only the owning student may reactivate a CANCELLED enrollment in a PUBLISHED course. |
| ENR-BR12 | Reactivation preserves the enrollment ID, original enrolledAt and all academic records. |
| ENR-BR13 | COMPLETED retains read access to eligible published materials. |
| ENR-BR14 | COMPLETED is terminal. Reject cancellation, reactivation and repeated completion. |
| ENR-BR15 | Only a trusted backend operation may complete an ACTIVE enrollment after verifying academic requirements. |
| ENR-BR16 | Instructor authority permits inspection only of enrollments in courses the instructor owns. |
| ENR-BR17 | Administrator authority permits read-only enrollment oversight. |
| ENR-BR18 | No enrollment action may delete or reassign progress, submissions, grades or enrollment history. |
| ENR-BR19 | Execute every mutation and its eligibility checks in one transaction. |
| ENR-BR20 | Conceal inaccessible private records and resources with the same HTTP 404 as missing resources. |
| ENR-BR21 | A student who is also the course instructor cannot enroll or reactivate in their own course. |
| ENR-BR22 | Concurrent requests must preserve uniqueness, course lifecycle and enrollment state invariants. |

### Lifecycle

| Current state | Operation | Result | Time fields |
|---|---|---|---|
| No record | Enroll | ACTIVE | Set enrolledAt once |
| ACTIVE | Cancel | CANCELLED | Keep enrolledAt and null completedAt |
| CANCELLED | Reactivate | ACTIVE | Keep enrolledAt and null completedAt |
| ACTIVE | Verified backend completion | COMPLETED | Set completedAt at or after enrolledAt |

All other transitions conflict. Cancellation and reactivation change one row. The current schema records the original enrollment time and completion time, with no separate cancellation or reactivation timeline.

Completion criteria, including required lessons, assessments and the effect of later curriculum changes, need a separate Learning Progress decision. Until then, these routes never trigger completion. A completed enrollment remains terminal even when new content appears.

### Access after a transition

| Course | ACTIVE | COMPLETED | CANCELLED |
|---|---|---|---|
| DRAFT | No learning access | No learning access | No learning access |
| PUBLISHED | Published materials and eligible activity | Published materials, read-only | No learning access |
| ARCHIVED | Published materials, read-only | Published materials, read-only | No learning access |

Student access always excludes unpublished lessons. Keep the Phase 8 visibility rule for modules without published lessons. Published catalog metadata remains available separately. Progress and submission writes require both an ACTIVE enrollment and a PUBLISHED course. The database active-enrollment trigger alone cannot enforce the course state.

## 4. Endpoint contract

| ID | Method | Path | Required authority | Success |
|---|---|---|---|---|
| ENR-API01 | POST | /api/v1/courses/{courseId}/enroll | STUDENT | 201 EnrollmentResponse |
| ENR-API02 | GET | /api/v1/enrollments/my | STUDENT | 200 PageResponse<EnrollmentSummaryResponse> |
| ENR-API03 | GET | /api/v1/enrollments/{enrollmentId} | Record owner, course instructor or ADMIN | 200 EnrollmentResponse |
| ENR-API04 | POST | /api/v1/enrollments/{enrollmentId}/cancel | Owning STUDENT | 200 EnrollmentResponse |
| ENR-API05 | POST | /api/v1/enrollments/{enrollmentId}/reactivate | Owning STUDENT | 200 EnrollmentResponse |
| ENR-API06 | GET | /api/v1/courses/{courseId}/enrollments | Owning INSTRUCTOR or ADMIN | 200 PageResponse<EnrollmentSummaryResponse> |
| ENR-API07 | GET | /api/v1/admin/enrollments | ADMIN | 200 PageResponse<EnrollmentSummaryResponse> |
| ENR-API08 | GET | /api/v1/courses/{courseId}/enrollment | STUDENT | 200 EnrollmentResponse |

### ENR-API01 — Enroll

Resolve the student from the principal. Check course visibility, publication and self-ownership before inserting. Return `Location: /api/v1/enrollments/{enrollmentId}` with the created record. If any enrollment already exists for an otherwise eligible pair, return HTTP 409 `DUPLICATE_ENROLLMENT`. For a cancelled record, the client must explicitly use ENR-API05.

### ENR-API02 — My enrollment history

Return the caller's ACTIVE, COMPLETED and CANCELLED records by default, including records for archived courses. Exclude draft courses from student results. A cancelled record's course ID, code and title are historical metadata only. No protected materials are included.

### ENR-API03 — Enrollment details

Load the requested record within the caller's authorized scope. A student may inspect their own history under the same visibility rules as ENR-API02. An instructor must own the referenced course. An administrator may inspect any record. Return HTTP 404 for an absent or out-of-scope record.

### ENR-API04 — Cancel

Check ownership before checking state. Require ACTIVE and PUBLISHED. Return the same record with status CANCELLED. Repeated cancellation returns HTTP 409 `INVALID_RESOURCE_STATE`. Protected student access ends on commit. Preserve all previous academic work.

### ENR-API05 — Reactivate

Check ownership, course state and the self-enrollment restriction. Require CANCELLED and PUBLISHED. Return the original record with status ACTIVE. Repeated reactivation returns HTTP 409 `INVALID_RESOURCE_STATE`. Do not reset progress or issue a second enrollment ID.

### ENR-API06 — Course roster

An instructor must own the path course. An administrator may view any course roster, including archived courses. Return all statuses by default. A visible course with no enrollments returns an empty page. A missing course or another instructor's private roster returns HTTP 404.

### ENR-API07 — Administrative listing

Return a paginated, read-only view across courses and students. Combine filters with logical AND. A valid filter with no matching records returns an empty page. Administrator authority does not permit enrolling, cancelling or reactivating on another student's behalf.

### ENR-API08 — My enrollment for a course

Look up the authenticated student and path course together. Return any existing status under the same history visibility rules as ENR-API02. Return HTTP 404 for no record, a missing course or a concealed course. A missing record alone does not establish eligibility to enroll. This route never creates a record.

## 5. Authorization and disclosure

[SecurityConfig](../../Backend/src/main/java/com/learnspace/lms/config/SecurityConfig.java) matches `/enrollments/my` before `/enrollments/{enrollmentId}` and distinguishes the singular student lookup from the plural roster. Unmatched requests are denied by default. [EnrollmentController](../../Backend/src/main/java/com/learnspace/lms/controller/EnrollmentController.java) applies method security and validates requests. [EnrollmentAccessService](../../Backend/src/main/java/com/learnspace/lms/service/EnrollmentAccessService.java) checks roles, ownership and course visibility against the current database-backed principal.

| Capability | STUDENT | INSTRUCTOR | ADMIN |
|---|---|---|---|
| Enroll, cancel or reactivate | Own eligible record | No | No |
| My history and course lookup | Own records | No | No |
| Enrollment detail | Own records | Owned courses | All |
| Course roster | No | Owned courses | All |
| Administrative listing | No | No | All |

Each column describes one explicit role. Multiple roles combine for authorized reads. The self-ownership restriction still applies to writes. A role that cannot use the endpoint receives HTTP 403. An allowed role requesting a record outside its scope receives HTTP 404. Check visibility before returning a lifecycle conflict.

For example, an archived course hidden from the student returns HTTP 404 on an enrollment attempt. An eligible existing student who can see that archived course receives HTTP 409 for a prohibited mutation. A cancelled student's own historical record remains readable without granting archived course access.

## 6. Listing parameters

All lists use zero-based pagination. Authorization and filters apply before totals are computed. Empty and out-of-range pages have an empty `content` array. [EnrollmentListQuery](../../Backend/src/main/java/com/learnspace/lms/controller/EnrollmentListQuery.java) restricts filters by route. [EnrollmentQueryPolicy](../../Backend/src/main/java/com/learnspace/lms/service/EnrollmentQueryPolicy.java) validates pagination, status, search and sorting.

| Parameter | Default | Validation |
|---|---|---|
| page | 0 | Non-negative integer. The product of page and size cannot exceed 2,147,483,647. |
| size | 20 | Integer from 1 to 100 |
| sortBy | enrolledAt | One of id, enrolledAt, completedAt, status, courseCode, courseTitle |
| sortDirection | desc | Lowercase asc or desc |

| Route | Additional filters |
|---|---|
| ENR-API02 | status, search |
| ENR-API06 | status |
| ENR-API07 | status, search, studentId, courseId, instructorId |

- `status` accepts exactly ACTIVE, COMPLETED or CANCELLED. The separate Phase 8 course listing keeps its `enrollmentStatus` parameter and excludes CANCELLED.
- `search` is a case-insensitive literal substring of the course title. Trim surrounding whitespace, ignore blank text and reject U+0000. Treat SQL wildcard characters literally.
- Apply the identifier rules to administrative ID filters. Never use a filter to establish the caller's identity.
- Map sort names to fixed properties. Map courseCode and courseTitle to the related course. Put null completion dates last in either direction. Append enrollment ID in the requested direction unless sorting by ID already.
- Reject unknown, repeated, malformed or unsupported parameters with HTTP 400. Never forward arbitrary property paths to the persistence layer.

## 7. Response schemas and examples

### EnrollmentResponse

| Field | Type | Meaning |
|---|---|---|
| id | Positive 64-bit integer | Enrollment ID |
| courseId | Positive 64-bit integer | Course ID |
| courseCode | String | Course code |
| courseTitle | String | Course title |
| status | EnrollmentStatus | ACTIVE, COMPLETED or CANCELLED |
| enrolledAt | UTC instant | Original enrollment time |
| completedAt | UTC instant or null | Non-null only for COMPLETED |
| student | StudentSummaryResponse, conditional | Included only for authorized oversight reads |

`EnrollmentSummaryResponse` uses the same basic fields. Include `student` on roster and administrator listings and on ENR-API03 when an administrator or owning instructor reads another person's record. Omit it on self-service responses. `StudentSummaryResponse` contains only `id`, `firstName` and `lastName`. Never return email, credentials, roles, grades, lesson content, entity internals or raw database errors.

### Successful self-enrollment

```http
POST /api/v1/courses/101/enroll HTTP/1.1
Authorization: Bearer <access_token>
Accept: application/json
```

```http
HTTP/1.1 201 Created
Location: /api/v1/enrollments/501
Cache-Control: no-store
Content-Type: application/json
```

```json
{
  "id": 501,
  "courseId": 101,
  "courseCode": "SE101",
  "courseTitle": "Software Engineering",
  "status": "ACTIVE",
  "enrolledAt": "2026-12-21T10:00:00Z",
  "completedAt": null
}
```

### Course roster

`GET /api/v1/courses/101/enrollments?status=ACTIVE&page=0&size=20` returns HTTP 200 with the existing [PageResponse](../../Backend/src/main/java/com/learnspace/lms/dto/common/PageResponse.java) structure.

```json
{
  "content": [
    {
      "id": 501,
      "courseId": 101,
      "courseCode": "SE101",
      "courseTitle": "Software Engineering",
      "status": "ACTIVE",
      "enrolledAt": "2026-12-21T10:00:00Z",
      "completedAt": null,
      "student": { "id": 72, "firstName": "Alex", "lastName": "Silva" }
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

Enrollment errors use the shared `ApiErrorResponse` and `FieldValidationError` structures. `DUPLICATE_ENROLLMENT` identifies a duplicate creation attempt. Invalid transitions use the existing `INVALID_RESOURCE_STATE` code.

| HTTP | Code | Condition |
|---|---|---|
| 400 | INVALID_REQUEST | Non-empty request body |
| 400 | VALIDATION_ERROR | Invalid identifier, query parameter, filter, sorting or offset |
| 401 | UNAUTHORIZED | Missing, invalid or expired authentication |
| 403 | ACCESS_DENIED | Missing endpoint role or instructor attempting self-enrollment in a visible owned course |
| 404 | RESOURCE_NOT_FOUND | Missing or concealed resource |
| 405 | METHOD_NOT_ALLOWED | Unsupported method when MVC resolves the route |
| 409 | DUPLICATE_ENROLLMENT | Existing student-course pair on creation |
| 409 | INVALID_RESOURCE_STATE | Visible ineligible course or invalid enrollment transition |
| 500 | INTERNAL_SERVER_ERROR | Unexpected failure |

Security filters may reject a request before MVC resolves its method or validates input. Use public field names for validation errors. Do not include rejected values, SQL or private record details.

```json
{
  "timestamp": "2026-12-21T10:01:00Z",
  "status": 409,
  "error": "Conflict",
  "code": "DUPLICATE_ENROLLMENT",
  "message": "An enrollment already exists for this course",
  "path": "/api/v1/courses/101/enroll",
  "fieldErrors": []
}
```

## 9. Transactions and academic integrity

[EnrollmentService](../../Backend/src/main/java/com/learnspace/lms/service/EnrollmentService.java) uses read-only transactions for queries and a write transaction for each enrollment, cancellation or reactivation. The service derives the student ID from the authenticated principal.

1. For cancellation and reactivation, a student-scoped query resolves only the parent course ID. A missing match returns HTTP 404. This avoids loading enrollment state before acquiring the locks.
2. Every writer calls `CourseRepository.lockForEnrollment` first. This locks the same course row as course archival. A writer that waits for archival must evaluate the archived state before proceeding.
3. Creation checks visibility, publication and self-ownership before checking for an existing pair. The [V3 unique constraint](../../Backend/src/main/resources/db/migration/V3__create_enrollment_tables.sql) protects against duplicate inserts. The service translates a persistence failure to `DUPLICATE_ENROLLMENT` only when the SQLSTATE is `23505` and the constraint is `uk_enrollments_student_course`. Other integrity failures propagate.
4. Cancellation and reactivation call `EnrollmentRepository.lockForStudent` after locking the course. The service verifies the enrollment, student and course IDs under lock, then checks the transition and updates the existing row.
5. Writes flush before the response is mapped. Locks remain held through transaction completion. Failed writes roll back.

The [V11 integrity checks](../../Backend/src/main/resources/db/migration/V11__enforce_enrollment_integrity.sql) coordinate progress and submission writes with enrollment changes through a shared enrollment lock. Cancellation preserves progress, submissions and grades. Reactivation restores eligible access using the original enrollment ID and timestamp.

## 10. Local verification

The full backend Maven regression passed on 2026-12-22 against the dedicated PostgreSQL database `learnspace_lms_test`. The run used the existing schema with Hibernate validation, Flyway disabled and SQL initialization disabled. No migrations ran.

| Scope | Passed | Failed | Errors | Skipped |
|---|---:|---:|---:|---:|
| Full backend regression | 1,638 | 0 | 0 | 0 |
| Enrollment API integration tests | 20 | 0 | 0 | 0 |
| Enrollment controller tests | 35 | 0 | 0 | 0 |
| Enrollment service tests | 15 | 0 | 0 | 0 |
| Enrollment access and query policy tests | 36 | 0 | 0 | 0 |
| Enrollment response and mapper tests | 12 | 0 | 0 | 0 |
| Enrollment management repository and lock integration tests | 12 | 0 | 0 | 0 |

The enrollment rows are selected subsets of the full regression total. These results describe the local run only. No CI result is reported for this phase.

- [EnrollmentApiIntegrationTest](../../Backend/src/test/java/com/learnspace/lms/controller/EnrollmentApiIntegrationTest.java) exercises all eight routes, signed-token authorization, record concealment, lifecycle transitions, protected lesson access and preservation of academic work. Concurrent requests cover duplicate creation, enrollment against archival and reactivation against archival.
- The API tests also verify cross-origin access to `Location`, exact timestamp consistency and a concurrent lesson-progress insert. PostgreSQL blocks the insert while cancellation holds the enrollment lock. If cancellation commits, the active-enrollment constraint rejects the insert and no progress row remains. If cancellation rolls back, the enrollment remains ACTIVE and the insert succeeds.
- [EnrollmentLockIntegrationTest](../../Backend/src/test/java/com/learnspace/lms/repository/EnrollmentLockIntegrationTest.java) checks transaction requirements, competing course and enrollment locks, blocking of shared activity reads and rollback. The concurrent write test covers lesson progress. Assignment submissions have separate preservation coverage.
- [EnrollmentControllerTest](../../Backend/src/test/java/com/learnspace/lms/controller/EnrollmentControllerTest.java) checks route permissions, request bodies, identifier and filter validation, creation headers and duplicate responses. [EnrollmentServiceTest](../../Backend/src/test/java/com/learnspace/lms/service/EnrollmentServiceTest.java) checks lock ordering and constraint-specific exception translation.

## 11. Scope boundaries

The API exposes no completion, deletion, reassignment or third-party enrollment endpoint. Completion criteria remain a Learning Progress decision. The current schema retains the original enrollment time and optional completion time without a separate cancellation or reactivation audit trail.
