# LearnSpace LMS — Backend Implementation and Testing

## 1. Introduction

This document describes the backend persistence implementation,
repository integration testing, database verification, and
continuous integration configuration of the LearnSpace Learning
Management System.

Project: LearnSpace LMS
Phase: Phase 6 — Spring Boot Backend Development
Testing date: 2026-12-09
Development branch: feature/backend-entities
Local testing status: PASSED
GitHub Actions execution status: PENDING

## 2. Technology Stack

| Technology | Version / Configuration |
|---|---|
| Java | 21 LTS |
| Spring Boot | 4.2.0 |
| PostgreSQL | 18.6 |
| Hibernate ORM | 7.4.15.Final |
| Persistence | Jakarta Persistence / Spring Data JPA |
| Database migrations | Flyway |
| Build tool | Maven Wrapper |
| Testing framework | JUnit 5 |
| Integration testing | Spring Boot Test |
| Version control | Git |
| Continuous integration | GitHub Actions |

## 3. Backend Architecture

The backend uses a layered architecture.

### Implemented components

- JPA entity layer
- Java enumeration types
- Spring Data JPA repository layer
- PostgreSQL database schema
- Flyway database migrations
- Integration testing infrastructure
- Backend CI workflow configuration

### Planned components

- Service layer
- REST controllers
- Data transfer objects
- Entity-to-DTO mapping
- Global exception handling
- Authentication and authorization
- JWT-based security
- Frontend and backend integration

## 4. Entity Implementation

The backend contains 14 application entities.

| No. | Entity | Database table |
|---:|---|---|
| 1 | User | users |
| 2 | Role | roles |
| 3 | UserRole | user_roles |
| 4 | Course | courses |
| 5 | Module | modules |
| 6 | Lesson | lessons |
| 7 | Enrollment | enrollments |
| 8 | LessonProgress | lesson_progress |
| 9 | Assignment | assignments |
| 10 | Submission | submissions |
| 11 | Grade | grades |
| 12 | CalendarEvent | calendar_events |
| 13 | StudyPlan | study_plans |
| 14 | ChecklistItem | checklist_items |

UserRoleId is an additional embeddable composite primary key class.

The Flyway schema history and grade validation guard tables are
internal database tables and are not exposed as application entities.

## 5. Enumeration Types

| Enumeration | Values |
|---|---|
| RoleName | ADMIN, INSTRUCTOR, STUDENT |
| CourseStatus | DRAFT, PUBLISHED, ARCHIVED |
| EnrollmentStatus | ACTIVE, COMPLETED, CANCELLED |
| CalendarEventType | PERSONAL, STUDY, EXAM, OTHER |
| StudyPlanStatus | PENDING, IN_PROGRESS, COMPLETED, CANCELLED |
| ChecklistPriority | LOW, MEDIUM, HIGH |

Total enumeration types: 6

## 6. Repository Implementation

The persistence layer contains 14 Spring Data JPA repositories.

| No. | Repository |
|---:|---|
| 1 | UserRepository |
| 2 | RoleRepository |
| 3 | UserRoleRepository |
| 4 | CourseRepository |
| 5 | ModuleRepository |
| 6 | LessonRepository |
| 7 | EnrollmentRepository |
| 8 | LessonProgressRepository |
| 9 | AssignmentRepository |
| 10 | SubmissionRepository |
| 11 | GradeRepository |
| 12 | CalendarEventRepository |
| 13 | StudyPlanRepository |
| 14 | ChecklistItemRepository |

Repositories provide standard persistence operations and
domain-specific query methods.

Repository queries support filtering, sorting, counting,
relationship-based retrieval, and owner-specific record retrieval.

Owner-specific repository queries do not replace service-layer
authorization.

## 7. Database Migration Status

Flyway is responsible for managing the database schema.

| Version | Migration description | Status |
|---:|---|---|
| V1 | Create authentication tables | PASS |
| V2 | Create course tables | PASS |
| V3 | Create enrollment tables | PASS |
| V4 | Create learning progress tables | PASS |
| V5 | Create assessment tables | PASS |
| V6 | Create study management tables | PASS |
| V7 | Create database indexes | PASS |
| V8 | Seed default roles | PASS |
| V9 | Enforce grade validation | PASS |
| V10 | Enforce finite marks | PASS |
| V11 | Enforce enrollment integrity | PASS |
| V12 | Protect academic record identity | PASS |

Total migrations: 12
Successful migrations: 12
Current schema version: 12

Hibernate schema management is configured to validate the schema
rather than automatically create or modify database tables.

## 8. Database Environment Separation

### Development database

- Database name: learnspace_lms
- Database engine: PostgreSQL
- Port: 5432

### Integration test database

- Database name: learnspace_lms_test
- Database engine: PostgreSQL
- Port: 5432
- Spring profile: test

Integration tests use a dedicated database to separate test
operations from development application data.

Database credentials are supplied through environment variables.

Required test environment variables:

- TEST_DB_USERNAME
- TEST_DB_PASSWORD

Actual local database passwords must not be committed to Git.

## 9. Integration Testing Architecture

The integration tests are located under:

Backend/src/test/java/com/learnspace/lms/

The test profile configuration is located at:

Backend/src/test/resources/application-test.properties

AbstractRepositoryIntegrationTest provides shared testing
infrastructure for repository integration tests.

The repository testing infrastructure uses:

- SpringBootTest
- ActiveProfiles
- Transactional
- Rollback
- EntityManager
- JdbcTemplate
- Database identity verification
- Persistence context flushing and clearing

Repository tests run within transactions that are automatically
rolled back after execution.

The tests use real PostgreSQL database connections rather than
an in-memory replacement database.

## 10. Integration Test Coverage

| Category | Test IDs | Tests | Passed |
|---|---|---:|---:|
| Application infrastructure | IT001-IT004 | 4 | 4 |
| Authentication persistence | IT005-IT014 | 10 | 10 |
| Course management | IT015-IT026 | 12 | 12 |
| Enrollment | IT027-IT036 | 10 | 10 |
| Learning progress | IT037-IT048 | 12 | 12 |
| Assessment | IT049-IT066 | 18 | 18 |
| Study management | IT067-IT090 | 24 | 24 |
| Total | IT001-IT090 | 90 | 90 |

### 10.1 Application infrastructure

- Spring application context loading
- Test database identity verification
- Flyway migration verification
- Default role verification

### 10.2 Authentication persistence

- User creation and retrieval
- Email normalization
- User lookup
- User information updates
- Active user filtering
- Default role retrieval
- User role assignment
- User role queries
- User role removal
- Safe user deletion

### 10.3 Course management

- Course creation and retrieval
- Course code lookup
- Course updates
- Instructor and status filtering
- Case-insensitive course searching
- Module creation and ordering
- Lesson creation and updates
- Published lesson filtering
- Course and lesson relationship verification
- Dependency-safe deletion

### 10.4 Enrollment

- Enrollment creation
- Student and course lookup
- Enrollment completion
- Enrollment cancellation
- Enrollment reactivation
- Invalid status transition rejection
- Enrollment filtering
- Enrollment statistics
- Safe enrollment deletion

### 10.5 Learning progress

- Lesson progress creation
- Student and lesson lookup
- Lesson completion
- Lesson completion reversal
- Completion timestamp preservation
- Lesson access tracking
- Course-specific progress retrieval
- Published lesson progress calculation
- Recently accessed lesson retrieval
- Completion statistics
- Safe progress deletion

### 10.6 Assessment

- Assignment creation and updates
- Assignment publication filtering
- Assignment deadline queries
- Marks validation
- Text and file-reference submissions
- Empty submission rejection
- Submission updates and retrieval
- Submission statistics
- Grade creation and updates
- Grade boundary validation
- Grade retrieval and statistics
- Dependency-safe deletion

### 10.7 Study management

- Calendar event creation and updates
- Calendar schedule validation
- Calendar event type filtering
- Calendar date-range queries
- Safe calendar event deletion
- Course-linked study plans
- Independent study plans
- Study plan updates
- Study duration validation
- Study plan completion
- Study plan date and status filtering
- Course-specific study plans
- Study plan preservation after course deletion
- Checklist item creation and updates
- Checklist completion and reopening
- Completion timestamp preservation
- Checklist priority filtering
- Overdue checklist queries
- Checklist completion percentage
- Owner-specific record retrieval
- Safe study record deletion

## 11. Full Test Suite Results

Testing date: 2026-12-09

### 11.1 Offline Maven execution

Command:

    .\mvnw.cmd -o clean test

Results:

| Metric | Result |
|---|---|
| Tests executed | 90 |
| Tests passed | 90 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Total Maven execution time | 15.467 seconds |
| Build status | SUCCESS |

### 11.2 Online Maven execution

Command:

    .\mvnw.cmd clean test

Results:

| Metric | Result |
|---|---|
| Tests executed | 90 |
| Tests passed | 90 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Total Maven execution time | 19.459 seconds |
| Build status | SUCCESS |

Both clean builds successfully compiled 36 main Java source files
and 8 test Java source files.

The complete integration test suite passed in both executions.

Integration test success rate: 100%

## 12. Database Baseline Verification

Database record counts were compared before and after integration
testing to verify that temporary test records did not remain.

| Table | Before | After | Status |
|---|---:|---:|---|
| users | 3 | 3 | PASS |
| roles | 3 | 3 | PASS |
| user_roles | 3 | 3 | PASS |
| courses | 1 | 1 | PASS |
| modules | 1 | 1 | PASS |
| lessons | 2 | 2 | PASS |
| enrollments | 1 | 1 | PASS |
| lesson_progress | 0 | 0 | PASS |
| assignments | 2 | 2 | PASS |
| submissions | 0 | 0 | PASS |
| grades | 0 | 0 | PASS |
| calendar_events | 0 | 0 | PASS |
| study_plans | 0 | 0 | PASS |
| checklist_items | 0 | 0 | PASS |
| Total | 16 | 16 | PASS |

All 14 application table record counts matched the original baseline.

Flyway migration history remained at version 12, with all
12 migrations marked successful.

The ADMIN, INSTRUCTOR, and STUDENT roles remained available.

Record-count verification does not independently prove that every
existing field value remained unchanged.

PostgreSQL identity sequences may advance even when transactions
are rolled back.

## 13. Previous Database Integrity Testing

The database implementation phase recorded the following results.

| Test category | Passed | Total |
|---|---:|---:|
| Database integrity tests | 278 | 278 |
| Database recovery checks | 16 | 16 |

These tests were completed during the database implementation
phase and are separate from the 90 Spring Boot integration tests.

## 14. Continuous Integration

Backend CI workflow:

.github/workflows/backend-ci.yml

Frontend CI workflow:

.github/workflows/frontend-ci.yml

The backend workflow is configured to execute on:

- Git push
- Pull requests targeting main or develop
- Manual workflow dispatch

### 14.1 Backend CI environment

| Component | Configuration |
|---|---|
| Runner | ubuntu-latest |
| Java | Eclipse Temurin 21 |
| PostgreSQL image | postgres:18 |
| Database | learnspace_lms_test |
| Database username | learnspace_user |
| Dependency caching | Maven |
| Test report retention | 14 days |

The PostgreSQL service uses temporary CI-only credentials.

Personal development and production credentials must not be used
in the CI workflow.

### 14.2 Backend CI execution

The workflow performs the following operations:

1. Provision a temporary PostgreSQL service.
2. Verify PostgreSQL service health.
3. Checkout the repository.
4. Configure Java 21.
5. Restore or populate the Maven dependency cache.
6. Make the Maven wrapper executable.
7. Execute the Maven clean verify lifecycle.
8. Upload Maven Surefire test reports.

Maven CI command:

    ./mvnw --batch-mode --no-transfer-progress clean verify

Test report location:

    Backend/target/surefire-reports/

### 14.3 CI verification status

Workflow configuration: COMPLETED

Remote GitHub Actions execution: PENDING

The CI database starts empty and must be initialized by Flyway.

The first remote execution must confirm successful migration,
compilation, integration testing, and application packaging.

## 15. Testing Issues and Resolutions

### 15.1 Study plan preservation after course deletion

The original IT080 test encountered a Hibernate persistence
context error when deleting a course referenced by a managed
study plan.

The test was corrected by flushing and clearing the persistence
context before deleting the course through JdbcTemplate.

The corrected test verifies PostgreSQL ON DELETE SET NULL
behavior and confirms that the study plan remains available.

This verifies database-level deletion behavior rather than
JPA-managed course deletion.

### 15.2 Java compilation errors

An extra closing brace prematurely closed the study management
integration test class.

A subsequent incomplete file replacement caused an end-of-file
parsing error.

The complete corrected source file was copied directly using
PowerShell and verified using file hashes.

All 24 study management tests subsequently passed.

### 15.3 Non-blocking warnings

The following warnings were observed during local testing:

- Maven external repository metadata HTTP 401 warnings
- Mockito dynamic self-attachment warning
- ByteBuddy dynamic Java agent warning
- Default Spring Security generated password warning

These warnings did not prevent successful local builds.

Future Java compatibility and application security configuration
must be addressed during subsequent development.

## 16. Testing Limitations

The current tests focus on application infrastructure,
database persistence, entity behavior, and repository queries.

The following areas require additional implementation and testing:

- Authentication service behavior
- Password hashing and verification
- JWT token generation and validation
- Role-based access control
- REST API request and response validation
- Service-layer authorization
- Assignment deadline enforcement
- File upload and storage
- Concurrent application operations
- JPA-managed course deletion
- Frontend and backend integration
- Performance and load testing
- Production deployment
- Remote CI execution

A 100% test pass rate represents the successful execution of
the implemented tests. It does not represent 100% code coverage
or complete application functionality.

## 17. Conclusion

The LearnSpace LMS backend persistence layer has been implemented
and successfully tested against PostgreSQL.

Final verified local results:

- 14 JPA entities
- 1 embeddable composite key class
- 6 Java enumeration types
- 14 Spring Data JPA repositories
- 12 successful Flyway migrations
- 278 successful database integrity tests
- 16 successful database recovery checks
- 90 successful integration tests
- 14 matching application table baseline counts
- Successful offline Maven clean build
- Successful online Maven clean build

The backend CI workflow has been configured and is awaiting
its first remote execution.

The persistence foundation is ready for subsequent service,
security, and REST API development.