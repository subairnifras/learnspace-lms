package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Module;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ModuleRepository extends JpaRepository<Module, Long> {

    List<Module> findAllByCourse_IdOrderBySortOrderAsc(
            Long courseId
    );

    Optional<Module> findByIdAndCourse_Id(
            Long id,
            Long courseId
    );

    Optional<Module> findByCourse_IdAndSortOrder(
            Long courseId,
            int sortOrder
    );

    boolean existsByCourse_IdAndSortOrder(
            Long courseId,
            int sortOrder
    );

    long countByCourse_Id(Long courseId);
}