package com.learnspace.lms.controller;

import com.learnspace.lms.dto.lesson.LessonResponse;
import com.learnspace.lms.dto.lesson.LessonSummaryResponse;
import com.learnspace.lms.security.authorization.RequireInstructor;
import com.learnspace.lms.service.LessonService;
import com.learnspace.lms.validation.json.LessonRequestParser;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.learnspace.lms.controller.CourseHttpInput.*;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@RestController
@RequestMapping("/api/v1/courses/{courseId}/modules/{moduleId}/lessons")
public class LessonController {

    private final LessonService service;

    public LessonController(LessonService service) {
        this.service = service;
    }

    @GetMapping
    public List<LessonSummaryResponse> getLessons(
            @PathVariable String courseId,
            @PathVariable String moduleId) {
        return service.getLessons(id("courseId", courseId), id("moduleId", moduleId));
    }

    @GetMapping("/{lessonId}")
    public LessonResponse getLesson(
            @PathVariable String courseId,
            @PathVariable String moduleId,
            @PathVariable String lessonId) {
        return service.getLesson(id("courseId", courseId), id("moduleId", moduleId), id("lessonId", lessonId));
    }

    @RequireInstructor
    @PostMapping(consumes = APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public LessonResponse createLesson(
            @PathVariable String courseId,
            @PathVariable String moduleId,
            @RequestBody byte[] body) {
        var request = LessonRequestParser.parseCreate(json(body));
        return service.createLesson(id("courseId", courseId), id("moduleId", moduleId), request);
    }

    @RequireInstructor
    @PatchMapping(value = "/{lessonId}", consumes = APPLICATION_JSON_VALUE)
    public LessonResponse updateLesson(
            @PathVariable String courseId,
            @PathVariable String moduleId,
            @PathVariable String lessonId,
            @RequestBody byte[] body) {
        var request = LessonRequestParser.parseUpdate(json(body));
        return service.updateLesson(id("courseId", courseId), id("moduleId", moduleId), id("lessonId", lessonId), request);
    }

    @RequireInstructor
    @DeleteMapping("/{lessonId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLesson(
            @PathVariable String courseId,
            @PathVariable String moduleId,
            @PathVariable String lessonId,
            @RequestBody(required = false) byte[] body) {
        requireEmpty(body);
        service.deleteLesson(id("courseId", courseId), id("moduleId", moduleId), id("lessonId", lessonId));
    }

    @RequireInstructor
    @PostMapping("/{lessonId}/publish")
    public LessonResponse publishLesson(
            @PathVariable String courseId,
            @PathVariable String moduleId,
            @PathVariable String lessonId,
            @RequestBody(required = false) byte[] body) {
        requireEmpty(body);
        return service.publishLesson(id("courseId", courseId), id("moduleId", moduleId), id("lessonId", lessonId));
    }

    @RequireInstructor
    @PostMapping("/{lessonId}/unpublish")
    public LessonResponse unpublishLesson(
            @PathVariable String courseId,
            @PathVariable String moduleId,
            @PathVariable String lessonId,
            @RequestBody(required = false) byte[] body) {
        requireEmpty(body);
        return service.unpublishLesson(id("courseId", courseId), id("moduleId", moduleId), id("lessonId", lessonId));
    }
}
