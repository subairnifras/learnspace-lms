package com.learnspace.lms.controller;

import com.learnspace.lms.dto.common.PageResponse;
import com.learnspace.lms.dto.progress.CourseProgressResponse;
import com.learnspace.lms.dto.progress.LessonProgressResponse;
import com.learnspace.lms.dto.progress.ResumeResponse;
import com.learnspace.lms.dto.progress.StudentProgressResponse;
import com.learnspace.lms.exception.InvalidRequestException;
import com.learnspace.lms.security.authorization.RequireAdmin;
import com.learnspace.lms.security.authorization.RequireStudent;
import com.learnspace.lms.service.LessonProgressService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

import static com.learnspace.lms.controller.CourseHttpInput.*;
import static com.learnspace.lms.service.LessonProgressQueryPolicy.Listing.*;

@RestController
@RequestMapping("/api/v1")
public class LessonProgressController {

    private final LessonProgressService service;

    public LessonProgressController(LessonProgressService service) {
        this.service = service;
    }

    @ModelAttribute
    public void checkRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control", "no-store");
        // Check even GET and chunked requests without buffering an arbitrary body.
        if (request.getContentLengthLong() > 0 || request.getInputStream().read() != -1) {
            throw new InvalidRequestException();
        }
    }

    private static void noFilters(MultiValueMap<String, String> params) {
        if (!params.isEmpty()) {
            throw invalid("request", "Query parameters are not allowed");
        }
    }

    @RequireStudent
    @PostMapping("/lessons/{lessonId}/progress/access")
    public LessonProgressResponse recordAccess(@PathVariable String lessonId,
            @RequestParam MultiValueMap<String, String> params) {
        noFilters(params);
        return service.recordAccess(id("lessonId", lessonId));
    }

    @RequireStudent
    @PutMapping("/lessons/{lessonId}/progress/complete")
    public LessonProgressResponse markCompleted(@PathVariable String lessonId,
            @RequestParam MultiValueMap<String, String> params) {
        noFilters(params);
        return service.markCompleted(id("lessonId", lessonId));
    }

    @RequireStudent
    @PutMapping("/lessons/{lessonId}/progress/incomplete")
    public LessonProgressResponse markIncomplete(@PathVariable String lessonId,
            @RequestParam MultiValueMap<String, String> params) {
        noFilters(params);
        return service.markIncomplete(id("lessonId", lessonId));
    }

    @RequireStudent
    @GetMapping("/lessons/{lessonId}/progress")
    public LessonProgressResponse getLessonProgress(@PathVariable String lessonId,
            @RequestParam MultiValueMap<String, String> params) {
        noFilters(params);
        return service.getLessonProgress(id("lessonId", lessonId));
    }

    @RequireStudent
    @GetMapping("/courses/{courseId}/progress")
    public CourseProgressResponse getCourseProgress(@PathVariable String courseId,
            @RequestParam MultiValueMap<String, String> params) {
        noFilters(params);
        return service.getCourseProgress(id("courseId", courseId));
    }

    @RequireStudent
    @GetMapping("/courses/{courseId}/progress/resume")
    public ResumeResponse resumeLearning(@PathVariable String courseId,
            @RequestParam MultiValueMap<String, String> params) {
        noFilters(params);
        return service.resumeLearning(id("courseId", courseId));
    }

    @RequireStudent
    @GetMapping("/courses/{courseId}/progress/lessons")
    public PageResponse<LessonProgressResponse> breakdown(@PathVariable String courseId,
            @RequestParam MultiValueMap<String, String> params) {
        var q = LessonProgressQuery.parse(LESSONS, params);
        return service.getLessonBreakdown(id("courseId", courseId), q.state(), q.page(), q.size());
    }

    @RequireStudent
    @GetMapping("/progress/my")
    public PageResponse<CourseProgressResponse> overview(@RequestParam MultiValueMap<String, String> params) {
        var q = LessonProgressQuery.parse(MY, params);
        return service.getMyProgress(q.enrollmentStatus(), q.page(), q.size(), q.sortBy(), q.direction());
    }

    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @GetMapping("/courses/{courseId}/progress/students")
    public PageResponse<StudentProgressResponse> students(@PathVariable String courseId,
            @RequestParam MultiValueMap<String, String> params) {
        var q = LessonProgressQuery.parse(STUDENTS, params);
        return service.getCourseStudents(id("courseId", courseId), q.enrollmentStatus(),
                q.page(), q.size(), q.sortBy(), q.direction());
    }

    @RequireAdmin
    @GetMapping("/admin/progress")
    public PageResponse<StudentProgressResponse> admin(@RequestParam MultiValueMap<String, String> params) {
        var q = LessonProgressQuery.parse(ADMIN, params);
        return service.getAdminProgress(q.studentId(), q.courseId(), q.instructorId(),
                q.enrollmentStatus(), q.page(), q.size(), q.sortBy(), q.direction());
    }
}
