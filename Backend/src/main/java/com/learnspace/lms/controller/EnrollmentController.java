package com.learnspace.lms.controller;

import com.learnspace.lms.dto.common.PageResponse;
import com.learnspace.lms.dto.enrollment.EnrollmentResponse;
import com.learnspace.lms.dto.enrollment.EnrollmentSummaryResponse;
import com.learnspace.lms.exception.InvalidRequestException;
import com.learnspace.lms.security.authorization.RequireAdmin;
import com.learnspace.lms.security.authorization.RequireStudent;
import com.learnspace.lms.service.EnrollmentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URI;

import static com.learnspace.lms.controller.CourseHttpInput.*;

@RestController
@RequestMapping("/api/v1")
public class EnrollmentController {

    private final EnrollmentService service;

    public EnrollmentController(EnrollmentService service) {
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
    @PostMapping("/courses/{courseId}/enroll")
    public ResponseEntity<EnrollmentResponse> enroll(@PathVariable String courseId,
            @RequestParam MultiValueMap<String, String> params) {
        noFilters(params);
        var result = service.enroll(id("courseId", courseId));
        return ResponseEntity.created(URI.create("/api/v1/enrollments/" + result.id())).body(result);
    }

    @RequireStudent
    @GetMapping("/enrollments/my")
    public PageResponse<EnrollmentSummaryResponse> history(@RequestParam MultiValueMap<String, String> params) {
        var q = EnrollmentListQuery.parse(params, "search");
        return service.getMyEnrollments(q.status(), q.search(), q.page(), q.size(), q.sortBy(), q.direction());
    }

    @PreAuthorize("hasAnyRole('STUDENT','INSTRUCTOR','ADMIN')")
    @GetMapping("/enrollments/{enrollmentId}")
    public EnrollmentResponse detail(@PathVariable String enrollmentId,
            @RequestParam MultiValueMap<String, String> params) {
        noFilters(params);
        return service.getEnrollment(id("enrollmentId", enrollmentId));
    }

    @RequireStudent
    @PostMapping("/enrollments/{enrollmentId}/cancel")
    public EnrollmentResponse cancel(@PathVariable String enrollmentId,
            @RequestParam MultiValueMap<String, String> params) {
        noFilters(params);
        return service.cancel(id("enrollmentId", enrollmentId));
    }

    @RequireStudent
    @PostMapping("/enrollments/{enrollmentId}/reactivate")
    public EnrollmentResponse reactivate(@PathVariable String enrollmentId,
            @RequestParam MultiValueMap<String, String> params) {
        noFilters(params);
        return service.reactivate(id("enrollmentId", enrollmentId));
    }

    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @GetMapping("/courses/{courseId}/enrollments")
    public PageResponse<EnrollmentSummaryResponse> roster(@PathVariable String courseId,
            @RequestParam MultiValueMap<String, String> params) {
        var q = EnrollmentListQuery.parse(params);
        return service.getCourseEnrollments(id("courseId", courseId), q.status(), q.page(), q.size(),
                q.sortBy(), q.direction());
    }

    @RequireAdmin
    @GetMapping("/admin/enrollments")
    public PageResponse<EnrollmentSummaryResponse> admin(@RequestParam MultiValueMap<String, String> params) {
        var q = EnrollmentListQuery.parse(params, "search", "studentId", "courseId", "instructorId");
        return service.getAdminEnrollments(q.studentId(), q.courseId(), q.instructorId(), q.status(),
                q.search(), q.page(), q.size(), q.sortBy(), q.direction());
    }

    @RequireStudent
    @GetMapping("/courses/{courseId}/enrollment")
    public EnrollmentResponse lookup(@PathVariable String courseId,
            @RequestParam MultiValueMap<String, String> params) {
        noFilters(params);
        return service.getMyEnrollment(id("courseId", courseId));
    }
}
