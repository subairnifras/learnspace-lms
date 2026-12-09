package com.learnspace.lms.repository;

import com.learnspace.lms.entity.ChecklistItem;
import com.learnspace.lms.enums.ChecklistPriority;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ChecklistItemRepository
        extends JpaRepository<ChecklistItem, Long> {

    Optional<ChecklistItem> findByIdAndStudent_Id(
            Long id,
            Long studentId
    );

    List<ChecklistItem> findAllByStudent_IdOrderByCreatedAtDesc(
            Long studentId
    );

    List<ChecklistItem> findAllByStudent_IdAndCompletedFalseOrderByDueDateAsc(
            Long studentId
    );

    List<ChecklistItem> findAllByStudent_IdAndCompletedTrueOrderByCompletedAtDesc(
            Long studentId
    );

    List<ChecklistItem> findAllByStudent_IdAndPriorityOrderByCreatedAtDesc(
            Long studentId,
            ChecklistPriority priority
    );

    List<ChecklistItem> findAllByStudent_IdAndCompletedFalseAndDueDateBeforeOrderByDueDateAsc(
            Long studentId,
            LocalDate dueDate
    );

    List<ChecklistItem> findAllByStudent_IdAndCompletedFalseAndDueDateOrderByIdAsc(
            Long studentId,
            LocalDate dueDate
    );

    long countByStudent_Id(Long studentId);

    long countByStudent_IdAndCompletedTrue(
            Long studentId
    );

    long countByStudent_IdAndCompletedFalse(
            Long studentId
    );

    long countByStudent_IdAndCompletedFalseAndDueDateBefore(
            Long studentId,
            LocalDate dueDate
    );
}