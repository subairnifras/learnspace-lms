# LearnSpace LMS — Authentication and Security Architecture

## 1. Introduction

This document describes the implemented backend authentication and security
architecture for the LearnSpace Learning Management System.

Project: LearnSpace LMS
Phase: Phase 7 — Authentication and Security Development
Development branch: feature/authentication-security
Document version: 2.0
Original date: 2026-12-11
Updated: 2026-12-19
Status: Backend implemented and locally verified; CI and merge pending

The authentication system builds upon the existing PostgreSQL
database, JPA entities, Spring Data JPA repositories, and backend
integration testing infrastructure.

## 2. Objectives

The authentication and security implementation aims to:

- Provide secure student account registration.
- Authenticate users using email addresses and passwords.
- Protect user passwords using secure password hashing.
- Implement JWT-based access token authentication.
- Enforce role-based access control.
- Prevent unauthorized access to protected resources.
- Prevent privilege escalation.
- Protect sensitive user information.
- Support secure frontend and backend communication.
- Maintain automated security testing and continuous integration.
- Preserve existing database integrity and repository functionality.

## 3. Existing System Foundation

The existing backend contains the following components.

| Component | Current implementation |
|---|---|
| Backend framework | Spring Boot 4.2.0 |
| Programming language | Java 21 LTS |
| Database | PostgreSQL 18.6 |
| Persistence | Spring Data JPA |
| ORM | Hibernate |
| Database migrations | Flyway |
| JPA entities | 14 |
| Composite primary key classes | 1 |
| Java enumeration types | 6 |
| JPA repositories | 14 |
| Flyway migrations | 12 |
| Baseline automated tests | 90 |
| Current automated tests | 482 |
| Production Java sources | 63 |
| Test Java sources | 28 |
| Executed test classes | 27 |
| Continuous integration | GitHub Actions |

The existing authentication-related entities are:

- User
- Role
- UserRole
- UserRoleId
- RoleName

The existing authentication-related repositories are:

- UserRepository
- RoleRepository
- UserRoleRepository

These components are reused by the authentication implementation.

## 4. Functional Requirements

| ID | Requirement | Implementation scope |
|---|---|---|
| AUTH-001 | Student registration | Implemented; locally tested |
| AUTH-002 | Email and password login | Implemented; locally tested |
| AUTH-003 | Secure password hashing | Implemented; locally tested |
| AUTH-004 | Email normalization | Implemented; locally tested |
| AUTH-005 | Duplicate email prevention | Implemented; locally tested |
| AUTH-006 | JWT access token generation | Implemented; locally tested |
| AUTH-007 | JWT validation | Implemented; locally tested |
| AUTH-008 | Role-based authorization | Implemented; locally tested |
| AUTH-009 | Inactive account prevention | Implemented; locally tested |
| AUTH-010 | Authenticated user information | Implemented; locally tested |
| AUTH-011 | Secure logout strategy | Planned frontend token removal; integration pending |
| AUTH-012 | Invalid credential handling | Implemented; locally tested |
| AUTH-013 | Unauthorized request handling | Implemented; locally tested |
| AUTH-014 | Forbidden request handling | Implemented; locally tested |
| AUTH-015 | Authentication request validation | Implemented; locally tested |
| AUTH-016 | Privilege escalation prevention | Implemented; locally tested |
| AUTH-017 | Authentication rate limiting | Before production |
| AUTH-018 | Refresh token rotation | Future |
| AUTH-019 | Server-side token revocation | Future |
| AUTH-020 | Email verification | Future |
| AUTH-021 | Password recovery | Future |
| AUTH-022 | Multi-factor authentication | Future |

## 5. Non-Functional Requirements

### 5.1 Security

- Passwords must never be stored in plaintext.
- Authentication tokens must be cryptographically signed.
- Expired or invalid tokens must be rejected.
- Sensitive credentials must not be committed to Git.
- Password hashes must not be included in API responses.
- Production communication must use HTTPS.
- Protected resources must enforce authorization.

### 5.2 Maintainability

- Authentication logic must follow layered architecture.
- Controllers must not contain database persistence logic.
- Security configuration must be centralized.
- API requests and responses must use DTOs.
- Security-related behavior must be documented and tested.

### 5.3 Reliability

- User registration must be transactional.
- Failed role assignment must roll back user registration.
- Duplicate email addresses must be prevented.
- Authentication failures must produce controlled responses.
- Existing database integrity constraints must remain enforced.

### 5.4 Performance

- Password hashing strength must be evaluated through testing.
- Authentication database queries must be efficient.
- Unnecessary entity loading must be avoided.
- Authentication endpoints must be protected against abuse
  before production deployment.

## 6. Technology Selection

| Component | Selected technology |
|---|---|
| Frontend | React and TypeScript |
| Backend | Spring Boot |
| Security framework | Spring Security |
| Password hashing | BCrypt |
| Authentication tokens | JWT |
| JWT processing | Spring Security JWT support |
| Bearer authentication | OAuth2 Resource Server support |
| Database access | Spring Data JPA |
| Request validation | Jakarta Bean Validation |
| API architecture | REST |
| Security testing | Spring Security Test |
| Integration testing | Spring Boot Test |
| CI platform | GitHub Actions |

Spring Security's built-in JWT authentication support is preferred
over manually implementing bearer token parsing and validation.

Dependency compatibility was verified by the local clean Maven build. Spring Security 7.2.0 and Hibernate ORM 7.4.15.Final are used.

The application will issue its own access tokens for its
first-party frontend. It is not intended to implement a complete
OAuth2 authorization server or OpenID Connect provider.

## 7. User Roles

The system supports three application roles. The business permissions below are planned policies, not currently exposed business APIs.

| Database role | Spring Security authority |
|---|---|
| STUDENT | ROLE_STUDENT |
| INSTRUCTOR | ROLE_INSTRUCTOR |
| ADMIN | ROLE_ADMIN |

### 7.1 Student

Students are permitted to:

- Access published learning materials.
- Enroll in available courses.
- Track personal learning progress.
- Submit assignments.
- View their own grades.
- Manage their own calendar events.
- Manage their own study plans.
- Manage their own checklist items.

### 7.2 Instructor

Instructors are permitted to:

- Manage courses assigned to them.
- Manage course modules and lessons.
- Publish learning materials.
- Create and manage assignments.
- Review submissions for their courses.
- Grade authorized student submissions.

### 7.3 Administrator

Administrators are permitted to:

- Manage user accounts.
- Manage role assignments.
- Activate and deactivate accounts.
- Perform authorized system administration.

Administrative access to academic records must follow explicit
authorization policies.

## 8. Registration Policy

| Account type | Public registration | Creation method |
|---|---|---|
| STUDENT | Allowed | Registration API |
| INSTRUCTOR | Not allowed | Authorized administrator |
| ADMIN | Not allowed | Secure provisioning or authorized administrator |

Public registration must assign the STUDENT role automatically.

Registration requests must not accept client-controlled role
assignments or account activation privileges.

The initial administrator must be provisioned through a secure
administrative process.

Default administrator passwords must not be committed to Git.

## 9. Authentication Architecture

### 9.1 Layered architecture

    React Frontend
          |
          v
    Spring Security Filter Chain
          |
          v
    Authentication Controller
          |
          v
    Authentication Service
          |
          v
    Repository Layer
          |
          v
    PostgreSQL Database

Authentication and authorization must be enforced by the backend.

Frontend route protection is a user experience feature and must
not be treated as a security boundary.

### 9.2 Registration flow

    Registration Request
          |
          v
    Request Validation
          |
          v
    Normalize Email
          |
          v
    Check Duplicate Email
          |
          v
    BCrypt Password Hashing
          |
          v
    Persist User
          |
          v
    Assign STUDENT Role
          |
          v
    Generate JWT and Response DTO
          |
          v
    Commit Transaction
          |
          v
    Registration Response

User creation and role assignment must execute within the same
database transaction.

The user must be persisted before constructing the UserRole
association because the existing UserRole constructor requires
both user and role identifiers.

The database uniqueness constraint must handle concurrent
registration attempts in addition to application-level checks.

### 9.3 Login flow

    Login Request
          |
          v
    Request Validation
          |
          v
    Normalize Email
          |
          v
    AuthService
          |
          v
    CustomUserDetailsService
          |
          v
    Retrieve User and Roles
          |
          v
    Verify Password, Then Account Status
          |
          +---- Invalid ----> 401 Unauthorized
          |
          v
    Generate JWT Access Token
          |
          v
    Authentication Response

Invalid credentials, unknown email addresses, and inactive accounts produce generic authentication failure responses. Unknown accounts perform dummy BCrypt verification using a lazily initialized hash; this reduces but does not eliminate timing differences. Temporary principal credentials are erased in finally blocks. Infrastructure failures are not treated as invalid credentials.

### 9.4 Protected request flow

    Protected API Request
          |
          v
    Authorization: Bearer Access Token
          |
          v
    Spring Security Bearer Authentication
          |
          v
    Validate JWT
          |
          v
    Verify Current Account and Authorities
          |
          v
    Role-Based Authorization
          |
          v
    Resource Ownership Authorization (future business services)
          |
          v
    Controller and Service
          |
          v
    Authorized Response

Invalid or expired tokens must result in HTTP 401.

Authenticated users without sufficient permissions must receive
HTTP 403, or HTTP 404 where an explicit resource concealment
policy applies.

## 10. Password Security

Passwords are encoded using BCrypt version $2b$ with strength 12.

| Setting | Implemented policy |
|---|---|
| Password encoder | BCryptPasswordEncoder |
| Work factor | 12 |
| Minimum password length | 12 Unicode code points |
| Maximum password input | 72 UTF-8 bytes |
| Plaintext storage | Prohibited |
| Password logging | Prohibited |
| Password hash exposure | Prohibited |

The BCrypt work factor must be evaluated through performance
testing before production deployment.

Password validation must enforce the BCrypt byte limit rather
than relying only on character length.

Passwords must not be silently truncated, trimmed, or normalized.

The existing users.password_hash column supports the storage
of BCrypt password hashes.

Existing development and test fixture password values must not
be assumed to represent valid BCrypt credentials.

## 11. JWT Access Token Policy

### 11.1 Token configuration

| Setting | Implemented value or policy |
|---|---|
| Token type | Bearer access token |
| Signing algorithm | HS256 |
| Signing key | Exactly 32 decoded bytes (256 bits), Base64 encoded |
| Access token lifetime | Default 15 minutes; issuance range 1–60 minutes, whole seconds |
| Clock skew | Default 30 seconds; allowed 0–60 seconds |
| Issuer | learnspace-lms |
| Audience | learnspace-api |
| Subject | Immutable user ID |
| Session policy | Stateless HTTP authentication |
| Browser storage | Planned in-memory storage; frontend integration pending |
| Refresh tokens | Deferred |

### 11.2 JWT claims

| Claim | Purpose |
|---|---|
| sub | Immutable user identifier |
| iss | Token issuer |
| aud | Intended API audience |
| iat | Token issue time |
| exp | Token expiration time |
| jti | Canonical lowercase UUID version 4, variant 2 |
| roles | Assigned roles at token issuance |

JWT claims must not contain passwords, password hashes, or
unnecessary personal information.

JWT payloads are encoded and signed, not encrypted by default.

### 11.3 Token validation

The backend must validate:

- Token signature.
- Expected signing algorithm.
- Token expiration.
- Token issuer.
- Token audience.
- Subject format.
- Required claims.
- Not-before time when present.
- Current user account status.

The decoder requires a canonical positive long subject, iat, exp and canonical UUID v4 jti. Expiration must follow issuance; maximum token lifetime is 60 minutes. Future issuance beyond configured skew is rejected; nbf, if present, must precede exp. Signature, issuer, audience and timestamp validators are applied. The jti is not a revocation or replay-prevention mechanism.

Malformed tokens must be rejected without exposing internal
security implementation details.

### 11.4 Current account verification

JWT role claims represent the roles assigned when the token
was issued.

They must not be treated as permanently authoritative.

Protected requests must verify that the referenced user still
exists, remains active, and has the required current authorities.

This prevents account deactivation and role removal from being
ignored until an existing access token expires.

Database-backed account verification introduces a database
lookup during protected requests.

This design remains stateless with respect to HTTP sessions,
but it is not fully database-independent authentication.

### 11.5 Token lifecycle

The initial access token lifetime is 15 minutes.

The frontend will retain access tokens in memory.

A browser reload or token expiration will require the user
to authenticate again.

Long-lived access tokens must not be used as a substitute
for a properly designed refresh-token mechanism.

## 12. REST API Design

Base API path:

    /api/v1

### 12.1 Initial authentication endpoints

| Method | Endpoint | Access |
|---|---|---|
| POST | /api/v1/auth/register | Public |
| POST | /api/v1/auth/login | Public |
| GET | /api/v1/auth/me | Authenticated |
| GET | /actuator/health | Public with limited details |
| GET | /actuator/info | Public |

### 12.2 Planned endpoints

| Method | Endpoint | Access |
|---|---|---|
| POST | /api/v1/auth/refresh | Valid refresh credential |
| POST | /api/v1/auth/logout | Authenticated |
| GET | /api/v1/admin/users | ADMIN |

Refresh and server-side logout endpoints are deferred until
their token lifecycle and revocation mechanisms are implemented.

Administrative user management is a separate protected feature.

Unimplemented endpoints must not be exposed as working features.

### 12.3 Registration request

Example:

    {
      "firstName": "Example",
      "lastName": "Student",
      "email": "student@example.com",
      "password": "<user-supplied-password>"
    }

The request must not contain role assignment or account
activation fields.

### 12.4 Login request

Example:

    {
      "email": "student@example.com",
      "password": "<user-supplied-password>"
    }

### 12.5 Authentication response

Example:

    {
      "accessToken": "<signed-access-token>",
      "tokenType": "Bearer",
      "expiresIn": 900,
      "user": {
        "id": 1,
        "firstName": "Example",
        "lastName": "Student",
        "email": "student@example.com",
        "roles": ["STUDENT"]
      }
    }

Registration returns 201, login returns 200, and GET /api/v1/auth/me returns the UserResponse fields without a token. All three successful responses use Cache-Control: no-store. Authentication responses must not include password hashes.

Responses containing access tokens should use Cache-Control:
no-store to prevent unintended caching.

## 13. Request Validation

### 13.1 Registration validation

| Field | Validation |
|---|---|
| firstName | Required, nonblank, maximum 100 characters |
| lastName | Required, nonblank, maximum 100 characters |
| email | Required, valid email format, maximum 255 characters |
| password | Required, minimum 12 code points, maximum 72 UTF-8 bytes |

Names and email addresses must be validated after applying
the intended normalization rules.

Email addresses must be trimmed and converted to lowercase
using Locale.ROOT.

### 13.2 Login validation

Login requests must contain a valid email address and a
nonempty password within the supported BCrypt input limit.

Registration password-strength requirements must not be
incorrectly applied to existing account login requests.

Invalid input must be rejected before authentication processing.

### 13.3 Duplicate email handling

The application must check whether the normalized email
address already exists.

The database unique constraint remains the final protection
against concurrent duplicate registrations.

Duplicate email responses return 409 DUPLICATE_EMAIL. AuthService recognizes PostgreSQL SQLSTATE 23505 for uk_users_email specifically; unrelated integrity failures are not misclassified. Responses must not expose SQL statements or database exception details.

Public registration may disclose account existence when
returning a duplicate-email response.

This account-enumeration trade-off must be reviewed before
production deployment.

## 14. Authorization Policy

### 14.1 Role-based access control

| Operation | STUDENT | INSTRUCTOR | ADMIN |
|---|---|---|---|
| View published courses | Allowed | Allowed | Allowed |
| Enroll in courses | Allowed | Denied | Denied |
| Manage own progress | Allowed | Denied | Denied |
| Submit assignments | Allowed | Denied | Denied |
| View own grades | Allowed | Denied | Denied |
| Manage assigned courses | Denied | Allowed | Policy-based |
| Create assignments | Denied | Allowed | Policy-based |
| Grade submissions | Denied | Allowed | Policy-based |
| Manage users | Denied | Denied | Allowed |
| Manage roles | Denied | Denied | Allowed |

These permissions are the proposed initial application policy.

Users with multiple roles receive permissions according to
their current authorized roles and applicable resource rules.

### 14.2 Resource ownership

Role-based authorization alone is insufficient.

The backend must also verify resource ownership and relationships.

Examples:

- Students may only access their own submissions and grades.
- Students may only modify their own study management records.
- Instructors may only manage courses assigned to them.
- Instructors may only grade authorized course submissions.

The authenticated user identity must be obtained from the
security context rather than trusted from request data.

### 14.3 Default-deny policy

Public endpoints must be explicitly permitted.

Protected endpoints must require appropriate authentication
and authorization.

Unclassified endpoints must not be made publicly accessible
through broad URL matching rules.

Method-level authorization is enabled through MethodSecurityConfig and the RequireStudent, RequireInstructor and RequireAdmin annotations. Role checks are tested; resource ownership remains deferred. No implicit role hierarchy is configured.

## 15. Spring Security Configuration

The implementation uses SecurityConfig, JwtConfig, PasswordEncoderConfig,
MethodSecurityConfig, CustomUserDetailsService, JwtService and
CurrentUserJwtAuthenticationConverter. AuthService performs direct password
verification with PasswordEncoder; login does not use a custom
AuthenticationManager or DaoAuthenticationProvider flow.

Spring Security's built-in bearer filter validates tokens. The converter
loads current account details and authorities and erases principal credentials.
AuthenticationFailureRoutingFilter wraps downstream authentication service
failures and delegates uncommitted responses to JwtAuthenticationEntryPoint;
committed responses are rethrown. CustomAccessDeniedHandler handles access denial.
The filter is registered in the security chain, not as a separate servlet bean.

### 15.1 Session management

The backend uses stateless HTTP session management for
access token authentication.

Authentication state must not depend on a server-side
HTTP session.

### 15.2 CORS

Cross-Origin Resource Sharing must allow only explicitly
configured frontend origins.

The default local development frontend origin is:

    http://localhost:5173

The actual frontend port must be verified during integration.

Allowed origins are comma-separated. Allowed methods are GET, POST, PUT, PATCH, DELETE and OPTIONS; allowed headers are Authorization, Content-Type and Accept. Authorization is exposed, credentials are disabled, and max age is 3600 seconds. Production origins must be configured separately.

Wildcard origins must not be used as a replacement for
an explicit production origin policy.

### 15.3 CSRF

The initial API uses bearer tokens supplied through the
Authorization header.

CSRF is disabled for the stateless bearer API. Form login, HTTP Basic and framework logout are disabled. OPTIONS requests are permitted subject to CORS; all unlisted routes are denied.

Cookie-based authentication or refresh tokens require
a separate CSRF security review.

### 15.4 Logout

Initial logout will remove the access token from frontend
memory and clear the frontend authentication state.

Client-side logout does not invalidate an already-issued
access token.

A copied token may remain usable until expiration unless
the account or its permissions are changed.

Immediate token revocation requires an additional
server-side mechanism.

## 16. Implemented Package Structure

```text
com.learnspace.lms/
├── config/
│   ├── JwtConfig.java
│   ├── MethodSecurityConfig.java
│   ├── PasswordEncoderConfig.java
│   └── SecurityConfig.java
├── controller/AuthController.java
├── dto/
│   ├── auth/ (AuthResponse, LoginRequest, RegisterRequest, UserResponse)
│   └── error/ (ApiErrorResponse, FieldValidationError)
├── exception/ (DuplicateEmailException, GlobalExceptionHandler, ResourceNotFoundException)
├── security/
│   ├── AuthenticationFailureRoutingFilter.java
│   ├── CurrentUserJwtAuthenticationConverter.java
│   ├── CustomAccessDeniedHandler.java
│   ├── CustomUserDetails.java
│   ├── CustomUserDetailsService.java
│   ├── JwtAuthenticationEntryPoint.java
│   ├── JwtService.java
│   └── authorization/ (RequireAdmin, RequireInstructor, RequireStudent)
├── service/AuthService.java
├── validation/ (PasswordValidator, ValidPassword)
├── entity/ (14 entities and UserRoleId)
├── enums/ (6 enums)
├── repository/ (14 repositories)
└── LmsApplication.java
```

The inventory contains 63 production Java sources. No separate JwtProperties
or UserMapper class is required by the current implementation.

## 17. Database Integration

### 17.1 Existing tables

Authentication will use the existing tables:

- users
- roles
- user_roles

### 17.2 Existing repositories

UserRepository provides:

- findByEmail
- existsByEmail
- findByEmailAndActiveTrue

RoleRepository provides:

- findByName
- existsByName

UserRoleRepository provides:

- findAllByUser_Id
- findAllByRole_Id
- existsByUser_IdAndRole_Id
- existsByUser_IdAndRole_Name

### 17.3 Transaction management

Registration must execute within a transaction.

Role retrieval must account for lazy-loaded relationships.

User and role information must be converted into security
objects or response DTOs within an appropriate persistence
context.

### 17.4 Database migration policy

No additional database migration is currently required for
the initial access-token authentication implementation.

Future refresh-token storage, password recovery, email
verification, and token revocation may require additional
database tables or columns.

Existing Flyway migrations must not be modified after
successful application.

New schema changes must use new migration versions.

## 18. Configuration and Secret Management

Application secrets must be supplied through environment
variables or an approved secret management mechanism.

### 18.1 Existing database variables

| Variable | Purpose |
|---|---|
| DB_URL | Development database connection URL |
| DB_USERNAME | Development database username |
| DB_PASSWORD | Development database password |
| TEST_DB_USERNAME | Integration test database username |
| TEST_DB_PASSWORD | Integration test database password |

### 18.2 Implemented security variables

| Variable | Purpose |
|---|---|
| JWT_SECRET | Required Base64-encoded random 32-byte signing key |
| TEST_JWT_SECRET | Separate required test signing key |
| JWT_CLOCK_SKEW | Default 30s; maximum 60s |
| JWT_ISSUER | Expected token issuer |
| JWT_AUDIENCE | Expected token audience |
| JWT_ACCESS_TOKEN_TTL | Access token lifetime |
| CORS_ALLOWED_ORIGINS | Explicit allowed frontend origins |

JWT_SECRET must decode to exactly 32 bytes of cryptographically
random key material.

Missing or invalid signing keys must cause secure startup
failure rather than falling back to an insecure default.

Production, development, and testing environments must use
separate signing keys.

Never reuse test keys in production. Separate property names support isolation, but the application cannot detect intentional reuse of identical key material. Test issuer and audience are learnspace-lms-test and learnspace-api-test.

## 19. API Error Handling

| HTTP status | Meaning |
|---|---|
| 200 | Successful login or retrieval |
| 201 | Successful registration |
| 400 | Invalid request |
| 401 | Authentication required or failed |
| 403 | Insufficient authorization |
| 404 | Resource not found |
| 409 | Duplicate email or resource conflict |
| 405 | Method not allowed where MVC dispatch permits |
| 415 | Unsupported media type |
| 429 | Planned rate limiting; not implemented |
| 500 | Unexpected server error |

The application uses a seven-field ApiErrorResponse for handled errors.

Example:

    {
      "timestamp": "2026-12-19T10:00:00Z",
      "status": 401,
      "error": "Unauthorized",
      "code": "INVALID_CREDENTIALS",
      "message": "Invalid email or password",
      "path": "/api/v1/auth/login",
      "fieldErrors": []
    }

Error responses must not expose:

- Passwords.
- Password hashes.
- Access tokens.
- JWT signing keys.
- SQL statements.
- Internal stack traces.
- Database credentials.

Handled authentication and controller errors use the same DTO and Cache-Control: no-store. Validation errors contain safe field/message pairs without rejected values. Request paths omit query strings. Missing credentials use a Bearer challenge; invalid tokens use Bearer error="invalid_token". Authentication infrastructure failures return 500 without a challenge. The entry point supports invalid_request 400, but filter-chain reachability is not established. CORS rejection and other framework/container errors may differ.

Explicit handler logs contain exception types, not messages or causes. Main and test properties disable detailed request logging and error details and set Hibernate SQL/bind/extract log levels to WARN. Direct handler leakage tests passed; production-wide logging is not verified.

## 20. Security Threats and Mitigation

| Threat | Proposed mitigation |
|---|---|
| Plaintext password exposure | BCrypt password hashing |
| Password guessing | Rate limiting before production |
| SQL injection | Parameterized repository queries |
| Token tampering | JWT signature validation |
| Expired token usage | Expiration validation |
| Token substitution | Issuer and audience validation |
| Privilege escalation | Server-controlled role assignment |
| Unauthorized resource access | Resource ownership checks |
| Inactive account access | Current account verification |
| Stale role permissions | Current authority verification |
| Duplicate registration | Database uniqueness constraint |
| Credential leakage | Environment-based secret management |
| Sensitive response exposure | Dedicated response DTOs |
| Cross-origin misuse | Explicit CORS configuration |
| Token theft through XSS | In-memory tokens and frontend XSS prevention |
| Token replay | Short token lifetime and HTTPS |
| Account enumeration | Generic login failure responses |

In-memory token storage reduces persistent token exposure
but does not eliminate the risk of active XSS attacks.

Short-lived JWTs reduce replay exposure but do not provide
complete replay prevention.

## 21. Security Testing Strategy

The authentication implementation must preserve the existing
90 backend integration tests.

The following subsections retain the test strategy. They are not a claim that every planned scenario has a dedicated passing test. Concurrent duplicate handling is simulated in service tests; real concurrent registration and resource ownership require further verification.

### 21.1 Registration testing

- Successful student registration.
- Email normalization.
- Password hashing.
- Automatic STUDENT role assignment.
- Duplicate email rejection.
- Concurrent duplicate registration.
- Invalid email rejection.
- Missing field rejection.
- Password length validation.
- BCrypt UTF-8 byte-limit validation.
- Privilege escalation prevention.
- Transaction rollback after registration failure.

### 21.2 Login testing

- Successful login.
- Incorrect password rejection.
- Unknown email rejection.
- Inactive account rejection.
- Email normalization.
- Generic authentication failure responses.
- Valid JWT generation.
- Invalid stored password hash handling.

### 21.3 JWT testing

- Valid token acceptance.
- Invalid signature rejection.
- Expired token rejection.
- Malformed token rejection.
- Incorrect issuer rejection.
- Incorrect audience rejection.
- Unsupported algorithm rejection.
- Missing required claim rejection.
- Invalid subject rejection.
- Clock skew validation.

### 21.4 Authorization testing

- Public endpoint access.
- Unauthenticated protected endpoint rejection.
- Student authority verification.
- Instructor authority verification.
- Administrator authority verification.
- Insufficient role rejection.
- Resource ownership enforcement (deferred).
- Deactivated account token rejection.
- Removed role enforcement.
- Deleted account token rejection.

### 21.5 Security configuration testing

- CORS allowed-origin verification.
- CORS disallowed-origin verification.
- Stateless authentication verification.
- Password hash exclusion from responses.
- Authentication error response verification.
- Missing or invalid signing key rejection.

### 21.6 Test environment

Security integration tests must use:

    learnspace_lms_test

The development database must not be used for destructive
integration testing.

Test fixtures must use isolated transactions or explicitly
controlled cleanup.

### 21.7 Verified local results

On 2026-12-19, `./mvnw.cmd -o clean verify` completed successfully on Windows in 36.128 seconds. Surefire XML reports independently confirmed 27 executed test classes, 482 tests, zero failures, errors or skips. The 90 baseline tests are included in this total; 392 additional tests are present. The build compiled 63 production and 28 test sources and packaged the application. PostgreSQL 18.6, schema version 12, 12 Flyway migrations and 14 repositories were verified.

The eight log leakage tests use synthetic markers and direct handlers. They do not prove absence of leakage throughout the HTTP stack or production infrastructure. Functional test pass rate is not measured line or branch coverage. Mockito dynamic-agent and deprecated API warnings remain non-blocking.

## 22. Continuous Integration

The existing Backend CI workflow requires a separate test-only JWT key. Generate a random 32-byte Base64 key per CI job, mask it, and export TEST_JWT_SECRET for Maven. The workflow update and remote execution remain pending.

Workflow location:

    .github/workflows/backend-ci.yml

The CI workflow must:

1. Configure Java 21.
2. Provision PostgreSQL.
3. Initialize the dedicated test database through Flyway.
4. Configure test-only security settings.
5. Compile the backend.
6. Execute existing repository integration tests.
7. Execute authentication and security tests.
8. Package the application.
9. Upload test reports.

Actual production credentials must not be used in CI.

Both frontend and backend CI workflows must pass before
merging the authentication implementation into develop.

## 23. Implementation Roadmap

| Stage | Implementation task |
|---|---|
| 1 | Authentication requirements and architecture |
| 2 | Git branch and security dependencies |
| 3 | Authentication DTOs and validation |
| 4 | BCrypt password encoding |
| 5 | Custom UserDetailsService |
| 6 | JWT generation and validation |
| 7 | Bearer authentication and current authority conversion |
| 8 | Spring Security configuration |
| 9 | Authentication service |
| 10 | Registration and login REST APIs |
| 11 | Role-based access control |
| 12 | Global exception handling |
| 13 | Authentication and security testing |
| 14 | Documentation and CI verification |
| 15 | Git commit, push and merge |

Stages 1–13 are locally complete. Stage 14 is in progress; stage 15 is pending.

The feature branch is:

    feature/authentication-security

The merge target is:

    develop

## 24. Initial Implementation Limitations

The initial implementation does not include:

- Completed frontend authentication integration or persistent browser login.
- Production-wide logging verification or measured source coverage.
- Refresh token rotation.
- Immediate server-side token revocation.
- Email verification.
- Password recovery.
- Multi-factor authentication.
- External identity provider integration.
- Complete administrative user management.

Resource ownership authorization will be implemented alongside
the corresponding protected application services.

Authentication rate limiting must be implemented and tested
before public production deployment.

The initial authentication implementation must not be
considered production-ready solely because its tests pass.

## 25. Future Enhancements

Future security enhancements may include:

- Secure refresh-token rotation.
- Refresh-token reuse detection.
- Server-side token revocation.
- Email verification.
- Password reset workflows.
- Multi-factor authentication.
- Authentication audit logging.
- Distributed rate limiting.
- Signing key rotation.
- External identity provider integration.
- Security monitoring and alerting.
- Dependency vulnerability scanning.
- Production penetration testing.

## 26. Acceptance Criteria

Phase 7 acceptance criteria are retained below. Local implementation and regression criteria have passed; documentation installation, remote CI and merge are pending:

- Student registration works correctly.
- Passwords are securely encoded.
- Duplicate registrations are controlled.
- Login produces valid signed access tokens.
- Invalid and expired tokens are rejected.
- Protected endpoints enforce authentication.
- Role-based authorization is verified.
- Inactive accounts cannot access protected endpoints.
- Current role changes are enforced.
- Sensitive information is excluded from responses.
- Existing 90 integration tests continue to pass.
- New authentication and security tests pass.
- Database integrity remains preserved.
- Backend and frontend CI workflows pass.
- Implementation documentation is updated.
- Changes are merged successfully into develop.

Production readiness requires additional security controls
and deployment-specific verification.

## 27. Conclusion

The implemented LearnSpace LMS backend authentication architecture
extends the existing backend persistence foundation using
Spring Security, BCrypt password hashing, JWT access tokens,
and role-based authorization.

The implementation prioritizes secure credential handling,
transactional registration, controlled role assignment,
current account verification, and automated testing.

Local verification is complete with 482 passing tests. CI verification, documentation installation and merge remain pending. Production deployment requires the additional controls listed above.

Implementation changes remain on the dedicated authentication feature branch pending CI and merge into develop.