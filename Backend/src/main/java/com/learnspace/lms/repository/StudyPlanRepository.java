package com.learnspace.lms.repository;

import com.learnspace.lms.entity.StudyPlan;
import com.learnspace.lms.enums.StudyPlanStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface StudyPlanRepository
        extends JpaRepository<StudyPlan, Long> {

    Optional<StudyPlan> findByIdAndStudent_Id(
            Long id,
            Long studentId
    );

    List<StudyPlan> findAllByStudent_IdOrderByPlannedDateAsc(
            Long studentId
    );

    List<StudyPlan> findAllByStudent_IdAndStatusOrderByPlannedDateAsc(
            Long studentId,
            StudyPlanStatus status
    );

    List<StudyPlan> findAllByStudent_IdAndCourse_IdOrderByPlannedDateAsc(
            Long studentId,
            Long courseId
    );

    List<StudyPlan> findAllByStudent_IdAndPlannedDateOrderByIdAsc(
            Long studentId,
            LocalDate plannedDate
    );

    List<StudyPlan> findAllByStudent_IdAndPlannedDateBetweenOrderByPlannedDateAsc(
            Long studentId,
            LocalDate startDate,
            LocalDate endDate
    );

    List<StudyPlan> findAllByStudent_IdAndCourseIsNullOrderByPlannedDateAsc(
            Long studentId
    );

    long countByStudent_Id(Long studentId);

    long countByStudent_IdAndStatus(
            Long studentId,
            StudyPlanStatus status
    );

    long countByStudent_IdAndPlannedDate(
            Long studentId,
            LocalDate plannedDate
    );
}