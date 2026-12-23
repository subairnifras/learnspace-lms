package com.learnspace.lms.mapper;

import com.learnspace.lms.entity.Assignment;
import com.learnspace.lms.entity.Course;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import static com.learnspace.lms.enums.AssignmentStatus.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AssignmentMapperTest {
    private static final Instant DUE = Instant.parse("2030-01-01T00:00:00.123456Z");
    private final AssignmentMapper mapper = new AssignmentMapper();
    private Assignment assignment;

    @BeforeEach
    void setup() {
        Course course = mock(Course.class);
        when(course.getId()).thenReturn(101L);
        when(course.getCourseCode()).thenReturn("SE101");
        when(course.getTitle()).thenReturn("Engineering");
        assignment = new Assignment(course, "Brief", DUE, new BigDecimal("25.50"));
        ReflectionTestUtils.setField(assignment, "id", 501L);
        ReflectionTestUtils.setField(assignment, "createdAt", DUE.minusSeconds(60));
        ReflectionTestUtils.setField(assignment, "updatedAt", DUE.minusSeconds(30));
    }

    @Test
    void statusUsesCallerTimeAndClosesAtEquality() {
        assertEquals(DRAFT, mapper.toResponse(assignment, DUE.plusSeconds(1)).status());
        assignment.setPublished(true);
        for (long micros : new long[]{-1, 0, 1}) {
            var now = DUE.plusNanos(micros * 1000);
            var expected = micros < 0 ? OPEN : CLOSED;
            assertEquals(expected, mapper.toSummaryResponse(assignment, now).status());
            assertEquals(expected, mapper.toResponse(assignment, now).status());
        }
        assignment.setDueAt(DUE.plusSeconds(1));
        assertEquals(OPEN, mapper.toResponse(assignment, DUE).status());
    }

    @Test
    void mapsBriefAndCourseMetadata() {
        assignment.setDescription("Description");
        assignment.setInstructions("Instructions");
        var detail = mapper.toResponse(assignment, DUE);
        assertEquals(501L, detail.id());
        assertEquals(101L, detail.courseId());
        assertEquals("SE101", detail.courseCode());
        assertEquals("Engineering", detail.courseTitle());
        assertEquals("Brief", detail.title());
        assertEquals("Description", detail.description());
        assertEquals("Instructions", detail.instructions());
        assertEquals(DUE.minusSeconds(60), detail.createdAt());
        assertEquals(DUE.minusSeconds(30), detail.updatedAt());
        assertFalse(detail.published());
    }

    @Test
    void exactJsonAllowlistsAndExplicitNulls() {
        var json = JsonMapper.builder().build();
        var summary = json.valueToTree(mapper.toSummaryResponse(assignment, DUE));
        var detail = json.valueToTree(mapper.toResponse(assignment, DUE));
        var fields = new HashSet<>(Set.of("id", "courseId", "courseCode", "courseTitle", "title",
                "dueAt", "maxMarks", "published", "status", "createdAt", "updatedAt"));
        assertEquals(fields, new HashSet<>(summary.propertyNames()));
        fields.add("description");
        fields.add("instructions");
        assertEquals(fields, new HashSet<>(detail.propertyNames()));
        assertTrue(detail.get("description").isNull());
        assertTrue(detail.get("instructions").isNull());
        assertTrue(detail.get("maxMarks").isNumber());
        assertEquals(25.5, detail.get("maxMarks").doubleValue());
        assertEquals(DUE.toString(), detail.get("dueAt").asString());
        assertEquals("DRAFT", detail.get("status").asString());
    }

    @Test
    void rejectsMissingContextAndInvalidIdentity() {
        assertThrows(NullPointerException.class, () -> mapper.toResponse(assignment, null));
        ReflectionTestUtils.setField(assignment, "id", 0L);
        assertThrows(IllegalArgumentException.class, () -> mapper.toSummaryResponse(assignment, DUE));
    }
}
