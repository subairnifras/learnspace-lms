# LearnSpace LMS — Course Management API Contract

## 1. Document Information

| Property | Value |
|---|---|
| Project | LearnSpace LMS |
| Module | Course Management |
| Phase | Phase 8 |
| API Version | v1 |
| Document Version | 1.1.1 |
| Status | Implemented locally — 22 endpoints, full backend regression passed |
| Backend | Spring Boot 4.2.0 |
| Java | Java 21 |
| Database | PostgreSQL 18.6 |
| Authentication | JWT Bearer Token |
| Data Format | JSON |
| Last Updated | 2026-12-21 |

## 2. Purpose

This document defines the REST API contract for managing courses,
modules and lessons within LearnSpace LMS.

The API supports:

- Course creation and management.
- Module creation and organization.
- Lesson creation and publication.
- Course publication and archival.
- Role-based authorization.
- Instructor ownership verification.
- Student enrollment-based access.
- Pagination, filtering and sorting.
- Input validation.
- Academic record protection.

## 3. API Conventions

### 3.1 Base Path

```text
/api/v1
```

### 3.2 Local Development URL

```text
http://localhost:8080/api/v1
```

### 3.3 Request Headers

```http
Authorization: Bearer <access_token>
Content-Type: application/json
Accept: application/json
```

Send one UTF-8 JSON object with `Content-Type: application/json` for
creation and PATCH requests. An unsupported or missing media type on
these routes returns HTTP 415. Omit the body for DELETE, publish,
unpublish and archive requests. A non-empty body on those operations
returns HTTP 400.

### 3.4 Authentication

All course management endpoints require valid JWT authentication.

Authentication must use the existing database-backed security principal.

Client-supplied user identifiers must not determine caller identity.

### 3.5 Supported Roles

- ADMIN
- INSTRUCTOR
- STUDENT

Permissions are determined by explicitly assigned roles.

An administrator does not automatically inherit instructor permissions.

### 3.6 Resource Identifiers

Resource identifiers must be positive 64-bit integers.

Invalid identifiers must be rejected with HTTP 400 when the request
reaches endpoint validation.

### 3.7 Date and Time

Date and time values must use ISO 8601 UTC representation.

Example:

```json
"2026-12-19T12:00:00Z"
```

## 4. Approved Business Rules

| ID | Business Rule |
|---|---|
| BR01 | Only instructors can create courses. |
| BR02 | Only the owning instructor can modify a course. |
| BR03 | Administrators have course visibility and oversight permissions. |
| BR04 | Ordinary course updates cannot change the instructor. |
| BR05 | Newly created courses have DRAFT status. |
| BR06 | Publishing a course requires at least one published lesson. |
| BR07 | Course lifecycle follows DRAFT → PUBLISHED → ARCHIVED. |
| BR08 | Archived course restoration is not initially supported. |
| BR09 | Physical course deletion is restricted to eligible draft courses. |
| BR10 | Archived courses cannot be modified through ordinary operations. |
| BR11 | Published course catalogs are available to authenticated users with supported roles. |
| BR12 | Protected student learning resources require eligible enrollment. |
| BR13 | ACTIVE enrollments permit eligible learning access. |
| BR14 | COMPLETED enrollments permit eligible learning access. |
| BR15 | CANCELLED enrollments do not permit protected learning access. |
| BR16 | Archived published learning materials remain read-only for eligible existing students. |
| BR17 | Students cannot access unpublished lessons. |
| BR18 | Modules cannot be reassigned between courses. |
| BR19 | Unauthorized private resources must be concealed using HTTP 404 where appropriate. |
| BR20 | Existing academic records must be protected. |
| BR21 | New enrollments into archived courses are prohibited. |
| BR22 | Caller identity must originate from the authenticated security principal. |

## 5. Course Lifecycle

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> PUBLISHED
    PUBLISHED --> ARCHIVED
```

### 5.1 DRAFT

- Default status for newly created courses.
- Editable by the owning instructor.
- Excluded from the published course catalog.
- Eligible for physical deletion subject to dependency checks.
- Not accessible as protected student learning material.

### 5.2 PUBLISHED

- Visible in the published course catalog.
- Accessible to eligible enrolled students.
- Must contain at least one published lesson.
- Cannot be physically deleted through the ordinary course API.
- Can be archived by the owning instructor.

### 5.3 ARCHIVED

- Excluded from the published course catalog.
- Read-only for ordinary course management operations.
- Existing eligible students retain access to published learning materials.
- New enrollments are prohibited.
- Restoration is not supported in this API version.

## 6. Course Management Endpoints

Base path:

```text
/api/v1/courses
```

| ID | Method | Path | Authorization | Success |
|---|---|---|---|---|
| CRS-API01 | POST | /api/v1/courses | INSTRUCTOR | 201 |
| CRS-API02 | GET | /api/v1/courses/my | INSTRUCTOR | 200 |
| CRS-API03 | GET | /api/v1/courses/{courseId} | Conditional | 200 |
| CRS-API04 | PATCH | /api/v1/courses/{courseId} | Owning instructor | 200 |
| CRS-API05 | DELETE | /api/v1/courses/{courseId} | Owning instructor | 204 |
| CRS-API06 | POST | /api/v1/courses/{courseId}/publish | Owning instructor | 200 |
| CRS-API07 | POST | /api/v1/courses/{courseId}/archive | Owning instructor | 200 |
| CRS-API08 | GET | /api/v1/courses | Authenticated supported roles | 200 |
| CRS-API09 | GET | /api/v1/admin/courses | ADMIN | 200 |
| CRS-API10 | GET | /api/v1/courses/enrolled | STUDENT | 200 |

### 6.1 Create Course

```http
POST /api/v1/courses
```

Request DTO:

```text
CreateCourseRequest
```

Example request:

```json
{
  "courseCode": "SE101",
  "title": "Introduction to Software Engineering",
  "description": "Software engineering fundamentals.",
  "thumbnailUrl": "https://example.com/images/se101.jpg"
}
```

Requirements:

- Caller must have the INSTRUCTOR role.
- Instructor identity must originate from the security principal.
- Course code must be unique.
- Initial status must be DRAFT.
- Identifiers and timestamps must be generated by the backend.

Response:

```text
201 Created
CourseResponse
```

### 6.2 Retrieve Instructor Courses

```http
GET /api/v1/courses/my
```

Returns only courses owned by the authenticated instructor.

Supports pagination, title search, status filtering and sorting.

Response:

```text
200 OK
PageResponse<CourseSummaryResponse>
```

### 6.3 Retrieve Course Details

```http
GET /api/v1/courses/{courseId}
```

Access rules:

- Administrators can retrieve all courses.
- Owning instructors can retrieve their courses in all states.
- Other instructors can retrieve published catalog information.
- Students can retrieve published catalog information.
- Archived course access for students requires eligible enrollment.
- Unauthorized private resources must return HTTP 404.

Response:

```text
200 OK
CourseResponse
```

Course details do not grant automatic access to protected lesson content.

### 6.4 Update Course

```http
PATCH /api/v1/courses/{courseId}
```

Request DTO:

```text
UpdateCourseRequest
```

Example:

```json
{
  "title": "Software Engineering Fundamentals",
  "description": "Updated course description."
}
```

Only the owning instructor can update eligible courses.

Archived courses cannot be updated.

Protected fields must not be accepted.

Response:

```text
200 OK
CourseResponse
```

### 6.5 Delete Course

```http
DELETE /api/v1/courses/{courseId}
```

Requirements:

- Caller must be the owning instructor.
- Course status must be DRAFT.
- Academic records must not be deleted or corrupted.
- Any module, enrollment, assignment or study plan referencing the course blocks deletion.
- Unsafe deletion must return HTTP 409.

Response:

```text
204 No Content
```

### 6.6 Publish Course

```http
POST /api/v1/courses/{courseId}/publish
```

Requirements:

- Caller must be the owning instructor.
- Current status must be DRAFT.
- At least one published lesson must exist.
- Publication must execute transactionally.
- Invalid lifecycle transitions must return HTTP 409.

Send an empty request body.

Response:

```text
200 OK
CourseResponse
```

### 6.7 Archive Course

```http
POST /api/v1/courses/{courseId}/archive
```

Requirements:

- Caller must be the owning instructor.
- Current status must be PUBLISHED.
- Existing academic records must be preserved.
- Eligible existing students retain read-only learning access.

Send an empty request body.

Response:

```text
200 OK
CourseResponse
```

### 6.8 Published Course Catalog

```http
GET /api/v1/courses
```

Returns only PUBLISHED courses.

Supports pagination, title search and sorting.

Response:

```text
200 OK
PageResponse<CourseSummaryResponse>
```

### 6.9 Administrative Course Listing

```http
GET /api/v1/admin/courses
```

Requirements:

- Caller must have the ADMIN role.
- All course statuses may be retrieved.
- Filtering by instructor, status and title is supported.

Response:

```text
200 OK
PageResponse<CourseSummaryResponse>
```

### 6.10 Student Enrolled Courses

```http
GET /api/v1/courses/enrolled
```

Requirements:

- Caller must have the STUDENT role.
- Enrollment must belong to the authenticated student.
- Eligible enrollment statuses are ACTIVE and COMPLETED.
- Eligible course statuses are PUBLISHED and ARCHIVED.
- CANCELLED enrollments must be excluded.
- DRAFT courses must be excluded.

Response:

```text
200 OK
PageResponse<CourseSummaryResponse>
```

This endpoint does not create or modify enrollments.

## 7. Module Management Endpoints

Base path:

```text
/api/v1/courses/{courseId}/modules
```

| ID | Method | Relative Path | Authorization | Success |
|---|---|---|---|---|
| MOD-API01 | POST | Base path | Owning instructor | 201 |
| MOD-API02 | GET | Base path | Conditional read access | 200 |
| MOD-API03 | GET | /{moduleId} | Conditional read access | 200 |
| MOD-API04 | PATCH | /{moduleId} | Owning instructor | 200 |
| MOD-API05 | DELETE | /{moduleId} | Owning instructor | 204 |

### 7.1 Create Module

Request DTO:

```text
CreateModuleRequest
```

Example:

```json
{
  "title": "Introduction",
  "description": "Introduction to the course.",
  "sortOrder": 1
}
```

Response:

```text
201 Created
ModuleResponse
```

### 7.2 Retrieve Modules

Modules are returned in ascending `sortOrder`. Administrators and
owning instructors can see every module. Eligible students see only
modules with at least one published lesson. This rule also applies to
module details and nested lesson routes. A hidden module returns HTTP 404.

Response:

```text
200 OK
List<ModuleResponse>
```

### 7.3 Retrieve Module Details

The module must belong to the specified course.

Response:

```text
200 OK
ModuleResponse
```

### 7.4 Update Module

Request DTO:

```text
UpdateModuleRequest
```

Example:

```json
{
  "title": "Updated Introduction",
  "sortOrder": 2
}
```

Response:

```text
200 OK
ModuleResponse
```

### 7.5 Delete Module

Only empty modules in draft or published courses can be deleted.
Any lesson, including an unpublished lesson, blocks deletion with
HTTP 409. The operation never cascades to lessons.

Response:

```text
204 No Content
```

### 7.6 Module Business Rules

- Parent course must exist.
- Module must belong to the specified course.
- Only the owning instructor can create or modify modules.
- Module reassignment between courses is prohibited.
- Module title must be valid.
- Sort order must be positive.
- Sort order must be unique within the course.
- Archived course modules cannot be modified.
- Deletion must preserve academic records.
- Administrators have read-only oversight access.
- Eligible students have conditional read access.
- Module responses must not expose unpublished lesson content.

## 8. Lesson Management Endpoints

Base path:

```text
/api/v1/courses/{courseId}/modules/{moduleId}/lessons
```

| ID | Method | Relative Path | Authorization | Success |
|---|---|---|---|---|
| LSN-API01 | POST | Base path | Owning instructor | 201 |
| LSN-API02 | GET | Base path | Conditional read access | 200 |
| LSN-API03 | GET | /{lessonId} | Conditional read access | 200 |
| LSN-API04 | PATCH | /{lessonId} | Owning instructor | 200 |
| LSN-API05 | DELETE | /{lessonId} | Owning instructor | 204 |
| LSN-API06 | POST | /{lessonId}/publish | Owning instructor | 200 |
| LSN-API07 | POST | /{lessonId}/unpublish | Owning instructor | 200 |

### 8.1 Create Lesson

Request DTO:

```text
CreateLessonRequest
```

Example:

```json
{
  "title": "Introduction to Software Engineering",
  "content": "Software engineering principles.",
  "videoUrl": "https://example.com/videos/introduction.mp4",
  "resourceUrl": "https://example.com/resources/introduction.pdf",
  "durationMinutes": 30,
  "sortOrder": 1
}
```

New lessons must be unpublished by default.

Response:

```text
201 Created
LessonResponse
```

### 8.2 Retrieve Lessons

Lessons must be returned in ascending sortOrder.

Students must receive only published lessons.

Response:

```text
200 OK
List<LessonSummaryResponse>
```

### 8.3 Retrieve Lesson Details

The lesson must belong to both the specified module and course.

Students must have eligible enrollment and the lesson must be published.

Response:

```text
200 OK
LessonResponse
```

### 8.4 Update Lesson

Request DTO:

```text
UpdateLessonRequest
```

Example:

```json
{
  "title": "Updated Software Engineering Introduction",
  "durationMinutes": 45
}
```

Publication status cannot be changed through ordinary updates.

Response:

```text
200 OK
LessonResponse
```

### 8.5 Delete Lesson

Any lesson progress record, including incomplete progress, blocks
deletion with HTTP 409. Deleting the last published lesson of a
published course also returns HTTP 409.

Response:

```text
204 No Content
```

### 8.6 Publish Lesson

```http
POST /api/v1/courses/{courseId}/modules/{moduleId}/lessons/{lessonId}/publish
```

Only the owning instructor can publish an unpublished lesson.
Publishing a lesson in a draft course allows the instructor to meet the
course publication requirement. Repeating a publish or unpublish action
when the lesson is already in the requested state returns HTTP 409.

Archived courses cannot be modified.

Send an empty request body.

Response:

```text
200 OK
LessonResponse
```

### 8.7 Unpublish Lesson

```http
POST /api/v1/courses/{courseId}/modules/{moduleId}/lessons/{lessonId}/unpublish
```

Requirements:

- Caller must be the owning instructor.
- Course must not be archived.
- Academic records must be preserved.
- A published course must retain at least one published lesson.
- Unpublishing the final published lesson of a published course
  must return HTTP 409.

Send an empty request body.

Response:

```text
200 OK
LessonResponse
```

### 8.8 Lesson Business Rules

- Parent course and module must exist.
- Module must belong to the specified course.
- Lesson must belong to the specified module and course.
- Only the owning instructor can create or modify lessons.
- Ordinary lesson reassignment is prohibited.
- Lesson title must be valid.
- Sort order must be positive.
- Sort order must be unique within the module.
- Duration must be non-negative.
- New lessons must be unpublished.
- Students cannot access unpublished lessons.
- Archived course lessons cannot be modified.
- Deletion must preserve academic records.
- Lesson ordering must be deterministic.
- Student access requires eligible enrollment.
- Publication changes must preserve course lifecycle requirements.

## 9. Request DTO Contract

### 9.1 CreateCourseRequest

| Field | Type | Required | Validation |
|---|---|---|---|
| courseCode | String | Yes | Non-blank, maximum 50 characters |
| title | String | Yes | Non-blank, maximum 255 characters |
| description | String | No | Maximum 10000 characters |
| thumbnailUrl | String | No | HTTP/HTTPS URL, maximum 2048 characters |

Course code normalization:

- Trim surrounding whitespace.
- Convert to uppercase using Locale.ROOT.
- Permit uppercase letters, numbers, hyphens and underscores.
- Require an alphanumeric first character.

Pattern:

```text
^[A-Z0-9][A-Z0-9_-]{0,49}$
```

### 9.2 UpdateCourseRequest

| Field | Type | Explicit Null Allowed |
|---|---|---|
| courseCode | PatchField<String> | No |
| title | PatchField<String> | No |
| description | PatchField<String> | Yes |
| thumbnailUrl | PatchField<String> | Yes |

### 9.3 CreateModuleRequest

| Field | Type | Required | Validation |
|---|---|---|---|
| title | String | Yes | Non-blank, maximum 255 characters |
| description | String | No | Maximum 10000 characters |
| sortOrder | Integer | Yes | Greater than zero |

### 9.4 UpdateModuleRequest

| Field | Type | Explicit Null Allowed |
|---|---|---|
| title | PatchField<String> | No |
| description | PatchField<String> | Yes |
| sortOrder | PatchField<Integer> | No |

### 9.5 CreateLessonRequest

| Field | Type | Required | Validation |
|---|---|---|---|
| title | String | Yes | Non-blank, maximum 255 characters |
| content | String | No | Maximum 100000 characters |
| videoUrl | String | No | HTTP/HTTPS URL, maximum 2048 characters |
| resourceUrl | String | No | HTTP/HTTPS URL, maximum 2048 characters |
| durationMinutes | Integer | No | Non-negative, defaults to zero when omitted |
| sortOrder | Integer | Yes | Greater than zero |

Explicit null is not permitted for durationMinutes.

### 9.6 UpdateLessonRequest

| Field | Type | Explicit Null Allowed |
|---|---|---|
| title | PatchField<String> | No |
| content | PatchField<String> | Yes |
| videoUrl | PatchField<String> | Yes |
| resourceUrl | PatchField<String> | Yes |
| durationMinutes | PatchField<Integer> | No |
| sortOrder | PatchField<Integer> | No |

### 9.7 Protected Request Fields

The following server-controlled fields must not be accepted
through ordinary creation or update requests:

- id
- instructorId
- courseId
- moduleId
- status
- published
- isPublished
- createdAt
- updatedAt

Parent identifiers must originate from the request path.

Instructor identity must originate from the authenticated principal.

## 10. PATCH Semantics

PATCH requests must distinguish omitted fields from explicitly
provided null values.

| Input | Behavior |
|---|---|
| Field omitted | Preserve existing value |
| Valid field supplied | Update field |
| Nullable field explicitly null | Clear existing value |
| Mandatory field explicitly null | Reject with HTTP 400 |
| Invalid field value | Reject with HTTP 400 |
| Unknown field | Reject with HTTP 400 |
| Protected field | Reject with HTTP 400 |
| Empty JSON object | Reject with HTTP 400 |
| Duplicate JSON property | Reject with HTTP 400 |
| Valid unchanged value | Return HTTP 200 |

The endpoint parsers use `PatchField<T>` to preserve field presence.
They reject duplicate keys, trailing JSON, incorrect JSON types and
integer overflow before service validation. The strict parser is local
to course management and leaves authentication DTO binding unchanged.

## 11. Response DTO Contract

### 11.1 CourseResponse

| Field | Type |
|---|---|
| id | Long |
| courseCode | String |
| title | String |
| description | String |
| thumbnailUrl | String |
| status | CourseStatus |
| instructor | InstructorSummaryResponse |
| createdAt | Instant |
| updatedAt | Instant |

Example:

```json
{
  "id": 101,
  "courseCode": "SE101",
  "title": "Software Engineering",
  "description": "Software engineering fundamentals.",
  "thumbnailUrl": null,
  "status": "DRAFT",
  "instructor": {
    "id": 10,
    "firstName": "Example",
    "lastName": "Instructor"
  },
  "createdAt": "2026-12-19T12:00:00Z",
  "updatedAt": "2026-12-19T12:00:00Z"
}
```

### 11.2 CourseSummaryResponse

| Field | Type |
|---|---|
| id | Long |
| courseCode | String |
| title | String |
| thumbnailUrl | String |
| status | CourseStatus |
| instructor | InstructorSummaryResponse |

### 11.3 InstructorSummaryResponse

| Field | Type |
|---|---|
| id | Long |
| firstName | String |
| lastName | String |

### 11.4 ModuleResponse

| Field | Type |
|---|---|
| id | Long |
| courseId | Long |
| title | String |
| description | String |
| sortOrder | int |
| createdAt | Instant |
| updatedAt | Instant |

### 11.5 LessonResponse

| Field | Type |
|---|---|
| id | Long |
| courseId | Long |
| moduleId | Long |
| title | String |
| content | String |
| videoUrl | String |
| resourceUrl | String |
| durationMinutes | int |
| sortOrder | int |
| published | boolean |
| createdAt | Instant |
| updatedAt | Instant |

### 11.6 LessonSummaryResponse

| Field | Type |
|---|---|
| id | Long |
| moduleId | Long |
| title | String |
| durationMinutes | int |
| sortOrder | int |
| published | boolean |

### 11.7 PageResponse<T>

| Field | Type |
|---|---|
| content | List<T> |
| page | int |
| size | int |
| totalElements | long |
| totalPages | int |
| first | boolean |
| last | boolean |

Example:

```json
{
  "content": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

### 11.8 Response Security

Responses must not expose:

- Password hashes.
- Authentication credentials.
- Unnecessary personal information.
- Unauthorized unpublished lesson content.
- Internal database exceptions.
- JPA entity internals.
- Hibernate proxy objects.

Controllers must return DTOs rather than JPA entities.

## 12. Pagination, Filtering and Sorting

### 12.1 Pagination Parameters

| Parameter | Default | Validation |
|---|---|---|
| page | 0 | Non-negative, with `page × size` at most 2,147,483,647 |
| size | 20 | Between 1 and 100 |
| sortBy | createdAt | Supported fields only |
| sortDirection | desc | asc or desc |

All four listings check the offset after applying defaults. For example,
`page=21474837&size=100` exceeds the JPA offset limit and returns HTTP 400
with a `page` field error before any listing query runs.

### 12.2 Supported Course Sort Fields

- id
- courseCode
- title
- createdAt
- updatedAt

The service appends `id` in the same direction as the requested sort
unless `id` is already the primary sort. Enrolled listings map both
fields to course properties. For example, `sortBy=title&sortDirection=asc`
orders by `course.title` and then `course.id`, both ascending.

### 12.3 Endpoint Filter Matrix

| Endpoint | Supported Filters |
|---|---|
| GET /api/v1/courses | search |
| GET /api/v1/courses/my | search, status |
| GET /api/v1/courses/enrolled | search, enrollmentStatus |
| GET /api/v1/admin/courses | search, status, instructorId |

All four listings accept the pagination and sorting parameters in
section 12.1. Unknown or repeated parameters return HTTP 400. Use the
exact case shown for sort fields, directions and status values.
`instructorId` must be a positive 64-bit integer. Blank search values
are ignored and surrounding whitespace is trimmed.

### 12.4 Search

- Search applies to course titles.
- Search is case-insensitive.
- Search must not bypass ownership or enrollment restrictions.
- Course-code search is not included in this API version.

Example:

```http
GET /api/v1/courses?page=0&size=20&search=java&sortBy=title&sortDirection=asc
```

### 12.5 Course Status Filtering

Supported course statuses:

- DRAFT
- PUBLISHED
- ARCHIVED

The published catalog must always restrict results to PUBLISHED.

### 12.6 Enrollment Status Filtering

Supported eligible enrollment statuses:

- ACTIVE
- COMPLETED

The enrolled course endpoint must never return CANCELLED enrollments.

An unsupported enrollment status filter must return HTTP 400.

### 12.7 Module and Lesson Ordering

Module and lesson lists are not paginated in this API version.

Modules are ordered by sortOrder ascending within their course.

Lessons are ordered by sortOrder ascending within their module.

## 13. Authorization Matrix

### 13.1 Course Authorization

| Operation | ADMIN | INSTRUCTOR | STUDENT |
|---|---|---|---|
| Create course | No | Yes | No |
| Published catalog | Yes | Yes | Yes |
| Own course listing | No | Yes | No |
| Administrative listing | Yes | No | No |
| Enrolled course listing | No | No | Yes |
| Retrieve course details | All | Conditional | Conditional |
| Update course | No | Owner only | No |
| Delete course | No | Owner only | No |
| Publish course | No | Owner only | No |
| Archive course | No | Owner only | No |

### 13.2 Module Authorization

| Operation | ADMIN | INSTRUCTOR | STUDENT |
|---|---|---|---|
| Create module | No | Owner only | No |
| Retrieve modules | Yes | Owner only | Eligible |
| Retrieve module details | Yes | Owner only | Eligible |
| Update module | No | Owner only | No |
| Delete module | No | Owner only | No |

### 13.3 Lesson Authorization

| Operation | ADMIN | INSTRUCTOR | STUDENT |
|---|---|---|---|
| Create lesson | No | Owner only | No |
| Retrieve lessons | Yes | Owner only | Eligible |
| Retrieve lesson details | Yes | Owner only | Eligible |
| Update lesson | No | Owner only | No |
| Delete lesson | No | Owner only | No |
| Publish lesson | No | Owner only | No |
| Unpublish lesson | No | Owner only | No |

Each column describes an explicitly assigned role. A user with several
roles can exercise each role. For example, an administrator who also
holds the instructor role can edit a course they own. Administrator
oversight alone grants no write access. Eligible student reads require
ACTIVE or COMPLETED enrollment in a PUBLISHED or ARCHIVED course.

All permissions remain subject to resource relationships,
course lifecycle restrictions and academic record protection.

### 13.4 Authorization Enforcement Layers

| Layer | Responsibility |
|---|---|
| SecurityConfig | Authentication and endpoint permissions |
| Method security | Role-based authorization |
| Service layer | Ownership, enrollment and lifecycle verification |
| Repository layer | Scoped resource retrieval |
| Database layer | Referential integrity and academic record protection |

### 13.5 Security Requirements

- Retain stateless JWT authentication.
- Retain the existing default-deny security policy.
- Reuse existing role authorization annotations.
- Do not trust client-supplied caller identities.
- Verify instructor ownership before modifications.
- Verify student enrollment before protected learning access.
- Validate parent-child resource relationships.
- Conceal unauthorized private resources where appropriate.
- Preserve existing authentication and error-handling behavior.

## 14. Validation Contract

| Field | Rule |
|---|---|
| courseCode | Required, normalized, maximum 50 characters |
| title | Required, non-blank, maximum 255 characters |
| description | Nullable, maximum 10000 characters |
| content | Nullable, maximum 100000 characters |
| thumbnailUrl | Nullable HTTP/HTTPS URL, maximum 2048 characters |
| videoUrl | Nullable HTTP/HTTPS URL, maximum 2048 characters |
| resourceUrl | Nullable HTTP/HTTPS URL, maximum 2048 characters |
| sortOrder | Positive integer |
| durationMinutes | Non-negative integer |
| Resource IDs | Positive 64-bit integers |
| page | Non-negative integer satisfying the offset limit in section 12.1 |
| size | Integer between 1 and 100 |

URL validation does not authorize server-side fetching of
client-supplied URLs.

Unknown properties, protected properties, duplicate JSON properties,
incorrect JSON types and numeric overflow must be rejected.

Decoded strings in create and PATCH requests cannot contain the NUL
character (U+0000). For example, JSON `"a\u0000b"` returns HTTP 400
with `INVALID_REQUEST`. A NUL in the `search` parameter returns HTTP 400
with `VALIDATION_ERROR` on `search`. The literal text `"a\\u0000b"` in
JSON is valid. JSON `null` retains the field-specific rules in section 9.

## 15. HTTP Status Contract

| Status | Meaning |
|---|---|
| 200 | Successful retrieval or update |
| 201 | Successful creation |
| 204 | Successful deletion |
| 400 | Invalid request or validation failure |
| 401 | Missing or invalid authentication |
| 403 | Insufficient role permissions |
| 404 | Missing or concealed resource |
| 405 | Unsupported HTTP method on an accessible route |
| 409 | Duplicate value, lifecycle or dependency conflict |
| 415 | Unsupported media type |
| 500 | Unexpected server failure |

Security filters may reject unauthorized requests before
controller-level validation or method resolution occurs.

## 16. Error Response Contract

Reuse the existing ApiErrorResponse and FieldValidationError DTOs.

Example:

```json
{
  "timestamp": "2026-12-19T12:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "code": "VALIDATION_ERROR",
  "message": "Request validation failed",
  "path": "/api/v1/courses",
  "fieldErrors": [
    {
      "field": "title",
      "message": "This field is required"
    }
  ]
}
```

### 16.1 Existing Error Codes

| Code | HTTP Status |
|---|---|
| INVALID_REQUEST | 400 |
| VALIDATION_ERROR | 400 |
| UNAUTHORIZED | 401 |
| ACCESS_DENIED | 403 |
| RESOURCE_NOT_FOUND | 404 |
| METHOD_NOT_ALLOWED | 405 |
| UNSUPPORTED_MEDIA_TYPE | 415 |
| INTERNAL_SERVER_ERROR | 500 |

### 16.2 Course Management Conflict Codes

| Code | HTTP Status |
|---|---|
| DUPLICATE_COURSE_CODE | 409 |
| RESOURCE_CONFLICT | 409 |
| INVALID_RESOURCE_STATE | 409 |

- `DUPLICATE_COURSE_CODE` covers a code already used by another course.
- `RESOURCE_CONFLICT` covers occupied sort orders and protected dependencies.
- `INVALID_RESOURCE_STATE` covers invalid transitions, archived writes
  and removal of the last published lesson from a published course.

Malformed bodies and disallowed JSON properties return `INVALID_REQUEST`.
DTO constraints, invalid path identifiers and invalid listing parameters
return `VALIDATION_ERROR` with public field names.

Unexpected programming errors must not be incorrectly converted
into client validation errors.

## 17. Transaction and Concurrency Requirements

- Write operations must execute transactionally.
- Ownership and lifecycle checks must be enforced within
  the relevant transactional operation.
- Database uniqueness constraints remain the final protection
  against concurrent duplicate values.
- Concurrent publication, unpublication and deletion must not
  violate course publication requirements.
- Appropriate locking must protect lifecycle invariants.
- Failed operations must roll back without partial updates.
- Academic records must remain consistent.

All mutations of existing courses and their children acquire the same
owner-scoped PostgreSQL `SELECT ... FOR UPDATE` lock on the course row.
The service checks ownership and course state inside the write transaction.
An unmatched course and owner pair returns HTTP 404.

Before deleting or unpublishing a published lesson in a published course,
the service counts published lessons across **all modules** while holding
the lock. At least one must remain. Draft courses may lose their last
published lesson. The lock remains held through transaction completion.

## 18. Academic Record Protection

Course management operations must preserve:

- Enrollments.
- Lesson progress.
- Assignments.
- Submissions.
- Grades.
- Study management records.

Physical deletion must not remove protected academic history.

Database constraints must remain enabled.

Dependency conflicts must return HTTP 409 where appropriate.

The course deletion check explicitly includes study plans because the
foreign key uses `ON DELETE SET NULL`. Blocking deletion preserves the
association. Module and lesson checks also protect unpublished lessons
and incomplete progress. Known constraint conflicts are translated to
HTTP 409. Unrelated persistence failures retain their original handling.

## 19. Repository Implementation

The following repositories have been extended:

| Repository | New Methods |
|---|---:|
| CourseRepository | 15 |
| EnrollmentRepository | 4 |
| ModuleRepository | 3 |
| LessonRepository | 3 |
| LessonProgressRepository | 1 |
| Total | 26 |

Implemented repository capabilities include:

- Instructor ownership lookup and parent-course write locking.
- Course deletion dependency checks and normalized course-code comparison.
- Student module lists and details scoped to published lessons.
- Lesson progress existence checks across all completion states.
- Duplicate course-code exclusion checks.
- Course pagination.
- Case-insensitive title filtering.
- Course status filtering.
- Instructor filtering.
- Enrollment status filtering.
- Enrollment course-status filtering.
- Scoped lesson retrieval.
- Published lesson retrieval.
- Module sort-order exclusion checks.
- Lesson sort-order exclusion checks.

Three administrative query signatures overlap with existing
instructor-first query signatures and should be reviewed
for maintainability.

## 20. Verification Results

### 20.1 Full Backend Regression

The local Phase 8.11 Maven test run on 2026-12-21 covered the entire
backend, including authentication, security and course management.
The totals below were cross-checked against the Surefire XML reports.

| Metric | Result |
|---|---:|
| Test classes | 61 |
| Tests executed | 1,507 |
| Passed | 1,507 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Maven result | BUILD SUCCESS |
| Maven duration | 35.764 seconds |

The run used the `test` profile and PostgreSQL database
`learnspace_lms_test` on `localhost:5432`. The preflight check found
12 successful migration records and zero failed records. Flyway and SQL
initialization were disabled. Hibernate validated the existing schema.
The post-run check confirmed the same counts. No migrations ran.

Both course integration test classes inherit Flyway configuration from
the shared test profile. On a fresh CI database the profile enables
schema initialization regardless of which test starts first. For a
migration-free local run, use an already initialized test database and
set `SPRING_FLYWAY_ENABLED=false` and `SPRING_SQL_INIT_MODE=never`
for the entire test process. Hibernate still validates the schema.

### 20.2 Selected Course Management Tests

These counts are included in the full regression total.

| Test class | Passed | Coverage |
|---|---:|---|
| CourseManagementRepositoryIntegrationTest | 28 | Scoped retrieval, ordering and filtering |
| EnrollmentRepositoryIntegrationTest | 14 | Enrollment queries and transitions |
| CourseAccessServiceTest | 19 | Roles, ownership and student eligibility |
| CourseQueryPolicyTest | 23 | Pagination, JPA offset boundaries, sorting and enrollment filters |
| CourseServiceTest | 26 | Course operations and lifecycle checks |
| ModuleServiceTest | 25 | Scoped module operations and dependencies |
| LessonServiceTest | 28 | Publication rules and progress protection |
| CourseHttpInputTest | 13 | UTF-8, identifiers and query parameters |
| StrictJsonParserTest | 51 | JSON types, field presence, numeric limits and decoded NUL rejection |
| CourseManagementMvcTest | 98 | All 22 routes with mocked repositories and JWT decoding |
| CourseApiIntegrationTest | 7 | All 22 routes across signed JWT and PostgreSQL workflows |
| LessonLockIntegrationTest | 1 | Competing transactions on a published course |

### 20.3 Database Integration Evidence

[CourseApiIntegrationTest](../../Backend/src/test/java/com/learnspace/lms/controller/CourseApiIntegrationTest.java)
uses Spring MVC, signed bearer tokens, database-backed roles and real
repositories. It exercises ownership concealment, publication, archival,
student visibility, ordered deletion and protection of assignments,
enrollments, study plans and incomplete progress. Its transactions roll
back after each test.

[LessonLockIntegrationTest](../../Backend/src/test/java/com/learnspace/lms/service/LessonLockIntegrationTest.java)
starts with two published lessons. While one transaction unpublishes the
first, a second transaction attempting to delete the other reaches its
500 ms test lock timeout. After the first commit, retrying deletion fails
the last-lesson check. Both rows remain and one lesson is published.
The test removes its committed fixture in a cleanup transaction.

## 21. Implementation Inventory

### 21.1 Request DTOs

```text
dto/course/CreateCourseRequest.java
dto/course/UpdateCourseRequest.java
dto/module/CreateModuleRequest.java
dto/module/UpdateModuleRequest.java
dto/lesson/CreateLessonRequest.java
dto/lesson/UpdateLessonRequest.java
```

### 21.2 Response DTOs

```text
dto/course/CourseResponse.java
dto/course/CourseSummaryResponse.java
dto/module/ModuleResponse.java
dto/lesson/LessonResponse.java
dto/lesson/LessonSummaryResponse.java
dto/course/InstructorSummaryResponse.java
dto/common/PageResponse.java
```

### 21.3 Shared PATCH Component

```text
dto/common/PatchField.java
```

### 21.4 Validation and Parsing

```text
validation/ValidHttpUrl.java
validation/HttpUrlValidator.java
validation/RequestDtoValidator.java
validation/json/StrictJsonParser.java
validation/json/CourseRequestParser.java
validation/json/ModuleRequestParser.java
validation/json/LessonRequestParser.java
```

### 21.5 Controllers and HTTP Input

```text
controller/CourseController.java
controller/ModuleController.java
controller/LessonController.java
controller/CourseHttpInput.java
controller/CourseListQuery.java
```

`CourseController` handles `GET /api/v1/admin/courses`. In `SecurityConfig`,
the literal GET paths for `/courses/my` and `/courses/enrolled` precede
the course identifier pattern. Unmatched routes remain denied.

### 21.6 Services and Query Policy

```text
service/CourseService.java
service/ModuleService.java
service/LessonService.java
service/CourseAccessService.java
service/CourseQueryPolicy.java
```

### 21.7 Mappers and Exceptions

```text
mapper/CourseMapper.java
mapper/ModuleMapper.java
mapper/LessonMapper.java
exception/InvalidRequestException.java
exception/RequestValidationException.java
exception/DuplicateCourseCodeException.java
exception/ResourceConflictException.java
exception/InvalidResourceStateException.java
```

### 21.8 Shared Security and Error Handling

- SecurityConfig
- MethodSecurityConfig
- CustomUserDetails
- CustomUserDetailsService
- RequireAdmin
- RequireInstructor
- RequireStudent
- JwtAuthenticationEntryPoint
- CustomAccessDeniedHandler
- GlobalExceptionHandler
- ResourceNotFoundException
- ApiErrorResponse
- FieldValidationError

## 22. Implementation Status

| Component | Status |
|---|---|
| Course endpoints | 10 of 10 implemented and tested |
| Module endpoints | 5 of 5 implemented and tested |
| Lesson endpoints | 7 of 7 implemented and tested |
| Request and response DTOs, PATCH, parsing and mapping | Implemented |
| Role checks, ownership, enrollment and route security | Implemented |
| Transactional services and dependency safeguards | Implemented |
| Local API integration and backend regression | Passed on 2026-12-21 |
| API documentation | Updated in Phase 8.9 |
| GitHub Actions CI | Not verified for this working tree |
| Final contract approval | Pending |

## 23. Remaining Verification and Follow-up

- **Course codes.** New API writes normalize codes and check for conflicts
  with existing codes using `upper(trim(courseCode))`. PostgreSQL enforces
  uniqueness on the stored `course_code` value. A database-wide audit of
  legacy codes and a case-insensitive database constraint remain open.
- **Enrollment creation.** BR21 prohibits new enrollments in archived
  courses. The enrolled listing is read-only. Verify BR21 separately
  wherever enrollments are created.
- **Repository maintenance.** Three administrative query signatures overlap
  with instructor-first equivalents. The service shares filtering logic
  across listings.
- **Acceptance.** Confirm GitHub Actions results for the reviewed revision
  and record final contract approval separately from local test results.

## 24. Acceptance Criteria

The following criteria remain the basis for final approval. Sections 20–23
distinguish local verification from outstanding checks.

- All 22 designed endpoints are implemented.
- All 22 approved business rules are enforced.
- All request and response DTOs are implemented.
- Validation and PATCH semantics are verified.
- Role-based authorization is enforced.
- Instructor ownership checks are verified.
- Student enrollment restrictions are verified.
- Course and lesson lifecycle rules are enforced.
- Academic records remain protected.
- Concurrent operations preserve lifecycle invariants.
- Existing authentication functionality remains operational.
- All applicable automated tests pass.
- Full backend regression completes successfully.
- GitHub Actions CI checks pass.
- Documentation reflects the implemented behavior.

## 25. Change History

| Version | Date | Description |
|---|---|---|
| 1.1.1 | 2026-12-21 | Phase 8.11 adds offset and NUL validation, shared test schema configuration and 10 regression cases. |
| 1.1.0 | 2026-12-21 | Phase 8.9 documents all 22 endpoints, access and deletion policies, transaction locking and the Phase 8.8 regression. |
| 1.0.0 | 2026-12-19 | Initial Course Management API contract design and repository verification baseline |

---

End of document.
