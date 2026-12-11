package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Course;
import com.learnspace.lms.enums.CourseStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {

    Optional<Course> findByCourseCode(String courseCode);

    boolean existsByCourseCode(String courseCode);

    List<Course> findAllByStatus(CourseStatus status);

    List<Course> findAllByInstructor_Id(Long instructorId);

    List<Course> findAllByInstructor_IdAndStatus(
            Long instructorId,
            CourseStatus status
    );

    List<Course> findAllByStatusAndTitleContainingIgnoreCase(
            CourseStatus status,
            String title
    );

    long countByStatus(CourseStatus status);

    long countByInstructor_Id(Long instructorId);
}