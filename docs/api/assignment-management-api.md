# LearnSpace LMS — Assignment Management API

| Property | Value |
|---|---|
| Phase | 11.13 |
| API version | v1 |
| Document version | 1.0.1 |
| Date | 2026-12-23 |
| Status | All ten routes implemented and verified locally. |

## 1. Scope

Instructors manage assignment briefs, deadlines, maximum marks and publication in courses they own. Students read published assignments and track deadlines across eligible courses. Administrators have read-only oversight.

The API implements the assignment scope of [FR-08](../database/requirements.md) using the existing [Assignment entity](../../Backend/src/main/java/com/learnspace/lms/entity/Assignment.java) and [assessment schema](../../Backend/src/main/resources/db/migration/V5__create_assessment_tables.sql). The implementation uses the existing schema through V12 without a new migration. It follows [Course Management](course-management-api.md) and [Enrollment Management](enrollment-management-api.md).

Submission creation, resubmission, late-work exceptions, grading, feedback, notifications and course completion are outside this contract. An assignment deadline describes availability. It does not indicate whether a particular student has submitted work. A browser-local completion flag grants no academic credit.

## 2. Endpoints

All paths are relative to the API host. Lists return the standard page envelope defined in section 7. A dash indicates an empty response body.

| ID | Method | Path | Required authority | Success |
|---|---|---|---|---|
| ASM-01 | POST | /api/v1/courses/{courseId}/assignments | Owning INSTRUCTOR | 201 AssignmentResponse |
| ASM-02 | GET | /api/v1/courses/{courseId}/assignments | Eligible STUDENT, owning INSTRUCTOR or ADMIN | 200 Page of AssignmentSummaryResponse |
| ASM-03 | GET | /api/v1/courses/{courseId}/assignments/{assignmentId} | Eligible STUDENT, owning INSTRUCTOR or ADMIN | 200 AssignmentResponse |
| ASM-04 | PATCH | /api/v1/courses/{courseId}/assignments/{assignmentId} | Owning INSTRUCTOR | 200 AssignmentResponse |
| ASM-05 | DELETE | /api/v1/courses/{courseId}/assignments/{assignmentId} | Owning INSTRUCTOR | 204 — |
| ASM-06 | POST | /api/v1/courses/{courseId}/assignments/{assignmentId}/publish | Owning INSTRUCTOR | 200 AssignmentResponse |
| ASM-07 | POST | /api/v1/courses/{courseId}/assignments/{assignmentId}/unpublish | Owning INSTRUCTOR | 200 AssignmentResponse |
| ASM-08 | GET | /api/v1/assignments/my | STUDENT | 200 Page of AssignmentSummaryResponse |
| ASM-09 | GET | /api/v1/assignments/upcoming | STUDENT | 200 Page of AssignmentSummaryResponse |
| ASM-10 | GET | /api/v1/admin/assignments | ADMIN | 200 Page of AssignmentSummaryResponse |

### Operation details

- **ASM-01** creates an unpublished assignment in an owned DRAFT or PUBLISHED course. The response includes the new detail URI in `Location`. Allowed browser origins can read this header.
- **ASM-02** lists visible assignments for the path course. Owners and administrators can see drafts. A visible course with no matching assignments returns an empty page.
- **ASM-03** uses both path IDs. A missing assignment, wrong parent or concealed record returns the same 404.
- **ASM-04** validates the complete patch before applying any changes and returns the updated detail.
- **ASM-05** permanently deletes only an unpublished, dependency-free assignment. A later request for the deleted record returns 404.
- **ASM-06** publishes a draft only in a PUBLISHED course with a future deadline. Repeated publication returns 409.
- **ASM-07** returns an OPEN or CLOSED assignment to DRAFT if there are no submissions. Repeated unpublication returns 409.
- **ASM-08** lists the caller's published assignments across eligible courses, including closed assignments and eligible archived history.
- **ASM-09** lists only OPEN assignments in PUBLISHED courses with the caller's ACTIVE enrollment. The default horizon is all future deadlines. Already-submitted work is included because this is a deadline listing. It is unsuitable for counting pending submissions.
- **ASM-10** lists assignments across all courses and publication states, including archived courses. Apply administrative filters together.

## 3. Authorization and disclosure

Send `Authorization: Bearer <access_token>` with every request. The backend loads current roles from the database. [SecurityConfig](../../Backend/src/main/java/com/learnspace/lms/config/SecurityConfig.java) restricts each HTTP method and path and denies unmatched routes. [AssignmentController](../../Backend/src/main/java/com/learnspace/lms/controller/AssignmentController.java) applies method security. [AssignmentAccessService](../../Backend/src/main/java/com/learnspace/lms/service/AssignmentAccessService.java) checks ownership, enrollment and resource scope inside the service transaction.

| Capability | STUDENT | INSTRUCTOR | ADMIN |
|---|---|---|---|
| Course assignment list and detail | Eligible published assignments | All in owned courses | All courses |
| Create, edit, delete, publish, unpublish | No | Owned courses subject to section 4 | No |
| Personal and upcoming lists | Own enrollments | No | No |
| Administrative listing | No | No | Yes |

- Student course reads require ACTIVE or COMPLETED enrollment in a PUBLISHED or ARCHIVED course. DRAFT courses, unpublished assignments and missing or CANCELLED enrollments are concealed. Public course metadata alone never grants assignment access.
- Cancellation hides assignments without deleting work. Reactivation restores eligible access. COMPLETED enrollments and ARCHIVED courses remain read-only for students.
- Roles combine for authorized reads. ASM-08 and ASM-09 always use the caller's student scope, even for administrators or instructors with STUDENT. Administrative authority alone never permits mutation.
- Missing required authority returns 403. An allowed role outside the requested scope receives 404. Check course ownership, assignment parentage and visibility before returning lifecycle or dependency errors. Filters never widen scope or reveal hidden totals.
- Return `Cache-Control: no-store` on success and error responses. Never include student identities, submissions, grades, credentials or internal entity relationships.

## 4. Lifecycle, deadlines and academic integrity

### Derived assignment state

[AssignmentService](../../Backend/src/main/java/com/learnspace/lms/service/AssignmentService.java) reads the injected UTC clock once per operation that needs time and truncates the instant to PostgreSQL microsecond precision. Filtering, counts and response mapping use that same instant. Writes evaluate time after acquiring the required locks.

| status | Condition |
|---|---|
| DRAFT | `published = false`, regardless of deadline |
| OPEN | `published = true` and `now < dueAt` |
| CLOSED | `published = true` and `now >= dueAt` |

At the exact deadline the assignment is CLOSED. A draft can expire while unpublished. It needs a new future deadline before publication. An extension beyond the current time reopens a published CLOSED assignment. No scheduled status update is needed.

Course status is independent. A published assignment in an archived course can still have a future deadline and an OPEN time state. Archival prevents edits, excludes it from ASM-09 and does not grant submission eligibility.

### Mutation rules

| Operation | No submissions | One or more submissions |
|---|---|---|
| Change title, description or instructions | Allowed | Prohibited |
| Change maximum marks | Allowed within range | Prohibited, even if ungraded |
| Extend deadline | Allowed | Allowed |
| Shorten deadline | Allowed only to a future instant | Prohibited |
| Unpublish | Published assignments only | Prohibited |
| Delete | Draft assignments only | Prohibited |
| Reassign course or instructor | Prohibited | Prohibited |

- All writes require an owning instructor and a non-archived course. A course in DRAFT permits assignment preparation. Publishing requires a PUBLISHED course.
- Creation and every supplied replacement deadline require `dueAt > now`. An omitted deadline is unchanged, including on an expired draft. Updating a brief alone never reopens a closed assignment.
- After the first submission, ASM-04 accepts only a deadline strictly later than both the existing deadline and the evaluation instant. Reject requests containing protected fields even when their values match existing values. A mixed patch fails atomically.
- Count all submissions, including work from students whose enrollment was later cancelled. Preserve submissions, grades, timestamps and ownership. Never cascade-delete student work or recalculate marks on an extension.
- Return `INVALID_RESOURCE_STATE` for archived writes, invalid publication transitions, publication of an expired draft or deletion of a published assignment. Return `RESOURCE_CONFLICT` for protected dependencies. Check lifecycle before dependency restrictions.

## 5. Request contract

### Common validation

- Accept positive ASCII decimal path and filter IDs from 1 through 9,223,372,036,854,775,807. Reject signs, fractions, whitespace, overflow and non-digits.
- Only ASM-01 and ASM-04 accept bodies. Require one UTF-8 JSON object with `Content-Type: application/json`. Reject missing bodies, malformed JSON, trailing values, duplicate keys, unknown fields, type coercion and decoded U+0000 characters.
- All other requests are bodyless. Reject any nonempty body, including whitespace and `{}`. Only the four listing routes accept query parameters.
- Never accept `id`, `courseId`, `instructorId`, `published`, `status`, `createdAt` or `updatedAt` in a write body. Derive course and ownership from the authorized path. Publication changes only through ASM-06 and ASM-07.

### CreateAssignmentRequest and UpdateAssignmentRequest

| Field | JSON type | Create | PATCH | Validation |
|---|---|---|---|---|
| title | string | Required | Optional, non-null | Strip surrounding whitespace, then require 1–255 UTF-16 code units and no remaining ISO control characters |
| description | string or null | Optional | Optional, null clears | Plain text, preserve line breaks |
| instructions | string or null | Optional | Optional, null clears | Plain text, preserve line breaks |
| dueAt | string | Required | Optional, non-null | Future UTC instant with a trailing Z and up to six fractional digits |
| maxMarks | number | Required | Optional, non-null | 0.01 through 99999.99 inclusive |

Creation, PATCH and the entity share the same [title rules](../../Backend/src/main/java/com/learnspace/lms/entity/AssignmentTitle.java). An invalid title such as `"\u0001"` returns HTTP 400 `VALIDATION_ERROR` on `title` before persistence. The JSON parser rejects decoded U+0000 earlier with `INVALID_REQUEST`.

Omitted optional text fields default to null on creation. PATCH distinguishes omitted fields from explicit nulls. Require at least one recognized field. Treat text as plain text when rendering. No HTML execution or file upload is part of this API.

[AssignmentRequestParser](../../Backend/src/main/java/com/learnspace/lms/validation/json/AssignmentRequestParser.java) reads the original numeric token before conversion to `BigDecimal`. Integers and ordinary decimals with at most two fractional digits are accepted without rounding. Quoted numbers and non-finite values produce `INVALID_REQUEST`. Exponents and excess fractional digits, including trailing zeros such as `1.000`, produce `VALIDATION_ERROR`. Responses use UTC ISO 8601 timestamps.

### Example creation

```http
POST /api/v1/courses/101/assignments HTTP/1.1
Authorization: Bearer <access_token>
Content-Type: application/json
Accept: application/json

{
  "title": "Requirements analysis",
  "description": "Identify the system requirements.",
  "instructions": "Include three acceptance criteria.",
  "dueAt": "2027-02-15T17:00:00Z",
  "maxMarks": 25.00
}
```

### Example deadline extension

```http
PATCH /api/v1/courses/101/assignments/501 HTTP/1.1
Authorization: Bearer <access_token>
Content-Type: application/json

{
  "dueAt": "2027-02-22T17:00:00Z"
}
```

## 6. Listing parameters

All lists use zero-based pagination. Only the parameters listed for a route are accepted, in addition to the common parameters. Reject repeated keys even when their values match. Reject unknown keys, invalid values and unsupported sort fields with HTTP 400 `VALIDATION_ERROR`.

| Common parameter | Default | Rules |
|---|---|---|
| page | 0 | Unsigned decimal integer, page × size ≤ 2,147,483,647 |
| size | 20 | Unsigned decimal integer from 1 through 100 |
| sortBy | dueAt | id, title, dueAt, maxMarks, createdAt or updatedAt |
| sortDirection | asc | Lowercase asc or desc |
| search | Omitted | Case-insensitive literal title substring. Trim surrounding whitespace, ignore blank text, reject U+0000 |
| dueFrom | Omitted | Inclusive UTC lower bound on dueAt |
| dueTo | Omitted | Exclusive UTC upper bound on dueAt |

| Route | Additional parameters |
|---|---|
| ASM-02 | status |
| ASM-08 | status, courseId |
| ASM-09 | courseId |
| ASM-10 | status, courseId, instructorId |

- Accept exact uppercase `DRAFT`, `OPEN` or `CLOSED` for status. ASM-08 accepts only OPEN and CLOSED. For ASM-02 a student-only DRAFT filter returns an empty page within an eligible course. ASM-09 always enforces OPEN and rejects a supplied status.
- Use the same UTC syntax as dueAt for date filters. Past bounds are valid. When both are supplied require `dueFrom < dueTo`. ASM-09 intersects the requested range with `dueAt > now`.
- Apply filters with logical AND, treating search characters such as `%` and `_` literally. Scope results before counting and paging. Cross-course filters with no authorized matches return an empty page.
- Map sort keys to fixed properties. Use numeric ordering for marks and chronological ordering for timestamps. Append assignment ID in the same direction unless already sorting by ID.
- Out-of-range pages return HTTP 200 with empty content and the correct filtered totals.

## 7. Responses

### AssignmentResponse

ASM-01, ASM-03, ASM-04, ASM-06 and ASM-07 return the complete detail shape shown below. The following example assumes creation on 2027-01-12. Return nullable fields explicitly. The server sets both timestamps on creation, preserves createdAt and refreshes updatedAt on changes.

```http
HTTP/1.1 201 Created
Location: /api/v1/courses/101/assignments/501
Cache-Control: no-store
Content-Type: application/json
```

```json
{
  "id": 501,
  "courseId": 101,
  "courseCode": "SE101",
  "courseTitle": "Software Engineering",
  "title": "Requirements analysis",
  "description": "Identify the system requirements.",
  "instructions": "Include three acceptance criteria.",
  "dueAt": "2027-02-15T17:00:00Z",
  "maxMarks": 25.00,
  "published": false,
  "status": "DRAFT",
  "createdAt": "2027-01-12T09:00:00Z",
  "updatedAt": "2027-01-12T09:00:00Z"
}
```

### AssignmentSummaryResponse

Each list uses the existing [PageResponse](../../Backend/src/main/java/com/learnspace/lms/dto/common/PageResponse.java) envelope. Each item omits description and instructions. Use ASM-03 for the full brief. IDs are positive 64-bit integers, maxMarks is a decimal JSON number, published is a boolean and status is the derived state from section 4.

Example after publication and extension, evaluated on 2027-02-01 for `GET /api/v1/assignments/upcoming?courseId=101&size=20`.

```json
{
  "content": [
    {
      "id": 501,
      "courseId": 101,
      "courseCode": "SE101",
      "courseTitle": "Software Engineering",
      "title": "Requirements analysis",
      "dueAt": "2027-02-22T17:00:00Z",
      "maxMarks": 25.00,
      "published": true,
      "status": "OPEN",
      "createdAt": "2027-01-12T09:00:00Z",
      "updatedAt": "2027-01-30T12:00:00Z"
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

The API error envelope includes a timestamp, status, error, code, message, path and field errors. Validation errors use public field names and omit rejected values. Security filters can reject a request before MVC resolves the method. For example, an authenticated `PUT` to an assignment detail path returns 403.

| HTTP | Code | Condition |
|---|---|---|
| 400 | INVALID_REQUEST | Malformed or forbidden body, duplicate or unknown JSON property, wrong JSON type |
| 400 | VALIDATION_ERROR | Invalid ID, query parameter, field value, missing required field, empty PATCH or invalid deadline |
| 401 | UNAUTHORIZED | Missing, invalid or expired authentication |
| 403 | ACCESS_DENIED | Required role missing |
| 404 | RESOURCE_NOT_FOUND | Missing, concealed or mismatched resource |
| 405 | METHOD_NOT_ALLOWED | Unsupported method when MVC resolves the route |
| 409 | INVALID_RESOURCE_STATE | Invalid lifecycle transition or archived mutation |
| 409 | RESOURCE_CONFLICT | Existing submissions or grades prevent the operation |
| 415 | UNSUPPORTED_MEDIA_TYPE | Missing or unsupported media type for a JSON write |
| 500 | INTERNAL_SERVER_ERROR | Unexpected server or persistence failure |

```json
{
  "timestamp": "2027-01-12T09:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "code": "VALIDATION_ERROR",
  "message": "Request validation failed",
  "path": "/api/v1/courses/101/assignments",
  "fieldErrors": [
    { "field": "maxMarks", "message": "Maximum marks must be between 0.01 and 99999.99 with at most two decimal places" }
  ]
}
```

## 9. Transactions and persistence

### Reads

Read-only transactions use `REPEATABLE_READ` so the access checks, page content and totals share a database snapshot. [AssignmentQueryPolicy](../../Backend/src/main/java/com/learnspace/lms/service/AssignmentQueryPolicy.java) validates the listing parameters. [AssignmentRepository](../../Backend/src/main/java/com/learnspace/lms/repository/AssignmentRepository.java) applies visibility and filters before pagination. The upcoming query uses a strict `dueAt > now` comparison.

### Writes

Each mutation runs in a `READ_COMMITTED` transaction.

1. The service resolves the instructor and acquires `FOR UPDATE` locks in order, first on the owned course, then on `grade_validation_guard` row 1, then on the existing assignment by both course ID and assignment ID. Creation takes the first two locks. The service samples the UTC clock only after the last required lock returns. A missing or mismatched record returns 404 before any lifecycle conflict is disclosed.
2. [AssignmentLifecyclePolicy](../../Backend/src/main/java/com/learnspace/lms/service/AssignmentLifecyclePolicy.java) checks the requested transition and deadline. For protected changes, unpublication and deletion, [SubmissionRepository](../../Backend/src/main/java/com/learnspace/lms/repository/SubmissionRepository.java) checks for any submission, regardless of grading or enrollment status. A deadline-only extension that satisfies section 4 is allowed even when submissions exist.
3. The explicit lock leaves the guard revision unchanged. The [V9 statement triggers](../../Backend/src/main/resources/db/migration/V9__enforce_grade_validation.sql) advance it on assignment, submission and grade writes. Taking the guard before the assignment lets an in-flight submission finish its foreign-key checks. Writers needing multiple locks must follow the same relative order, taking submission locks after assignment locks. The existing [V10 finite marks checks](../../Backend/src/main/resources/db/migration/V10__enforce_finite_marks.sql), [V11 enrollment integrity](../../Backend/src/main/resources/db/migration/V11__enforce_enrollment_integrity.sql) and [V12 academic identity protection](../../Backend/src/main/resources/db/migration/V12__protect_academic_record_identity.sql) remain in force.
4. The service flushes changes before mapping the response or returning 204. Locks remain held until transaction completion. Failed mutations roll back. On deletion, only SQLSTATE `23503` for `fk_submissions_assignment` or `fk_submissions_assignment_course` maps to `RESOURCE_CONFLICT`. Unexpected integrity failures return a generic 500.

## 10. Verified regression results

The Phase 11.13 local backend regression completed on 2026-12-23 against PostgreSQL database `learnspace_lms_test`. **All 2,044 tests passed across 94 test classes**, with zero failures, errors or skipped tests. The following 200 assignment tests are included in that total.

| Assignment coverage | Tests passed |
|---|---:|
| Request validation, response mapping and exception handling | 20 |
| Access, query and lifecycle policies | 64 |
| Transactional service | 18 |
| [Controller and endpoint security](../../Backend/src/test/java/com/learnspace/lms/controller/AssignmentControllerTest.java) | 53 |
| [Repository queries](../../Backend/src/test/java/com/learnspace/lms/repository/AssignmentManagementRepositoryIntegrationTest.java) | 8 |
| [Repository locking and rollback](../../Backend/src/test/java/com/learnspace/lms/repository/AssignmentLockIntegrationTest.java) | 4 |
| [API integration](../../Backend/src/test/java/com/learnspace/lms/controller/AssignmentApiIntegrationTest.java) | 33 |
| **Assignment total** | **200** |

The API integration tests exercise all ten routes, including missing, invalid and expired tokens, database role changes, combined roles, draft concealment and historical access. A fixed clock verifies the deadline boundary and reopening. Tests also check stable pagination, literal search, rejection of mixed patches and preservation of graded and ungraded work after cancellation.

Four contention cases verify that a competing request waits for the course lock. After the first transaction commits, an independent edit preserves both changes, archival prevents publication, and a newly committed submission blocks both a marks change and deletion.

Four more cases confirm that the HTTP writer waits on the V9 guard. Advancing the test clock during that wait causes creation and deadline replacement to return 400 and publication to return 409. In the fourth case the guard owner inserts a submission and commits, then the waiting marks edit returns 409. A repository test verifies rollback releases the guard. Title tests cover consistent normalization and rejection of control characters on both creation and PATCH.

Flyway and SQL initialization were disabled. Hibernate validated the existing schema. The migration history contained the same 12 successful records before and after the run. The regression used a temporary process-only JWT signing key.
