package com.learnspace.lms.validation;

import com.learnspace.lms.dto.auth.AuthResponse;
import com.learnspace.lms.dto.auth.LoginRequest;
import com.learnspace.lms.dto.auth.RegisterRequest;
import com.learnspace.lms.dto.auth.UserResponse;
import com.learnspace.lms.enums.RoleName;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for authentication DTOs and password validation.
 *
 * These tests do not require Spring Boot application startup
 * or a database connection.
 */
class AuthenticationDtoValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    private static final String VALID_PASSWORD =
            "ExamplePassword123!";

    private static final String VALID_EMAIL =
            "student@example.com";

    @BeforeAll
    static void setUpValidator() {

        validatorFactory =
                Validation.buildDefaultValidatorFactory();

        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {

        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }

    private RegisterRequest registration(String password) {

        return new RegisterRequest(
                "John",
                "Smith",
                VALID_EMAIL,
                password
        );
    }

    private LoginRequest login(String password) {

        return new LoginRequest(
                VALID_EMAIL,
                password
        );
    }

    private UserResponse sampleUser() {

        return new UserResponse(
                1L,
                "John",
                "Smith",
                VALID_EMAIL,
                Set.of(RoleName.STUDENT)
        );
    }

    private void assertValid(Object request) {

        assertTrue(
                validator.validate(request).isEmpty(),
                "Expected request to be valid"
        );
    }

    private void assertInvalidField(
            Object request,
            String fieldName) {

        boolean fieldViolation = validator.validate(request)
                .stream()
                .anyMatch(violation ->
                        violation.getPropertyPath()
                                .toString()
                                .equals(fieldName)
                );

        assertTrue(
                fieldViolation,
                "Expected validation failure for: " + fieldName
        );
    }

    // ==========================================
    // Registration validation
    // ==========================================

    @Test
    @DisplayName("AUTH-001: Valid registration request")
    void validRegistrationRequest() {

        assertValid(registration(VALID_PASSWORD));
    }

    @Test
    @DisplayName("AUTH-002: First name is required")
    void registrationRejectsBlankFirstName() {

        RegisterRequest request = new RegisterRequest(
                "   ",
                "Smith",
                VALID_EMAIL,
                VALID_PASSWORD
        );

        assertInvalidField(request, "firstName");
    }

    @Test
    @DisplayName("AUTH-003: Last name is required")
    void registrationRejectsBlankLastName() {

        RegisterRequest request = new RegisterRequest(
                "John",
                "   ",
                VALID_EMAIL,
                VALID_PASSWORD
        );

        assertInvalidField(request, "lastName");
    }

    @Test
    @DisplayName("AUTH-004: Null first name is rejected")
    void registrationRejectsNullFirstName() {

        RegisterRequest request = new RegisterRequest(
                null,
                "Smith",
                VALID_EMAIL,
                VALID_PASSWORD
        );

        assertInvalidField(request, "firstName");
    }

    @Test
    @DisplayName("AUTH-005: First name maximum length")
    void registrationRejectsOversizedFirstName() {

        RegisterRequest request = new RegisterRequest(
                "A".repeat(101),
                "Smith",
                VALID_EMAIL,
                VALID_PASSWORD
        );

        assertInvalidField(request, "firstName");
    }

    @Test
    @DisplayName("AUTH-006: Last name maximum length")
    void registrationRejectsOversizedLastName() {

        RegisterRequest request = new RegisterRequest(
                "John",
                "A".repeat(101),
                VALID_EMAIL,
                VALID_PASSWORD
        );

        assertInvalidField(request, "lastName");
    }

    @Test
    @DisplayName("AUTH-007: Maximum valid name lengths")
    void registrationAcceptsMaximumNameLengths() {

        RegisterRequest request = new RegisterRequest(
                "A".repeat(100),
                "B".repeat(100),
                VALID_EMAIL,
                VALID_PASSWORD
        );

        assertValid(request);
    }

    @Test
    @DisplayName("AUTH-008: Email is required")
    void registrationRejectsBlankEmail() {

        RegisterRequest request = new RegisterRequest(
                "John",
                "Smith",
                "",
                VALID_PASSWORD
        );

        assertInvalidField(request, "email");
    }

    @Test
    @DisplayName("AUTH-009: Invalid email is rejected")
    void registrationRejectsInvalidEmail() {

        RegisterRequest request = new RegisterRequest(
                "John",
                "Smith",
                "invalid-email",
                VALID_PASSWORD
        );

        assertInvalidField(request, "email");
    }

    @Test
    @DisplayName("AUTH-010: Email maximum length")
    void registrationRejectsOversizedEmail() {

        RegisterRequest request = new RegisterRequest(
                "John",
                "Smith",
                "a".repeat(256) + "@example.com",
                VALID_PASSWORD
        );

        assertInvalidField(request, "email");
    }

    @Test
    @DisplayName("AUTH-011: Registration name normalization")
    void registrationNormalizesNames() {

        RegisterRequest request = new RegisterRequest(
                "  John  ",
                "  Smith  ",
                VALID_EMAIL,
                VALID_PASSWORD
        );

        assertEquals("John", request.firstName());
        assertEquals("Smith", request.lastName());

        assertValid(request);
    }

    @Test
    @DisplayName("AUTH-012: Registration email normalization")
    void registrationNormalizesEmail() {

        RegisterRequest request = new RegisterRequest(
                "John",
                "Smith",
                "  STUDENT@EXAMPLE.COM  ",
                VALID_PASSWORD
        );

        assertEquals(VALID_EMAIL, request.email());

        assertValid(request);
    }

    // ==========================================
    // Registration password validation
    // ==========================================

    @Test
    @DisplayName("AUTH-013: Null registration password")
    void registrationRejectsNullPassword() {

        assertInvalidField(
                registration(null),
                "password"
        );
    }

    @Test
    @DisplayName("AUTH-014: Empty registration password")
    void registrationRejectsEmptyPassword() {

        assertInvalidField(
                registration(""),
                "password"
        );
    }

    @Test
    @DisplayName("AUTH-015: Registration minimum password length")
    void registrationRejectsShortPassword() {

        assertInvalidField(
                registration("a".repeat(11)),
                "password"
        );
    }

    @Test
    @DisplayName("AUTH-016: Registration minimum length boundary")
    void registrationAcceptsTwelveCodePoints() {

        assertValid(
                registration("a".repeat(12))
        );
    }

    @Test
    @DisplayName("AUTH-017: Registration accepts 72 ASCII bytes")
    void registrationAcceptsMaximumAsciiPassword() {

        assertValid(
                registration("a".repeat(72))
        );
    }

    @Test
    @DisplayName("AUTH-018: Registration rejects 73 ASCII bytes")
    void registrationRejectsOversizedAsciiPassword() {

        assertInvalidField(
                registration("a".repeat(73)),
                "password"
        );
    }

    @Test
    @DisplayName("AUTH-019: Registration accepts 72 Tamil UTF-8 bytes")
    void registrationAcceptsTamilPasswordBoundary() {

        String password = "\u0B85".repeat(24);

        assertValid(registration(password));
    }

    @Test
    @DisplayName("AUTH-020: Registration rejects 75 Tamil UTF-8 bytes")
    void registrationRejectsOversizedTamilPassword() {

        String password = "\u0B85".repeat(25);

        assertInvalidField(
                registration(password),
                "password"
        );
    }

    @Test
    @DisplayName("AUTH-021: Registration accepts 72 emoji UTF-8 bytes")
    void registRRkUSs6V3Eu6gxjGDbGzcS99F5WyKtggsw() {

        String password = "\uD83D\uDE00".repeat(18);

        assertValid(registration(password));
    }

    @Test
    @DisplayName("AUTH-022: Registration rejects 76 emoji UTF-8 bytes")
    void registrationRejectsOversizedEmojiPassword() {

        String password = "\uD83D\uDE00".repeat(19);

        assertInvalidField(
                registration(password),
                "password"
        );
    }

    @Test
    @DisplayName("AUTH-023: Unicode code point minimum")
    void registrationCountsUnicodeCodePoints() {

        String password = "\uD83D\uDE00".repeat(11);

        assertInvalidField(
                registration(password),
                "password"
        );
    }

    @Test
    @DisplayName("AUTH-024: Malformed Unicode password")
    void registrationRejectsMalformedUnicode() {

        String password = "a".repeat(12) + "\uD800";

        assertInvalidField(
                registration(password),
                "password"
        );
    }

    @Test
    @DisplayName("AUTH-025: Registration preserves original password")
    void registrationPreservesOriginalPassword() {

        String password = "  ExamplePassword123!  ";

        RegisterRequest request = registration(password);

        assertEquals(password, request.password());

        assertValid(request);
    }

    // ==========================================
    // Login validation
    // ==========================================

    @Test
    @DisplayName("AUTH-026: Valid login request")
    void validLoginRequest() {

        assertValid(login(VALID_PASSWORD));
    }

    @Test
    @DisplayName("AUTH-027: Login email normalization")
    void loginNormalizesEmail() {

        LoginRequest request = new LoginRequest(
                "  STUDENT@EXAMPLE.COM  ",
                VALID_PASSWORD
        );

        assertEquals(VALID_EMAIL, request.email());

        assertValid(request);
    }

    @Test
    @DisplayName("AUTH-028: Login rejects blank email")
    void loginRejectsBlankEmail() {

        LoginRequest request = new LoginRequest(
                "",
                VALID_PASSWORD
        );

        assertInvalidField(request, "email");
    }

    @Test
    @DisplayName("AUTH-029: Login rejects invalid email")
    void loginRejectsInvalidEmail() {

        LoginRequest request = new LoginRequest(
                "invalid-email",
                VALID_PASSWORD
        );

        assertInvalidField(request, "email");
    }

    @Test
    @DisplayName("AUTH-030: Login rejects null password")
    void loginRejectsNullPassword() {

        assertInvalidField(
                login(null),
                "password"
        );
    }

    @Test
    @DisplayName("AUTH-031: Login rejects empty password")
    void loginRejectsEmptyPassword() {

        assertInvalidField(
                login(""),
                "password"
        );
    }

    @Test
    @DisplayName("AUTH-032: Login accepts existing short passwords")
    void loginAcceptsShortPassword() {

        assertValid(login("a"));
    }

    @Test
    @DisplayName("AUTH-033: Login accepts 72 UTF-8 bytes")
    void loginAcceptsMaximumPasswordLength() {

        assertValid(login("a".repeat(72)));
    }

    @Test
    @DisplayName("AUTH-034: Login rejects 73 UTF-8 bytes")
    void loginRejectsOversizedPassword() {

        assertInvalidField(
                login("a".repeat(73)),
                "password"
        );
    }

    @Test
    @DisplayName("AUTH-035: Login rejects oversized Unicode password")
    void loginRejectsOversizedUnicodePassword() {

        assertInvalidField(
                login("\uD83D\uDE00".repeat(19)),
                "password"
        );
    }

    @Test
    @DisplayName("AUTH-036: Login rejects malformed Unicode")
    void loginRejectsMalformedUnicode() {

        assertInvalidField(
                login("\uD800"),
                "password"
        );
    }

    @Test
    @DisplayName("AUTH-037: Login preserves original password")
    void loginPreservesPassword() {

        String password = "  ExistingPassword  ";

        LoginRequest request = login(password);

        assertEquals(password, request.password());

        assertValid(request);
    }

    // ==========================================
    // Sensitive information protection
    // ==========================================

    @Test
    @DisplayName("AUTH-038: Registration logging protection")
    void registrationToStringDoesNotExposeCredentials() {

        RegisterRequest request =
                registration(VALID_PASSWORD);

        assertFalse(
                request.toString().contains(VALID_PASSWORD)
        );

        assertFalse(
                request.toString().contains(VALID_EMAIL)
        );

        assertEquals(
                "RegisterRequest[REDACTED]",
                request.toString()
        );
    }

    @Test
    @DisplayName("AUTH-039: Login logging protection")
    void loginToStringDoesNotExposeCredentials() {

        LoginRequest request = login(VALID_PASSWORD);

        assertFalse(
                request.toString().contains(VALID_PASSWORD)
        );

        assertFalse(
                request.toString().contains(VALID_EMAIL)
        );

        assertEquals(
                "LoginRequest[REDACTED]",
                request.toString()
        );
    }

    @Test
    @DisplayName("AUTH-040: User response logging protection")
    void userResponseToStringDoesNotExposePersonalData() {

        UserResponse response = sampleUser();

        assertFalse(
                response.toString().contains(VALID_EMAIL)
        );

        assertEquals(
                "UserResponse[REDACTED]",
                response.toString()
        );
    }

    @Test
    @DisplayName("AUTH-041: Authentication token logging protection")
    void authRMh4hfsi84LdbS4uS3jaSaNccc8kartkDJ() {

        String token = "example-test-access-token";

        AuthResponse response = new AuthResponse(
                token,
                900,
                sampleUser()
        );

        assertFalse(
                response.toString().contains(token)
        );

        assertEquals(
                "AuthResponse[REDACTED]",
                response.toString()
        );
    }

    // ==========================================
    // User response validation
    // ==========================================

    @Test
    @DisplayName("AUTH-042: User response field mapping")
    void userResponseContainsExpectedFields() {

        UserResponse response = sampleUser();

        assertEquals(1L, response.id());
        assertEquals("John", response.firstName());
        assertEquals("Smith", response.lastName());
        assertEquals(VALID_EMAIL, response.email());

        assertEquals(
                Set.of(RoleName.STUDENT),
                response.roles()
        );
    }

    @Test
    @DisplayName("AUTH-043: User response defensive role copy")
    void userResponseCopiesRoleCollection() {

        Set<RoleName> originalRoles = new HashSet<>();

        originalRoles.add(RoleName.STUDENT);

        UserResponse response = new UserResponse(
                1L,
                "John",
                "Smith",
                VALID_EMAIL,
                originalRoles
        );

        originalRoles.add(RoleName.ADMIN);

        assertEquals(
                Set.of(RoleName.STUDENT),
                response.roles()
        );
    }

    @Test
    @DisplayName("AUTH-044: User response roles are immutable")
    void userResponseRolesAreImmutable() {

        UserResponse response = sampleUser();

        assertThrows(
                UnsupportedOperationException.class,
                () -> response.roles().add(RoleName.ADMIN)
        );
    }

    // ==========================================
    // Authentication response validation
    // ==========================================

    @Test
    @DisplayName("AUTH-045: Valid authentication response")
    void validAuthenticationResponse() {

        UserResponse user = sampleUser();

        AuthResponse response = new AuthResponse(
                "example-test-access-token",
                900,
                user
        );

        assertEquals(
                "example-test-access-token",
                response.accessToken()
        );

        assertEquals("Bearer", response.tokenType());
        assertEquals(900L, response.expiresIn());
        assertEquals(user, response.user());
    }

    @Test
    @DisplayName("AUTH-046: Authentication rejects null token")
    void authResponseRejectsNullToken() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new AuthResponse(
                        null,
                        900,
                        sampleUser()
                )
        );
    }

    @Test
    @DisplayName("AUTH-047: Authentication rejects blank token")
    void authResponseRejectsBlankToken() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new AuthResponse(
                        "   ",
                        900,
                        sampleUser()
                )
        );
    }

    @Test
    @DisplayName("AUTH-048: Authentication rejects invalid token type")
    void authResponseRejectsUnsupportedTokenType() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new AuthResponse(
                        "example-test-access-token",
                        "Basic",
                        900,
                        sampleUser()
                )
        );
    }

    @Test
    @DisplayName("AUTH-049: Authentication rejects zero expiration")
    void authResponseRejectsZeroExpiration() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new AuthResponse(
                        "example-test-access-token",
                        0,
                        sampleUser()
                )
        );
    }

    @Test
    @DisplayName("AUTH-050: Authentication rejects negative expiration")
    void authResponseRejectsNegativeExpiration() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new AuthResponse(
                        "example-test-access-token",
                        -1,
                        sampleUser()
                )
        );
    }

    @Test
    @DisplayName("AUTH-051: Authentication rejects null user")
    void authResponseRejectsNullUser() {

        assertThrows(
                NullPointerException.class,
                () -> new AuthResponse(
                        "example-test-access-token",
                        900,
                        null
                )
        );
    }
}
