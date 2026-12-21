package com.learnspace.lms.mapper;

import com.learnspace.lms.dto.module.ModuleResponse;
import com.learnspace.lms.entity.Module;

import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Maps module entities to API response DTOs.
 *
 * Parent course information is represented using
 * its identifier without exposing the complete entity.
 */
@Component
public final class ModuleMapper {

    /**
     * Maps a module entity to a complete module response.
     */
    public ModuleResponse toResponse(Module module) {

        Objects.requireNonNull(
                module,
                "Module is required."
        );

        Objects.requireNonNull(
                module.getCourse(),
                "Module course is required."
        );

        return new ModuleResponse(
                module.getId(),
                module.getCourse().getId(),
                module.getTitle(),
                module.getDescription(),
                module.getSortOrder(),
                module.getCreatedAt(),
                module.getUpdatedAt()
        );
    }
}