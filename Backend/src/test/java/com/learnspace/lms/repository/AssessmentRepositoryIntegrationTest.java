package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Assignment;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.Grade;
import com.learnspace.lms.entity.Role;
import com.learnspace.lms.entity.Submission;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.entity.UserRole;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.RoleName;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AssessmentRepositoryIntegrationTest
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
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private SubmissionRepository submissionRepository;

    @Autowired
    private GradeRepository gradeRepository;

    // Test fixture helpers

    private User createUser(RoleName roleName) {

        User user = userRepository.saveAndFlush(
                new User(
                        "Integration",
                        roleName.name(),
                        "assessment-" + UUID.randomUUID()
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

    private Course createCourse() {

        User instructor = createUser(
                RoleName.INSTRUCTOR
        );

        Course course = new Course(
                instructor,
                "IT-" + UUID.randomUUID(),
                "Assessment Test Course"
        );

        course.setStatus(CourseStatus.PUBLISHED);

        return courseRepository.saveAndFlush(course);
    }

    private User createEnrolledStudent(Course course) {

        User student = createUser(RoleName.STUDENT);

        enrollmentRepository.saveAndFlush(
                new Enrollment(student, course)
        );

        return student;
    }

    private Assignment createAssignment(
            Course course,
            String title,
            Instant dueAt,
            boolean published
    ) {

        Assignment assignment = new Assignment(
                course,
                title,
                dueAt,
                new BigDecimal("100.00")
        );

        assignment.setPublished(published);

        return assignmentRepository
                .saveAndFlush(assignment);
    }

    private Assignment createAssignment(Course course) {

        return createAssignment(
                course,
                "Integration Test Assignment",
                Instant.now().plus(7, ChronoUnit.DAYS),
                true
        );
    }

    private Submission createSubmission(
            Assignment assignment,
            User student
    ) {

        return submissionRepository.saveAndFlush(
                new Submission(
                        assignment,
                        student,
                        "Integration test submission",
                        null
                )
        );
    }

    private Grade createGrade(
            Submission submission,
            User instructor,
            String marks
    ) {

        return gradeRepository.saveAndFlush(
                new Grade(
                        submission,
                        instructor,
                        new BigDecimal(marks),
                        "Good work"
                )
        );
    }

    // IT049
    @Test
    void shouldCreateAndRetrieveAssignment() {

        Course course = createCourse();

        Assignment assignment = createAssignment(course);

        Long assignmentId = assignment.getId();
        Long courseId = course.getId();

        flushAndClear();

        Assignment retrieved = assignmentRepository
                .findById(assignmentId)
                .orElseThrow();

        assertEquals(
                "Integration Test Assignment",
                retrieved.getTitle()
        );

        assertEquals(
                courseId,
                retrieved.getCourse().getId()
        );

        assertEquals(
                new BigDecimal("100.00"),
                retrieved.getMaxMarks()
        );

        assertTrue(retrieved.isPublished());

        assertNotNull(retrieved.getDueAt());
        assertNotNull(retrieved.getCreatedAt());
        assertNotNull(retrieved.getUpdatedAt());
    }

    // IT050
    @Test
    void shouldUpdateAssignmentInformation() {

        Assignment assignment =
                createAssignment(createCourse());

        Long assignmentId = assignment.getId();

        assignment.setTitle("Updated Assignment");
        assignment.setDescription("Updated description");
        assignment.setInstructions("Complete all questions");
        assignment.setMaxMarks(new BigDecimal("150.00"));
        assignment.setPublished(false);

        assignmentRepository.saveAndFlush(assignment);

        flushAndClear();

        Assignment retrieved = assignmentRepository
                .findById(assignmentId)
                .orElseThrow();

        assertEquals(
                "Updated Assignment",
                retrieved.getTitle()
        );

        assertEquals(
                "Updated description",
                retrieved.getDescription()
        );

        assertEquals(
                "Complete all questions",
                retrieved.getInstructions()
        );

        assertEquals(
                new BigDecimal("150.00"),
                retrieved.getMaxMarks()
        );

        assertFalse(retrieved.isPublished());
    }

    // IT051
    @Test
    void shouldFilterPublishedAssignments() {

        Course course = createCourse();

        Instant now = Instant.now();

        Assignment published = createAssignment(
                course,
                "Published Assignment",
                now.plus(3, ChronoUnit.DAYS),
                true
        );

        Assignment unpublished = createAssignment(
                course,
                "Unpublished Assignment",
                now.plus(5, ChronoUnit.DAYS),
                false
        );

        Long courseId = course.getId();
        Long publishedId = published.getId();
        Long unpublishedId = unpublished.getId();

        flushAndClear();

        assertEquals(
                2L,
                assignmentRepository.countByCourse_Id(
                        courseId
                )
        );

        assertEquals(
                1L,
                assignmentRepository
                        .countByCourse_IdAndPublishedTrue(
                                courseId
                        )
        );

        List<Assignment> results = assignmentRepository
                .findAllByCourse_IdAndPublishedTrueOrderByDueAtAsc(
                        courseId
                );

        assertEquals(1, results.size());

        assertEquals(
                publishedId,
                results.getFirst().getId()
        );

        assertTrue(
                assignmentRepository
                        .findByIdAndCourse_Id(
                                unpublishedId,
                                courseId
                        )
                        .isPresent()
        );

        assertTrue(
                assignmentRepository
                        .findByIdAndCourse_IdAndPublishedTrue(
                                unpublishedId,
                                courseId
                        )
                        .isEmpty()
        );
    }

    // IT052
    @Test
    void shouldRetrieveAssignmentsByDeadline() {

        Course course = createCourse();

        Instant now = Instant.now();

        createAssignment(
                course,
                "Future Assignment Two",
                now.plus(5, ChronoUnit.DAYS),
                true
        );

        createAssignment(
                course,
                "Past Assignment",
                now.minus(2, ChronoUnit.DAYS),
                true
        );

        createAssignment(
                course,
                "Future Assignment One",
                now.plus(2, ChronoUnit.DAYS),
                true
        );

        Long courseId = course.getId();

        flushAndClear();

        List<Assignment> upcoming = assignmentRepository
                .findAllByCourse_IdAndPublishedTrueAndDueAtGreaterThanEqualOrderByDueAtAsc(
                        courseId,
                        now
                );

        List<Assignment> past = assignmentRepository
                .findAllByCourse_IdAndPublishedTrueAndDueAtBeforeOrderByDueAtAsc(
                        courseId,
                        now
                );

        assertEquals(2, upcoming.size());

        assertEquals(
                "Future Assignment One",
                upcoming.get(0).getTitle()
        );

        assertEquals(
                "Future Assignment Two",
                upcoming.get(1).getTitle()
        );

        assertEquals(1, past.size());

        assertEquals(
                "Past Assignment",
                past.getFirst().getTitle()
        );

        assertEquals(
                3,
                assignmentRepository
                        .findAllByCourse_IdOrderByDueAtAsc(
                                courseId
                        )
                        .size()
        );
    }

    // IT053
    @Test
    void shouldRejectInvalidAssignmentMarks() {

        Course course = createCourse();

        Assignment assignment = createAssignment(course);

        assertThrows(
                IllegalArgumentException.class,
                () -> assignment.setMaxMarks(
                        new BigDecimal("0.00")
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> assignment.setMaxMarks(
                        new BigDecimal("-10.00")
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> assignment.setMaxMarks(
                        new BigDecimal("100000.00")
                )
        );

        assertThrows(
                ArithmeticException.class,
                () -> assignment.setMaxMarks(
                        new BigDecimal("10.123")
                )
        );

        assertEquals(
                new BigDecimal("100.00"),
                assignment.getMaxMarks()
        );
    }

    // IT054
    @Test
    void shouldCreateAndRetrieveTextSubmission() {

        Course course = createCourse();

        Assignment assignment = createAssignment(course);

        User student = createEnrolledStudent(course);

        Submission submission = createSubmission(
                assignment,
                student
        );

        Long submissionId = submission.getId();
        Long assignmentId = assignment.getId();
        Long studentId = student.getId();
        Long courseId = course.getId();

        flushAndClear();

        Submission retrieved = submissionRepository
                .findById(submissionId)
                .orElseThrow();

        assertEquals(
                assignmentId,
                retrieved.getAssignment().getId()
        );

        assertEquals(
                studentId,
                retrieved.getStudent().getId()
        );

        assertEquals(
                courseId,
                retrieved.getCourse().getId()
        );

        assertEquals(
                "Integration test submission",
                retrieved.getSubmissionText()
        );

        assertNull(retrieved.getFileUrl());

        assertNotNull(retrieved.getSubmittedAt());
    }

    // IT055
    @Test
    void shouldCreateFileOnlySubmission() {

        Course course = createCourse();

        Assignment assignment = createAssignment(course);

        User student = createEnrolledStudent(course);

        Submission submission = submissionRepository
                .saveAndFlush(
                        new Submission(
                                assignment,
                                student,
                                null,
                                "https://example.test/answer.pdf"
                        )
                );

        Long submissionId = submission.getId();

        flushAndClear();

        Submission retrieved = submissionRepository
                .findById(submissionId)
                .orElseThrow();

        assertNull(retrieved.getSubmissionText());

        assertEquals(
                "https://example.test/answer.pdf",
                retrieved.getFileUrl()
        );
    }

    // IT056
    @Test
    void shouldRejectEmptySubmission() {

        Course course = createCourse();

        Assignment assignment = createAssignment(course);

        User student = createEnrolledStudent(course);

        assertThrows(
                IllegalArgumentException.class,
                () -> new Submission(
                        assignment,
                        student,
                        null,
                        null
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new Submission(
                        assignment,
                        student,
                        "   ",
                        "   "
                )
        );
    }

    // IT057
    @Test
    void shouldUpdateSubmissionContent() {

        Course course = createCourse();

        Assignment assignment = createAssignment(course);

        User student = createEnrolledStudent(course);

        Submission submission = createSubmission(
                assignment,
                student
        );

        Long submissionId = submission.getId();

        submission.updateContent(
                "Updated submission",
                "https://example.test/updated.pdf"
        );

        submissionRepository.saveAndFlush(submission);

        flushAndClear();

        Submission retrieved = submissionRepository
                .findById(submissionId)
                .orElseThrow();

        assertEquals(
                "Updated submission",
                retrieved.getSubmissionText()
        );

        assertEquals(
                "https://example.test/updated.pdf",
                retrieved.getFileUrl()
        );
    }

    // IT058
    @Test
    void shouldFindSubmissionByAssignmentAndStudent() {

        Course course = createCourse();

        Assignment assignment = createAssignment(course);

        User student = createEnrolledStudent(course);

        Submission submission = createSubmission(
                assignment,
                student
        );

        Long submissionId = submission.getId();
        Long assignmentId = assignment.getId();
        Long studentId = student.getId();

        flushAndClear();

        assertTrue(
                submissionRepository
                        .existsByAssignment_IdAndStudent_Id(
                                assignmentId,
                                studentId
                        )
        );

        Submission retrieved = submissionRepository
                .findByAssignment_IdAndStudent_Id(
                        assignmentId,
                        studentId
                )
                .orElseThrow();

        assertEquals(
                submissionId,
                retrieved.getId()
        );

        assertTrue(
                submissionRepository
                        .findByIdAndStudent_Id(
                                submissionId,
                                studentId
                        )
                        .isPresent()
        );
    }

    // IT059
    @Test
    void shouldRetrieveAndCountSubmissions() {

        Course course = createCourse();

        Assignment assignmentOne = createAssignment(course);

        Assignment assignmentTwo = createAssignment(course);

        User studentOne = createEnrolledStudent(course);

        User studentTwo = createEnrolledStudent(course);

        createSubmission(assignmentOne, studentOne);

        createSubmission(assignmentOne, studentTwo);

        createSubmission(assignmentTwo, studentOne);

        Long assignmentId = assignmentOne.getId();
        Long studentId = studentOne.getId();
        Long courseId = course.getId();

        flushAndClear();

        assertEquals(
                2L,
                submissionRepository.countByAssignment_Id(
                        assignmentId
                )
        );

        assertEquals(
                2L,
                submissionRepository.countByStudent_Id(
                        studentId
                )
        );

        assertEquals(
                2L,
                submissionRepository
                        .countByStudent_IdAndCourse_Id(
                                studentId,
                                courseId
                        )
        );

        assertEquals(
                2,
                submissionRepository
                        .findAllByAssignment_IdOrderBySubmittedAtDesc(
                                assignmentId
                        )
                        .size()
        );

        assertEquals(
                2,
                submissionRepository
                        .findAllByStudent_IdOrderBySubmittedAtDesc(
                                studentId
                        )
                        .size()
        );

        assertEquals(
                2,
                submissionRepository
                        .findAllByStudent_IdAndCourse_IdOrderBySubmittedAtDesc(
                                studentId,
                                courseId
                        )
                        .size()
        );

        assertEquals(
                3,
                submissionRepository
                        .findAllByCourse_IdOrderBySubmittedAtDesc(
                                courseId
                        )
                        .size()
        );
    }

    // IT060
    @Test
    void shouldCreateAndRetrieveGrade() {

        Course course = createCourse();

        Assignment assignment = createAssignment(course);

        User student = createEnrolledStudent(course);

        Submission submission = createSubmission(
                assignment,
                student
        );

        Grade grade = createGrade(
                submission,
                course.getInstructor(),
                "85.50"
        );

        Long gradeId = grade.getId();
        Long submissionId = submission.getId();
        Long instructorId = course.getInstructor().getId();

        flushAndClear();

        Grade retrieved = gradeRepository
                .findById(gradeId)
                .orElseThrow();

        assertEquals(
                submissionId,
                retrieved.getSubmission().getId()
        );

        assertEquals(
                instructorId,
                retrieved.getGradedBy().getId()
        );

        assertEquals(
                new BigDecimal("85.50"),
                retrieved.getMarksObtained()
        );

        assertEquals(
                "Good work",
                retrieved.getFeedback()
        );

        assertNotNull(retrieved.getGradedAt());
        assertNotNull(retrieved.getUpdatedAt());
    }

    // IT061
    @Test
    void shouldUpdateGradeAndPreserveGradedAt() {

        Course course = createCourse();

        Assignment assignment = createAssignment(course);

        User student = createEnrolledStudent(course);

        Submission submission = createSubmission(
                assignment,
                student
        );

        Grade grade = createGrade(
                submission,
                course.getInstructor(),
                "70.00"
        );

        Long gradeId = grade.getId();

        flushAndClear();

        Grade retrieved = gradeRepository
                .findById(gradeId)
                .orElseThrow();

        Instant originalGradedAt =
                retrieved.getGradedAt();

        retrieved.updateGrade(
                retrieved.getGradedBy(),
                new BigDecimal("90.00"),
                "Grade revised"
        );

        gradeRepository.saveAndFlush(retrieved);

        flushAndClear();

        Grade updated = gradeRepository
                .findById(gradeId)
                .orElseThrow();

        assertEquals(
                new BigDecimal("90.00"),
                updated.getMarksObtained()
        );

        assertEquals(
                "Grade revised",
                updated.getFeedback()
        );

        assertEquals(
                originalGradedAt,
                updated.getGradedAt()
        );
    }

    // IT062
    @Test
    void shouldRejectInvalidGradeMarks() {

        Course course = createCourse();

        Assignment assignment = createAssignment(course);

        User student = createEnrolledStudent(course);

        Submission submission = createSubmission(
                assignment,
                student
        );

        User instructor = course.getInstructor();

        assertThrows(
                IllegalArgumentException.class,
                () -> new Grade(
                        submission,
                        instructor,
                        new BigDecimal("-1.00"),
                        null
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new Grade(
                        submission,
                        instructor,
                        new BigDecimal("101.00"),
                        null
                )
        );

        assertThrows(
                ArithmeticException.class,
                () -> new Grade(
                        submission,
                        instructor,
                        new BigDecimal("80.123"),
                        null
                )
        );
    }

    // IT063
    @Test
    void shouldAcceptGradeBoundaryValues() {

        Course course = createCourse();

        Assignment assignment = createAssignment(course);

        User studentOne = createEnrolledStudent(course);

        User studentTwo = createEnrolledStudent(course);

        Grade zeroGrade = createGrade(
                createSubmission(assignment, studentOne),
                course.getInstructor(),
                "0.00"
        );

        Grade maximumGrade = createGrade(
                createSubmission(assignment, studentTwo),
                course.getInstructor(),
                "100.00"
        );

        Long zeroGradeId = zeroGrade.getId();
        Long maximumGradeId = maximumGrade.getId();

        flushAndClear();

        assertEquals(
                new BigDecimal("0.00"),
                gradeRepository.findById(zeroGradeId)
                        .orElseThrow()
                        .getMarksObtained()
        );

        assertEquals(
                new BigDecimal("100.00"),
                gradeRepository.findById(maximumGradeId)
                        .orElseThrow()
                        .getMarksObtained()
        );
    }

    // IT064
    @Test
    void shouldFindGradeBySubmission() {

        Course course = createCourse();

        Assignment assignment = createAssignment(course);

        User student = createEnrolledStudent(course);

        Submission submission = createSubmission(
                assignment,
                student
        );

        Grade grade = createGrade(
                submission,
                course.getInstructor(),
                "80.00"
        );

        Long gradeId = grade.getId();
        Long submissionId = submission.getId();

        flushAndClear();

        assertTrue(
                gradeRepository.existsBySubmission_Id(
                        submissionId
                )
        );

        assertEquals(
                gradeId,
                gradeRepository
                        .findBySubmission_Id(submissionId)
                        .orElseThrow()
                        .getId()
        );
    }

    // IT065
    @Test
    void shouldRetrieveAndCountGrades() {

        Course course = createCourse();

        Assignment assignmentOne = createAssignment(course);

        Assignment assignmentTwo = createAssignment(course);

        User studentOne = createEnrolledStudent(course);

        User studentTwo = createEnrolledStudent(course);

        User instructor = course.getInstructor();

        createGrade(
                createSubmission(assignmentOne, studentOne),
                instructor,
                "85.00"
        );

        createGrade(
                createSubmission(assignmentOne, studentTwo),
                instructor,
                "90.00"
        );

        createGrade(
                createSubmission(assignmentTwo, studentOne),
                instructor,
                "75.00"
        );

        Long studentId = studentOne.getId();
        Long assignmentId = assignmentOne.getId();
        Long courseId = course.getId();
        Long instructorId = instructor.getId();

        flushAndClear();

        assertEquals(
                2L,
                gradeRepository
                        .countBySubmission_Student_Id(
                                studentId
                        )
        );

        assertEquals(
                2L,
                gradeRepository
                        .countBySubmission_Assignment_Id(
                                assignmentId
                        )
        );

        assertEquals(
                2L,
                gradeRepository
                        .countBySubmission_Student_IdAndSubmission_Course_Id(
                                studentId,
                                courseId
                        )
        );

        assertEquals(
                2,
                gradeRepository
                        .findAllBySubmission_Student_IdOrderByGradedAtDesc(
                                studentId
                        )
                        .size()
        );

        assertEquals(
                2,
                gradeRepository
                        .findAllBySubmission_Student_IdAndSubmission_Course_IdOrderByGradedAtDesc(
                                studentId,
                                courseId
                        )
                        .size()
        );

        assertEquals(
                2,
                gradeRepository
                        .findAllBySubmission_Assignment_IdOrderByGradedAtDesc(
                                assignmentId
                        )
                        .size()
        );

        assertEquals(
                3,
                gradeRepository
                        .findAllBySubmission_Course_IdOrderByGradedAtDesc(
                                courseId
                        )
                        .size()
        );

        assertEquals(
                3,
                gradeRepository
                        .findAllByGradedBy_IdOrderByGradedAtDesc(
                                instructorId
                        )
                        .size()
        );
    }

    // IT066
    @Test
    void shouldDeleteAssessmentRecordsInSafeOrder() {

        Course course = createCourse();

        Assignment assignment = createAssignment(course);

        User student = createEnrolledStudent(course);

        Submission submission = createSubmission(
                assignment,
                student
        );

        Grade grade = createGrade(
                submission,
                course.getInstructor(),
                "80.00"
        );

        Long gradeId = grade.getId();
        Long submissionId = submission.getId();
        Long assignmentId = assignment.getId();
        Long courseId = course.getId();
        Long studentId = student.getId();

        gradeRepository.delete(grade);
        gradeRepository.flush();

        submissionRepository.delete(submission);
        submissionRepository.flush();

        assignmentRepository.delete(assignment);

        flushAndClear();

        assertFalse(gradeRepository.existsById(gradeId));

        assertFalse(
                submissionRepository.existsById(submissionId)
        );

        assertFalse(
                assignmentRepository.existsById(assignmentId)
        );

        assertTrue(courseRepository.existsById(courseId));

        assertTrue(userRepository.existsById(studentId));

        assertTrue(
                enrollmentRepository
                        .existsByStudent_IdAndCourse_Id(
                                studentId,
                                courseId
                        )
        );
    }
}