package com.learnspace.lms.mapper;

import com.learnspace.lms.dto.progress.ResumeResponse.Reason;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Lesson;
import com.learnspace.lms.entity.LessonProgress;
import com.learnspace.lms.entity.Module;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.EnrollmentStatus;
import com.learnspace.lms.repository.LessonProgressRepository.LessonRow;
import com.learnspace.lms.repository.LessonProgressRepository.StudentRow;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LessonProgressMapperTest {
    private final LessonProgressMapper mapper = new LessonProgressMapper();
    private final JsonMapper json = JsonMapper.builder().build();

    private LessonRow lesson(String state) {
        var row = mock(LessonRow.class);
        when(row.getCourseId()).thenReturn(101L);
        when(row.getModuleId()).thenReturn(201L);
        when(row.getLessonId()).thenReturn(301L);
        when(row.getLessonTitle()).thenReturn("Intro");
        when(row.getState()).thenReturn(state);
        return row;
    }

    @Test
    void unvisitedLessonHasExplicitNullsAndOnlyPublicFields() {
        var response = mapper.toLessonResponse(lesson("NOT_STARTED"));
        var node = json.readTree(json.writeValueAsString(response));
        assertEquals(Set.of("lessonId", "lessonTitle", "moduleId", "courseId", "state",
                "completed", "completedAt", "lastAccessedAt"), Set.copyOf(node.propertyNames()));
        assertTrue(node.get("completedAt").isNull());
        assertTrue(node.get("lastAccessedAt").isNull());
        assertFalse(node.get("completed").asBoolean());
        assertEquals("NOT_STARTED", node.get("state").asString());
        assertEquals(301L, node.get("lessonId").asLong());
    }

    @Test
    void mapsCompletedProjectionWithSeparateAccessTime() {
        var row = lesson("COMPLETED");
        when(row.getCompletedAt()).thenReturn(Instant.EPOCH);
        when(row.getLastAccessedAt()).thenReturn(Instant.EPOCH.plusSeconds(1));
        var node = json.readTree(json.writeValueAsString(mapper.toLessonResponse(row)));
        assertTrue(node.get("completed").asBoolean());
        assertEquals(Instant.EPOCH.toString(), node.get("completedAt").asString());
        assertEquals(Instant.EPOCH.plusSeconds(1).toString(), node.get("lastAccessedAt").asString());
    }

    @Test
    void mapsEntityWithoutReadingStudentOrChangingTimestamps() {
        var user = new User("Alex", "Silva", "private@example.org", "unused");
        var course = new Course(user, "SE101", "Engineering");
        var module = new Module(course, "Basics", 1);
        var lesson = new Lesson(module, "Intro", 1);
        ReflectionTestUtils.setField(course, "id", 101L);
        ReflectionTestUtils.setField(module, "id", 201L);
        ReflectionTestUtils.setField(lesson, "id", 301L);
        var progress = spy(new LessonProgress(user, lesson));
        assertFalse(mapper.toLessonResponse(progress).completed());
        progress.markCompleted();
        Instant raw = Instant.parse("2026-12-22T10:15:00.123456789Z");
        ReflectionTestUtils.setField(progress, "completedAt", raw);
        ReflectionTestUtils.setField(progress, "lastAccessedAt", raw);
        var response = mapper.toLessonResponse(progress);
        assertTrue(response.completed());
        assertEquals(Instant.parse("2026-12-22T10:15:00.123456Z"), response.completedAt());
        assertEquals(raw, progress.getCompletedAt());
        verify(progress, never()).getStudent();
    }

    @ParameterizedTest
    @EnumSource(Reason.class)
    void serializesAllResumeReasons(Reason reason) {
        LessonRow candidate = null;
        if (reason == Reason.LAST_IN_PROGRESS) {
            candidate = lesson("IN_PROGRESS");
            when(candidate.getLastAccessedAt()).thenReturn(Instant.EPOCH);
        } else if (reason == Reason.NEXT_NOT_STARTED) {
            candidate = lesson("NOT_STARTED");
        }
        var response = mapper.toResumeResponse(reason, candidate);
        var node = json.readTree(json.writeValueAsString(response));
        assertEquals(Set.of("reason", "lesson"), Set.copyOf(node.propertyNames()));
        assertEquals(reason.name(), node.get("reason").asString());
        assertEquals(candidate == null, node.get("lesson").isNull());
    }

    @Test
    void personalSummaryNeverReadsIdentityAndReportUsesOnlyPublicStudentFields() {
        var row = mock(StudentRow.class);
        when(row.getCourseId()).thenReturn(101L);
        when(row.getCourseCode()).thenReturn("SE101");
        when(row.getCourseTitle()).thenReturn("Engineering");
        when(row.getEnrollmentStatus()).thenReturn(EnrollmentStatus.ACTIVE);
        when(row.getTotalLessons()).thenReturn(3L);
        var personal = mapper.toCourseResponse(row, BigDecimal.ZERO);
        var node = json.readTree(json.writeValueAsString(personal));
        assertEquals(Set.of("courseId", "courseCode", "courseTitle", "enrollmentStatus",
                "totalLessons", "completedLessons", "progressPercent", "lastAccessedAt"),
                Set.copyOf(node.propertyNames()));
        assertTrue(node.get("lastAccessedAt").isNull());
        verify(row, never()).getStudentId();
        verify(row, never()).getFirstName();
        verify(row, never()).getLastName();

        when(row.getStudentId()).thenReturn(72L);
        when(row.getFirstName()).thenReturn("Alex");
        when(row.getLastName()).thenReturn("Silva");
        when(row.getCompletedLessons()).thenReturn(2L);
        when(row.getLastAccessedAt()).thenReturn(Instant.EPOCH);
        var report = mapper.toStudentResponse(row, new BigDecimal("66.67"));
        var body = json.readTree(json.writeValueAsString(report));
        assertEquals(Set.of("student", "progress"), Set.copyOf(body.propertyNames()));
        assertEquals(Set.of("id", "firstName", "lastName"), Set.copyOf(body.get("student").propertyNames()));
        assertEquals(72L, body.get("student").get("id").asLong());
        assertTrue(body.get("progress").get("progressPercent").isNumber());
        assertEquals(66.67, body.get("progress").get("progressPercent").asDouble());
        assertFalse(report.toString().contains("Silva"));
        verify(row, never()).getEnrollmentId();
    }

    @Test
    void rejectsUnknownProjectionState() {
        assertThrows(IllegalArgumentException.class, () -> mapper.toLessonResponse(lesson("UNKNOWN")));
    }
}
