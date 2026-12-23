package com.learnspace.lms.controller;

import com.learnspace.lms.dto.assignment.AssignmentResponse;
import com.learnspace.lms.dto.assignment.AssignmentSummaryResponse;
import com.learnspace.lms.dto.common.PageResponse;
import com.learnspace.lms.exception.InvalidRequestException;
import com.learnspace.lms.security.authorization.RequireAdmin;
import com.learnspace.lms.security.authorization.RequireInstructor;
import com.learnspace.lms.security.authorization.RequireStudent;
import com.learnspace.lms.service.AssignmentService;
import com.learnspace.lms.validation.RequestDtoValidator;
import com.learnspace.lms.validation.json.AssignmentRequestParser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.MultiValueMap;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;

import static com.learnspace.lms.controller.CourseHttpInput.*;

@RestController
@RequestMapping("/api/v1")
public class AssignmentController {
    private static final String COURSE = "/courses/{courseId}/assignments";
    private static final String DETAIL = COURSE + "/{assignmentId}";
    private static final String READ = "hasAnyRole('STUDENT','INSTRUCTOR','ADMIN')";

    private final AssignmentService service;
    private final RequestDtoValidator validator;

    public AssignmentController(AssignmentService service, RequestDtoValidator validator) {
        this.service = service;
        this.validator = validator;
    }

    @ModelAttribute
    public void checkRequest(HttpServletRequest request, HttpServletResponse response)
            throws IOException, HttpMediaTypeNotSupportedException {
        response.setHeader("Cache-Control", "no-store");
        String route = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        boolean create = "POST".equals(request.getMethod()) && ("/api/v1" + COURSE).equals(route);
        if (create || "PATCH".equals(request.getMethod())) {
            var type = MediaType.parseMediaType(request.getContentType());
            if (!MediaType.APPLICATION_JSON.equalsTypeAndSubtype(type)
                    || (type.getCharset() != null && !StandardCharsets.UTF_8.equals(type.getCharset()))) {
                throw new HttpMediaTypeNotSupportedException("Expected UTF-8 application/json");
            }
        } else if (request.getContentLengthLong() > 0 || request.getInputStream().read() != -1) {
            throw new InvalidRequestException();
        }
        if (!"GET".equals(request.getMethod()) || ("/api/v1" + DETAIL).equals(route)) {
            if (!request.getParameterMap().isEmpty()) {
                throw invalid("request", "Query parameters are not allowed");
            }
        }
    }

    @RequireInstructor
    @PostMapping(value = COURSE, consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AssignmentResponse> create(@PathVariable String courseId, @RequestBody byte[] body) {
        long course = id("courseId", courseId);
        var request = validator.validate(AssignmentRequestParser.parseCreate(json(body)));
        var result = service.createAssignment(course, request);
        return ResponseEntity.created(URI.create("/api/v1/courses/" + course + "/assignments/" + result.id()))
                .body(result);
    }

    @PreAuthorize(READ)
    @GetMapping(COURSE)
    public PageResponse<AssignmentSummaryResponse> list(@PathVariable String courseId,
            @RequestParam MultiValueMap<String, String> params) {
        return service.getCourseAssignments(id("courseId", courseId), params);
    }

    @PreAuthorize(READ)
    @GetMapping(DETAIL)
    public AssignmentResponse detail(@PathVariable String courseId, @PathVariable String assignmentId) {
        return service.getAssignment(id("courseId", courseId), id("assignmentId", assignmentId));
    }

    @RequireInstructor
    @PatchMapping(value = DETAIL, consumes = MediaType.APPLICATION_JSON_VALUE)
    public AssignmentResponse update(@PathVariable String courseId, @PathVariable String assignmentId,
                                     @RequestBody byte[] body) {
        return service.updateAssignment(id("courseId", courseId), id("assignmentId", assignmentId),
                validator.validate(AssignmentRequestParser.parseUpdate(json(body))));
    }

    @RequireInstructor
    @DeleteMapping(DETAIL)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String courseId, @PathVariable String assignmentId) {
        service.deleteAssignment(id("courseId", courseId), id("assignmentId", assignmentId));
    }

    @RequireInstructor
    @PostMapping(DETAIL + "/publish")
    public AssignmentResponse publish(@PathVariable String courseId, @PathVariable String assignmentId) {
        return service.publishAssignment(id("courseId", courseId), id("assignmentId", assignmentId));
    }

    @RequireInstructor
    @PostMapping(DETAIL + "/unpublish")
    public AssignmentResponse unpublish(@PathVariable String courseId, @PathVariable String assignmentId) {
        return service.unpublishAssignment(id("courseId", courseId), id("assignmentId", assignmentId));
    }

    @RequireStudent
    @GetMapping("/assignments/my")
    public PageResponse<AssignmentSummaryResponse> my(@RequestParam MultiValueMap<String, String> params) {
        return service.getMyAssignments(params);
    }

    @RequireStudent
    @GetMapping("/assignments/upcoming")
    public PageResponse<AssignmentSummaryResponse> upcoming(@RequestParam MultiValueMap<String, String> params) {
        return service.getUpcomingAssignments(params);
    }

    @RequireAdmin
    @GetMapping("/admin/assignments")
    public PageResponse<AssignmentSummaryResponse> admin(@RequestParam MultiValueMap<String, String> params) {
        return service.getAdminAssignments(params);
    }
}
