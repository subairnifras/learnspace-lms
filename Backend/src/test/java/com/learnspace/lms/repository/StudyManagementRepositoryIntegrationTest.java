package com.learnspace.lms.repository;

import com.learnspace.lms.entity.CalendarEvent;
import com.learnspace.lms.entity.ChecklistItem;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Role;
import com.learnspace.lms.entity.StudyPlan;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.entity.UserRole;

import com.learnspace.lms.enums.CalendarEventType;
import com.learnspace.lms.enums.ChecklistPriority;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.enums.StudyPlanStatus;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class StudyManagementRepositoryIntegrationTest
        extends AbstractRepositoryIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CalendarEventRepository calendarEventRepository;

    @Autowired
    private StudyPlanRepository studyPlanRepository;

    @Autowired
    private ChecklistItemRepository checklistItemRepository;

    // Test fixture helpers

    private User createUser(RoleName roleName) {

        User user = userRepository.saveAndFlush(
                new User(
                        "Integration",
                        roleName.name(),
                        "study-" + UUID.randomUUID()
                                + "@example.test",
                        "test-password-hash"
                )
        );

        Role role = roleRepository
                .findByName(roleName)
                .orElseThrow();

        userRoleRepository.saveAndFlush(
                new UserRole(user, role)
        );

        return user;
    }

    private User createStudent() {
        return createUser(RoleName.STUDENT);
    }

    private Course createCourse() {

        User instructor = createUser(
                RoleName.INSTRUCTOR
        );

        Course course = new Course(
                instructor,
                "IT-" + UUID.randomUUID(),
                "Study Management Test Course"
        );

        course.setStatus(CourseStatus.PUBLISHED);

        return courseRepository.saveAndFlush(course);
    }

    private CalendarEvent createEvent(
            User user,
            String title,
            CalendarEventType type,
            Instant startAt
    ) {

        CalendarEvent event = new CalendarEvent(
                user,
                title,
                startAt,
                startAt.plus(1, ChronoUnit.HOURS)
        );

        event.setEventType(type);

        return calendarEventRepository
                .saveAndFlush(event);
    }

    private StudyPlan createPlan(
            User student,
            Course course,
            String title,
            LocalDate plannedDate
    ) {

        return studyPlanRepository.saveAndFlush(
                new StudyPlan(
                        student,
                        course,
                        title,
                        plannedDate
                )
        );
    }

    private ChecklistItem createItem(
            User student,
            String title,
            LocalDate dueDate
    ) {

        ChecklistItem item = new ChecklistItem(
                student,
                title
        );

        item.setDueDate(dueDate);

        return checklistItemRepository
                .saveAndFlush(item);
    }

    // ==========================================
    // CALENDAR EVENT TESTS
    // ==========================================

    // IT067
    @Test
    void shouldCreateAndRetrieveCalendarEvent() {

        User student = createStudent();

        CalendarEvent event = createEvent(
                student,
                "Java Study Session",
                CalendarEventType.STUDY,
                Instant.now().plus(1, ChronoUnit.DAYS)
        );

        Long eventId = event.getId();
        Long studentId = student.getId();

        flushAndClear();

        CalendarEvent retrieved = calendarEventRepository
                .findByIdAndUser_Id(eventId, studentId)
                .orElseThrow();

        assertEquals(
                "Java Study Session",
                retrieved.getTitle()
        );

        assertEquals(
                CalendarEventType.STUDY,
                retrieved.getEventType()
        );

        assertEquals(
                studentId,
                retrieved.getUser().getId()
        );

        assertNotNull(retrieved.getStartAt());
        assertNotNull(retrieved.getEndAt());
        assertNotNull(retrieved.getCreatedAt());
        assertNotNull(retrieved.getUpdatedAt());
    }

    // IT068
    @Test
    void shouldUpdateCalendarEvent() {

        User student = createStudent();

        CalendarEvent event = createEvent(
                student,
                "Original Event",
                CalendarEventType.PERSONAL,
                Instant.now()
        );

        Long eventId = event.getId();

        Instant newStart = Instant.now()
                .plus(2, ChronoUnit.DAYS)
                .truncatedTo(ChronoUnit.SECONDS);

        Instant newEnd = newStart.plus(
                2,
                ChronoUnit.HOURS
        );

        event.setTitle("Updated Exam Event");
        event.setDescription("Prepare for examination");
        event.setEventType(CalendarEventType.EXAM);
        event.updateSchedule(newStart, newEnd);

        calendarEventRepository.saveAndFlush(event);

        flushAndClear();

        CalendarEvent retrieved = calendarEventRepository
                .findById(eventId)
                .orElseThrow();

        assertEquals(
                "Updated Exam Event",
                retrieved.getTitle()
        );

        assertEquals(
                "Prepare for examination",
                retrieved.getDescription()
        );

        assertEquals(
                CalendarEventType.EXAM,
                retrieved.getEventType()
        );

        assertEquals(newStart, retrieved.getStartAt());
        assertEquals(newEnd, retrieved.getEndAt());
    }

    // IT069
    @Test
    void shouldRejectInvalidCalendarSchedule() {

        User student = createStudent();

        Instant start = Instant.now();

        Instant invalidEnd = start.minus(
                1,
                ChronoUnit.HOURS
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new CalendarEvent(
                        student,
                        "Invalid Event",
                        start,
                        invalidEnd
                )
        );
    }

    // IT070
    @Test
    void shouldFilterCalendarEventsByType() {

        User student = createStudent();

        Instant now = Instant.now();

        createEvent(
                student,
                "Study Event",
                CalendarEventType.STUDY,
                now.plus(1, ChronoUnit.DAYS)
        );

        createEvent(
                student,
                "Exam Event",
                CalendarEventType.EXAM,
                now.plus(2, ChronoUnit.DAYS)
        );

        createEvent(
                student,
                "Personal Event",
                CalendarEventType.PERSONAL,
                now.plus(3, ChronoUnit.DAYS)
        );

        Long studentId = student.getId();

        flushAndClear();

        assertEquals(
                3L,
                calendarEventRepository.countByUser_Id(
                        studentId
                )
        );

        assertEquals(
                1L,
                calendarEventRepository
                        .countByUser_IdAndEventType(
                                studentId,
                                CalendarEventType.EXAM
                        )
        );

        List<CalendarEvent> exams =
                calendarEventRepository
                        .findAllByUser_IdAndEventTypeOrderByStartAtAsc(
                                studentId,
                                CalendarEventType.EXAM
                        );

        assertEquals(1, exams.size());

        assertEquals(
                "Exam Event",
                exams.getFirst().getTitle()
        );
    }

    // IT071
    @Test
    void shouldRetrieveCalendarEventsWithinDateRange() {

        User student = createStudent();

        Instant rangeStart = Instant.now()
                .truncatedTo(ChronoUnit.SECONDS);

        Instant rangeEnd = rangeStart.plus(
                7,
                ChronoUnit.DAYS
        );

        createEvent(
                student,
                "Past Event",
                CalendarEventType.PERSONAL,
                rangeStart.minus(1, ChronoUnit.DAYS)
        );

        createEvent(
                student,
                "Start Boundary",
                CalendarEventType.STUDY,
                rangeStart
        );

        createEvent(
                student,
                "Upcoming Exam",
                CalendarEventType.EXAM,
                rangeStart.plus(3, ChronoUnit.DAYS)
        );

        createEvent(
                student,
                "End Boundary",
                CalendarEventType.OTHER,
                rangeEnd
        );

        Long studentId = student.getId();

        flushAndClear();

        List<CalendarEvent> events =
                calendarEventRepository
                        .findAllByUser_IdAndStartAtGreaterThanEqualAndStartAtLessThanOrderByStartAtAsc(
                                studentId,
                                rangeStart,
                                rangeEnd
                        );

        assertEquals(2, events.size());

        assertEquals(
                "Start Boundary",
                events.get(0).getTitle()
        );

        assertEquals(
                "Upcoming Exam",
                events.get(1).getTitle()
        );

        assertEquals(
                3,
                calendarEventRepository
                        .findAllByUser_IdAndStartAtGreaterThanEqualOrderByStartAtAsc(
                                studentId,
                                rangeStart
                        )
                        .size()
        );

        assertEquals(
                4,
                calendarEventRepository
                        .findAllByUser_IdOrderByStartAtAsc(
                                studentId
                        )
                        .size()
        );
    }

    // IT072
    @Test
    void shouldDeleteCalendarEventWithoutDeletingUser() {

        User student = createStudent();

        CalendarEvent event = createEvent(
                student,
                "Temporary Event",
                CalendarEventType.PERSONAL,
                Instant.now()
        );

        Long eventId = event.getId();
        Long studentId = student.getId();

        calendarEventRepository.delete(event);

        flushAndClear();

        assertFalse(
                calendarEventRepository.existsById(eventId)
        );

        assertTrue(
                userRepository.existsById(studentId)
        );
    }

    // ==========================================
    // STUDY PLAN TESTS
    // ==========================================

    // IT073
    @Test
    void shouldCreateStudyPlanWithCourse() {

        User student = createStudent();

        Course course = createCourse();

        LocalDate plannedDate = LocalDate.now()
                .plusDays(1);

        StudyPlan plan = createPlan(
                student,
                course,
                "Study Java Programming",
                plannedDate
        );

        Long planId = plan.getId();
        Long studentId = student.getId();
        Long courseId = course.getId();

        flushAndClear();

        StudyPlan retrieved = studyPlanRepository
                .findByIdAndStudent_Id(planId, studentId)
                .orElseThrow();

        assertEquals(
                "Study Java Programming",
                retrieved.getTitle()
        );

        assertEquals(
                courseId,
                retrieved.getCourse().getId()
        );

        assertEquals(
                studentId,
                retrieved.getStudent().getId()
        );

        assertEquals(
                plannedDate,
                retrieved.getPlannedDate()
        );

        assertEquals(
                StudyPlanStatus.PENDING,
                retrieved.getStatus()
        );

        assertEquals(
                30,
                retrieved.getDurationMinutes()
        );

        assertNotNull(retrieved.getCreatedAt());
        assertNotNull(retrieved.getUpdatedAt());
    }

    // IT074
    @Test
    void shouldCreateIndependentStudyPlan() {

        User student = createStudent();

        StudyPlan plan = createPlan(
                student,
                null,
                "Personal Revision",
                LocalDate.now()
        );

        Long planId = plan.getId();
        Long studentId = student.getId();

        flushAndClear();

        StudyPlan retrieved = studyPlanRepository
                .findById(planId)
                .orElseThrow();

        assertNull(retrieved.getCourse());

        assertEquals(
                1,
                studyPlanRepository
                        .findAllByStudent_IdAndCourseIsNullOrderByPlannedDateAsc(
                                studentId
                        )
                        .size()
        );
    }

    // IT075
    @Test
    void shouldUpdateStudyPlan() {

        User student = createStudent();

        StudyPlan plan = createPlan(
                student,
                null,
                "Original Plan",
                LocalDate.now()
        );

        Long planId = plan.getId();

        LocalDate newDate = LocalDate.now()
                .plusDays(3);

        plan.setTitle("Updated Study Plan");
        plan.setDescription("Revise database design");
        plan.setPlannedDate(newDate);
        plan.setDurationMinutes(90);
        plan.setStatus(StudyPlanStatus.IN_PROGRESS);

        studyPlanRepository.saveAndFlush(plan);

        flushAndClear();

        StudyPlan retrieved = studyPlanRepository
                .findById(planId)
                .orElseThrow();

        assertEquals(
                "Updated Study Plan",
                retrieved.getTitle()
        );

        assertEquals(
                "Revise database design",
                retrieved.getDescription()
        );

        assertEquals(
                newDate,
                retrieved.getPlannedDate()
        );

        assertEquals(
                90,
                retrieved.getDurationMinutes()
        );

        assertEquals(
                StudyPlanStatus.IN_PROGRESS,
                retrieved.getStatus()
        );
    }

    // IT076
    @Test
    void shouldRejectInvalidStudyDuration() {

        User student = createStudent();

        StudyPlan plan = createPlan(
                student,
                null,
                "Duration Test",
                LocalDate.now()
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> plan.setDurationMinutes(0)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> plan.setDurationMinutes(-30)
        );

        assertEquals(
                30,
                plan.getDurationMinutes()
        );
    }

    // IT077
    @Test
    void shouldCompleteStudyPlan() {

        User student = createStudent();

        StudyPlan plan = createPlan(
                student,
                null,
                "Complete Revision",
                LocalDate.now()
        );

        Long planId = plan.getId();

        plan.setStatus(StudyPlanStatus.COMPLETED);

        studyPlanRepository.saveAndFlush(plan);

        flushAndClear();

        StudyPlan retrieved = studyPlanRepository
                .findById(planId)
                .orElseThrow();

        assertTrue(retrieved.isCompleted());

        assertEquals(
                StudyPlanStatus.COMPLETED,
                retrieved.getStatus()
        );
    }

    // IT078
    @Test
    void shouldFilterStudyPlansByDateAndStatus() {

        User student = createStudent();

        LocalDate today = LocalDate.now();

        createPlan(
                student,
                null,
                "Yesterday Plan",
                today.minusDays(1)
        );

        StudyPlan completed = createPlan(
                student,
                null,
                "Today Plan",
                today
        );

        completed.setStatus(
                StudyPlanStatus.COMPLETED
        );

        studyPlanRepository.saveAndFlush(completed);

        createPlan(
                student,
                null,
                "Tomorrow Plan",
                today.plusDays(1)
        );

        createPlan(
                student,
                null,
                "Later Plan",
                today.plusDays(10)
        );

        Long studentId = student.getId();

        flushAndClear();

        assertEquals(
                4L,
                studyPlanRepository
                        .countByStudent_Id(studentId)
        );

        assertEquals(
                1L,
                studyPlanRepository
                        .countByStudent_IdAndStatus(
                                studentId,
                                StudyPlanStatus.COMPLETED
                        )
        );

        assertEquals(
                1L,
                studyPlanRepository
                        .countByStudent_IdAndPlannedDate(
                                studentId,
                                today
                        )
        );

        assertEquals(
                1,
                studyPlanRepository
                        .findAllByStudent_IdAndPlannedDateOrderByIdAsc(
                                studentId,
                                today
                        )
                        .size()
        );

        List<StudyPlan> range =
                studyPlanRepository
                        .findAllByStudent_IdAndPlannedDateBetweenOrderByPlannedDateAsc(
                                studentId,
                                today,
                                today.plusDays(1)
                        );

        assertEquals(2, range.size());

        assertEquals(
                "Today Plan",
                range.get(0).getTitle()
        );

        assertEquals(
                "Tomorrow Plan",
                range.get(1).getTitle()
        );

        assertEquals(
                3,
                studyPlanRepository
                        .findAllByStudent_IdAndStatusOrderByPlannedDateAsc(
                                studentId,
                                StudyPlanStatus.PENDING
                        )
                        .size()
        );

        assertEquals(
                4,
                studyPlanRepository
                        .findAllByStudent_IdOrderByPlannedDateAsc(
                                studentId
                        )
                        .size()
        );
    }

    // IT079
    @Test
    void shouldRetrieveCourseSpecificStudyPlans() {

        User student = createStudent();

        Course courseOne = createCourse();
        Course courseTwo = createCourse();

        LocalDate today = LocalDate.now();

        createPlan(
                student,
                courseOne,
                "Course One Revision",
                today
        );

        createPlan(
                student,
                courseTwo,
                "Course Two Revision",
                today
        );

        createPlan(
                student,
                null,
                "Independent Revision",
                today
        );

        Long studentId = student.getId();
        Long courseId = courseOne.getId();

        flushAndClear();

        List<StudyPlan> plans =
                studyPlanRepository
                        .findAllByStudent_IdAndCourse_IdOrderByPlannedDateAsc(
                                studentId,
                                courseId
                        );

        assertEquals(1, plans.size());

        assertEquals(
                "Course One Revision",
                plans.getFirst().getTitle()
        );
    }

    // IT080
    @Test
    void shouldPreserveStudyPlanWhenCourseIsDeleted() {

        User student = createStudent();

        Course course = createCourse();

        StudyPlan plan = createPlan(
                student,
                course,
                "Preserved Study Plan",
                LocalDate.now()
        );

        Long planId = plan.getId();
        Long courseId = course.getId();
        Long studentId = student.getId();

        // Synchronize pending changes and detach managed entities.
        flushAndClear();

        // Delete the course directly to verify PostgreSQL's
        // ON DELETE SET NULL foreign key behavior.
        int deletedRows = jdbcTemplate.update(
                "DELETE FROM courses WHERE id = ?",
                courseId
        );

        assertEquals(1, deletedRows);

        flushAndClear();

        assertFalse(
                courseRepository.existsById(courseId)
        );

        StudyPlan retrieved = studyPlanRepository
                .findById(planId)
                .orElseThrow();

        assertNull(retrieved.getCourse());

        assertEquals(
                studentId,
                retrieved.getStudent().getId()
        );

        assertEquals(
                "Preserved Study Plan",
                retrieved.getTitle()
        );

        assertTrue(
                userRepository.existsById(studentId)
        );
    }

    // ==========================================
    // CHECKLIST ITEM TESTS
    // ==========================================

    // IT081
    @Test
    void shouldCreateAndRetrieveChecklistItem() {

        User student = createStudent();

        LocalDate dueDate = LocalDate.now()
                .plusDays(2);

        ChecklistItem item = createItem(
                student,
                "Complete Assignment",
                dueDate
        );

        Long itemId = item.getId();
        Long studentId = student.getId();

        flushAndClear();

        ChecklistItem retrieved =
                checklistItemRepository
                        .findByIdAndStudent_Id(
                                itemId,
                                studentId
                        )
                        .orElseThrow();

        assertEquals(
                "Complete Assignment",
                retrieved.getTitle()
        );

        assertEquals(
                dueDate,
                retrieved.getDueDate()
        );

        assertEquals(
                ChecklistPriority.MEDIUM,
                retrieved.getPriority()
        );

        assertFalse(retrieved.isCompleted());

        assertNull(retrieved.getCompletedAt());

        assertNotNull(retrieved.getCreatedAt());
        assertNotNull(retrieved.getUpdatedAt());
    }

    // IT082
    @Test
    void shouldUpdateChecklistItem() {

        User student = createStudent();

        ChecklistItem item = createItem(
                student,
                "Original Task",
                null
        );

        Long itemId = item.getId();

        LocalDate dueDate = LocalDate.now()
                .plusDays(1);

        item.setTitle("Updated Task");
        item.setDescription("Finish Spring Boot tests");
        item.setPriority(ChecklistPriority.HIGH);
        item.setDueDate(dueDate);

        checklistItemRepository.saveAndFlush(item);

        flushAndClear();

        ChecklistItem retrieved =
                checklistItemRepository
                        .findById(itemId)
                        .orElseThrow();

        assertEquals(
                "Updated Task",
                retrieved.getTitle()
        );

        assertEquals(
                "Finish Spring Boot tests",
                retrieved.getDescription()
        );

        assertEquals(
                ChecklistPriority.HIGH,
                retrieved.getPriority()
        );

        assertEquals(
                dueDate,
                retrieved.getDueDate()
        );
    }

    // IT083
    @Test
    void shouldCompleteChecklistItem() {

        User student = createStudent();

        ChecklistItem item = createItem(
                student,
                "Finish Revision",
                LocalDate.now()
        );

        Long itemId = item.getId();

        item.markCompleted();

        checklistItemRepository.saveAndFlush(item);

        flushAndClear();

        ChecklistItem retrieved =
                checklistItemRepository
                        .findById(itemId)
                        .orElseThrow();

        assertTrue(retrieved.isCompleted());

        assertNotNull(retrieved.getCompletedAt());
    }

    // IT084
    @Test
    void shouldReopenCompletedChecklistItem() {

        User student = createStudent();

        ChecklistItem item = createItem(
                student,
                "Reopen Task",
                LocalDate.now()
        );

        Long itemId = item.getId();

        item.markCompleted();

        checklistItemRepository.saveAndFlush(item);

        item.markIncomplete();

        checklistItemRepository.saveAndFlush(item);

        flushAndClear();

        ChecklistItem retrieved =
                checklistItemRepository
                        .findById(itemId)
                        .orElseThrow();

        assertFalse(retrieved.isCompleted());

        assertNull(retrieved.getCompletedAt());
    }

    // IT085
    @Test
    void shouldPreserveChecklistCompletionTimestamp() {

        User student = createStudent();

        ChecklistItem item = createItem(
                student,
                "Timestamp Test",
                null
        );

        item.markCompleted();

        checklistItemRepository.saveAndFlush(item);

        Long itemId = item.getId();

        flushAndClear();

        ChecklistItem retrieved =
                checklistItemRepository
                        .findById(itemId)
                        .orElseThrow();

        Instant originalCompletionTime =
                retrieved.getCompletedAt();

        retrieved.markCompleted();

        checklistItemRepository
                .saveAndFlush(retrieved);

        flushAndClear();

        ChecklistItem updated =
                checklistItemRepository
                        .findById(itemId)
                        .orElseThrow();

        assertEquals(
                originalCompletionTime,
                updated.getCompletedAt()
        );
    }

    // IT086
    @Test
    void shouldFilterChecklistItemsByPriority() {

        User student = createStudent();

        ChecklistItem high = createItem(
                student,
                "High Priority Task",
                LocalDate.now()
        );

        high.setPriority(ChecklistPriority.HIGH);

        checklistItemRepository.saveAndFlush(high);

        ChecklistItem low = createItem(
                student,
                "Low Priority Task",
                LocalDate.now()
        );

        low.setPriority(ChecklistPriority.LOW);

        checklistItemRepository.saveAndFlush(low);

        createItem(
                student,
                "Medium Priority Task",
                null
        );

        Long studentId = student.getId();

        flushAndClear();

        List<ChecklistItem> results =
                checklistItemRepository
                        .findAllByStudent_IdAndPriorityOrderByCreatedAtDesc(
                                studentId,
                                ChecklistPriority.HIGH
                        );

        assertEquals(1, results.size());

        assertEquals(
                "High Priority Task",
                results.getFirst().getTitle()
        );
    }

    // IT087
    @Test
    void shouldRetrieveOverdueAndTodayChecklistItems() {

        User student = createStudent();

        LocalDate today = LocalDate.now();

        createItem(
                student,
                "Overdue Task",
                today.minusDays(2)
        );

        createItem(
                student,
                "Today Task",
                today
        );

        createItem(
                student,
                "Future Task",
                today.plusDays(2)
        );

        createItem(
                student,
                "No Deadline Task",
                null
        );

        ChecklistItem completed = createItem(
                student,
                "Completed Past Task",
                today.minusDays(3)
        );

        completed.markCompleted();

        checklistItemRepository
                .saveAndFlush(completed);

        Long studentId = student.getId();

        flushAndClear();

        List<ChecklistItem> overdue =
                checklistItemRepository
                        .findAllByStudent_IdAndCompletedFalseAndDueDateBeforeOrderByDueDateAsc(
                                studentId,
                                today
                        );

        assertEquals(1, overdue.size());

        assertEquals(
                "Overdue Task",
                overdue.getFirst().getTitle()
        );

        assertEquals(
                1L,
                checklistItemRepository
                        .countByStudent_IdAndCompletedFalseAndDueDateBefore(
                                studentId,
                                today
                        )
        );

        List<ChecklistItem> todayItems =
                checklistItemRepository
                        .findAllByStudent_IdAndCompletedFalseAndDueDateOrderByIdAsc(
                                studentId,
                                today
                        );

        assertEquals(1, todayItems.size());

        assertEquals(
                "Today Task",
                todayItems.getFirst().getTitle()
        );
    }

    // IT088
    @Test
    void shouldCalculateChecklistCompletionPercentage() {

        User student = createStudent();

        ChecklistItem first = createItem(
                student,
                "Task One",
                null
        );

        ChecklistItem second = createItem(
                student,
                "Task Two",
                null
        );

        createItem(student, "Task Three", null);
        createItem(student, "Task Four", null);

        first.markCompleted();
        second.markCompleted();

        checklistItemRepository.saveAndFlush(first);
        checklistItemRepository.saveAndFlush(second);

        Long studentId = student.getId();

        flushAndClear();

        long total = checklistItemRepository
                .countByStudent_Id(studentId);

        long completed = checklistItemRepository
                .countByStudent_IdAndCompletedTrue(
                        studentId
                );

        long pending = checklistItemRepository
                .countByStudent_IdAndCompletedFalse(
                        studentId
                );

        assertEquals(4L, total);
        assertEquals(2L, completed);
        assertEquals(2L, pending);

        double percentage = total == 0
                ? 0.0
                : completed * 100.0 / total;

        assertEquals(
                50.0,
                percentage,
                0.001
        );

        assertEquals(
                2,
                checklistItemRepository
                        .findAllByStudent_IdAndCompletedTrueOrderByCompletedAtDesc(
                                studentId
                        )
                        .size()
        );

        assertEquals(
                2,
                checklistItemRepository
                        .findAllByStudent_IdAndCompletedFalseOrderByDueDateAsc(
                                studentId
                        )
                        .size()
        );

        assertEquals(
                4,
                checklistItemRepository
                        .findAllByStudent_IdOrderByCreatedAtDesc(
                                studentId
                        )
                        .size()
        );
    }

    // IT089
    @Test
    void shouldIsolateStudyRecordsByOwner() {

        User studentOne = createStudent();
        User studentTwo = createStudent();

        CalendarEvent event = createEvent(
                studentOne,
                "Private Calendar Event",
                CalendarEventType.PERSONAL,
                Instant.now()
        );

        StudyPlan plan = createPlan(
                studentOne,
                null,
                "Private Study Plan",
                LocalDate.now()
        );

        ChecklistItem item = createItem(
                studentOne,
                "Private Checklist Item",
                null
        );

        Long eventId = event.getId();
        Long planId = plan.getId();
        Long itemId = item.getId();
        Long ownerId = studentOne.getId();
        Long otherId = studentTwo.getId();

        flushAndClear();

        assertTrue(
                calendarEventRepository
                        .findByIdAndUser_Id(
                                eventId,
                                ownerId
                        )
                        .isPresent()
        );

        assertTrue(
                calendarEventRepository
                        .findByIdAndUser_Id(
                                eventId,
                                otherId
                        )
                        .isEmpty()
        );

        assertTrue(
                studyPlanRepository
                        .findByIdAndStudent_Id(
                                planId,
                                ownerId
                        )
                        .isPresent()
        );

        assertTrue(
                studyPlanRepository
                        .findByIdAndStudent_Id(
                                planId,
                                otherId
                        )
                        .isEmpty()
        );

        assertTrue(
                checklistItemRepository
                        .findByIdAndStudent_Id(
                                itemId,
                                ownerId
                        )
                        .isPresent()
        );

        assertTrue(
                checklistItemRepository
                        .findByIdAndStudent_Id(
                                itemId,
                                otherId
                        )
                        .isEmpty()
        );
    }

    // IT090
    @Test
    void shouldDeleteStudyRecordsWithoutDeletingStudent() {

        User student = createStudent();

        StudyPlan plan = createPlan(
                student,
                null,
                "Temporary Study Plan",
                LocalDate.now()
        );

        ChecklistItem item = createItem(
                student,
                "Temporary Checklist Item",
                null
        );

        Long planId = plan.getId();
        Long itemId = item.getId();
        Long studentId = student.getId();

        studyPlanRepository.delete(plan);

        checklistItemRepository.delete(item);

        flushAndClear();

        assertFalse(
                studyPlanRepository.existsById(planId)
        );

        assertFalse(
                checklistItemRepository.existsById(itemId)
        );

        assertTrue(
                userRepository.existsById(studentId)
        );
    }
}
