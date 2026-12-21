package com.learnspace.lms.controller;

import com.learnspace.lms.dto.module.ModuleResponse;
import com.learnspace.lms.security.authorization.RequireInstructor;
import com.learnspace.lms.service.ModuleService;
import com.learnspace.lms.validation.json.ModuleRequestParser;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.learnspace.lms.controller.CourseHttpInput.*;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@RestController
@RequestMapping("/api/v1/courses/{courseId}/modules")
public class ModuleController {

    private final ModuleService service;

    public ModuleController(ModuleService service) {
        this.service = service;
    }

    @GetMapping
    public List<ModuleResponse> getModules(
            @PathVariable String courseId) {
        return service.getModules(id("courseId", courseId));
    }

    @GetMapping("/{moduleId}")
    public ModuleResponse getModule(
            @PathVariable String courseId,
            @PathVariable String moduleId) {
        return service.getModule(id("courseId", courseId), id("moduleId", moduleId));
    }

    @RequireInstructor
    @PostMapping(consumes = APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ModuleResponse createModule(
            @PathVariable String courseId,
            @RequestBody byte[] body) {
        var request = ModuleRequestParser.parseCreate(json(body));
        return service.createModule(id("courseId", courseId), request);
    }

    @RequireInstructor
    @PatchMapping(value = "/{moduleId}", consumes = APPLICATION_JSON_VALUE)
    public ModuleResponse updateModule(
            @PathVariable String courseId,
            @PathVariable String moduleId,
            @RequestBody byte[] body) {
        var request = ModuleRequestParser.parseUpdate(json(body));
        return service.updateModule(id("courseId", courseId), id("moduleId", moduleId), request);
    }

    @RequireInstructor
    @DeleteMapping("/{moduleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteModule(
            @PathVariable String courseId,
            @PathVariable String moduleId,
            @RequestBody(required = false) byte[] body) {
        requireEmpty(body);
        service.deleteModule(id("courseId", courseId), id("moduleId", moduleId));
    }
}
