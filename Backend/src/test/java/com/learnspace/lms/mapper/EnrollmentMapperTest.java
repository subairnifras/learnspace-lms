package com.learnspace.lms.mapper;

import com.learnspace.lms.dto.enrollment.StudentSummaryResponse;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EnrollmentMapperTest {

    private final EnrollmentMapper mapper = new EnrollmentMapper();
    private final JsonMapper json = JsonMapper.builder().build();
    private final User student = new User("Alex", "Silva", "private@example.org", "secret");
    private final Course course = new Course(student, "SE101", "Software Engineering");
    private final Enrollment enrollment = new Enrollment(student, course);

    EnrollmentMapperTest() {
        ReflectionTestUtils.setField(student, "id", 72L);
        ReflectionTestUtils.setField(course, "id", 101L);
        ReflectionTestUtils.setField(enrollment, "id", 501L);
    }

    @Test
    void selfServiceOmitsStudentWithoutLoadingAssociation() {
        Enrollment source = spy(enrollment);
        for (Object response : List.of(mapper.toResponse(source), mapper.toSummaryResponse(source))) {
            var node = json.readTree(json.writeValueAsString(response));
            assertEquals(Set.of("id", "courseId", "courseCode", "courseTitle", "status",
                    "enrolledAt", "completedAt"), Set.copyOf(node.propertyNames()));
            assertEquals(501L, node.get("id").asLong());
            assertEquals(101L, node.get("courseId").asLong());
            assertEquals("SE101", node.get("courseCode").asString());
            assertEquals("Software Engineering", node.get("courseTitle").asString());
            assertEquals("ACTIVE", node.get("status").asString());
            assertEquals(enrollment.getEnrolledAt().toString(), node.get("enrolledAt").asString());
            assertTrue(node.get("completedAt").isNull());
        }
        verify(source, never()).getStudent();
    }

    @Test
    void oversightAndRosterExposeOnlyIdentityAndDisplayName() {
        for (Object response : List.of(mapper.toOversightResponse(enrollment, 99L),
                mapper.toRosterSummary(enrollment))) {
            String body = json.writeValueAsString(response);
            var identity = json.readTree(body).get("student");
            assertEquals(Set.of("id", "firstName", "lastName"), Set.copyOf(identity.propertyNames()));
            assertEquals(72L, identity.get("id").asLong());
            assertEquals("Alex", identity.get("firstName").asString());
            assertEquals("Silva", identity.get("lastName").asString());
            assertFalse(body.contains("private@example.org"));
            assertFalse(body.contains("secret"));
            assertFalse(response.toString().contains("Silva"));
        }
    }

    @Test
    void oversightOfOwnRecordStillOmitsStudent() {
        var response = mapper.toOversightResponse(enrollment, 72L);
        assertFalse(json.readTree(json.writeValueAsString(response)).has("student"));
        assertThrows(IllegalArgumentException.class, () -> mapper.toOversightResponse(enrollment, 0L));
    }

    @Test
    void mapsLifecycleWithoutChangingOriginalEnrollmentTime() {
        var initial = mapper.toResponse(enrollment);
        enrollment.cancel();
        assertEquals("CANCELLED", mapper.toSummaryResponse(enrollment).status().name());
        enrollment.reactivate();
        assertEquals(initial, mapper.toResponse(enrollment));
        enrollment.complete();
        var completed = mapper.toRosterSummary(enrollment);
        assertEquals(initial.enrolledAt(), completed.enrolledAt());
        assertEquals(enrollment.getCompletedAt(), completed.completedAt());
        assertEquals(new StudentSummaryResponse(72L, "Alex", "Silva"), completed.student());
    }

    @Test
    void rejectsMissingSources() {
        assertThrows(NullPointerException.class, () -> mapper.toResponse(null));
        assertThrows(NullPointerException.class, () -> mapper.toSummaryResponse(null));
        assertThrows(NullPointerException.class, () -> mapper.toStudentSummary(null));
    }
}
