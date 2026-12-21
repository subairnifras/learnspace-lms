package com.learnspace.lms.controller;

import com.learnspace.lms.dto.course.CourseResponse;
import com.learnspace.lms.dto.common.PageResponse;
import com.learnspace.lms.dto.course.CourseSummaryResponse;
import com.learnspace.lms.security.authorization.RequireAdmin;
import com.learnspace.lms.security.authorization.RequireStudent;
import org.springframework.util.MultiValueMap;
import com.learnspace.lms.security.authorization.RequireInstructor;
import com.learnspace.lms.service.CourseService;
import com.learnspace.lms.validation.json.CourseRequestParser;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import static com.learnspace.lms.controller.CourseHttpInput.*;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@RestController
@RequestMapping("/api/v1")
public class CourseController {

    private final CourseService service;

    public CourseController(CourseService service) {
        this.service = service;
    }

    @GetMapping("/courses")
    public PageResponse<CourseSummaryResponse> catalog(@RequestParam MultiValueMap<String, String> params) {
        var q = CourseListQuery.parse(params);
        return service.getCatalog(q.search(), q.page(), q.size(), q.sortBy(), q.direction());
    }

    @RequireInstructor
    @GetMapping("/courses/my")
    public PageResponse<CourseSummaryResponse> myCourses(@RequestParam MultiValueMap<String, String> params) {
        var q = CourseListQuery.parse(params, "status");
        return service.getMyCourses(q.status(), q.search(), q.page(), q.size(), q.sortBy(), q.direction());
    }

    @RequireStudent
    @GetMapping("/courses/enrolled")
    public PageResponse<CourseSummaryResponse> enrolled(@RequestParam MultiValueMap<String, String> params) {
        var q = CourseListQuery.parse(params, "enrollmentStatus");
        return service.getEnrolledCourses(q.enrollmentStatus(), q.search(), q.page(), q.size(),
                q.sortBy(), q.direction());
    }

    @RequireAdmin
    @GetMapping("/admin/courses")
    public PageResponse<CourseSummaryResponse> adminCourses(@RequestParam MultiValueMap<String, String> params) {
        var q = CourseListQuery.parse(params, "instructorId", "status");
        return service.getAdminCourses(q.instructorId(), q.status(), q.search(), q.page(), q.size(),
                q.sortBy(), q.direction());
    }

    @GetMapping("/courses/{courseId}")
    public CourseResponse getCourse(
            @PathVariable String courseId) {
        return service.getCourse(id("courseId", courseId));
    }

    @RequireInstructor
    @PostMapping(value = "/courses", consumes = APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CourseResponse createCourse(
            @RequestBody byte[] body) {
        var request = CourseRequestParser.parseCreate(json(body));
        return service.createCourse(request);
    }

    @RequireInstructor
    @PatchMapping(value = "/courses/{courseId}", consumes = APPLICATION_JSON_VALUE)
    public CourseResponse updateCourse(
            @PathVariable String courseId,
            @RequestBody byte[] body) {
        var request = CourseRequestParser.parseUpdate(json(body));
        return service.updateCourse(id("courseId", courseId), request);
    }

    @RequireInstructor
    @DeleteMapping("/courses/{courseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCourse(
            @PathVariable String courseId,
            @RequestBody(required = false) byte[] body) {
        requireEmpty(body);
        service.deleteCourse(id("courseId", courseId));
    }

    @RequireInstructor
    @PostMapping("/courses/{courseId}/publish")
    public CourseResponse publishCourse(
            @PathVariable String courseId,
            @RequestBody(required = false) byte[] body) {
        requireEmpty(body);
        return service.publishCourse(id("courseId", courseId));
    }

    @RequireInstructor
    @PostMapping("/courses/{courseId}/archive")
    public CourseResponse archiveCourse(
            @PathVariable String courseId,
            @RequestBody(required = false) byte[] body) {
        requireEmpty(body);
        return service.archiveCourse(id("courseId", courseId));
    }
}
