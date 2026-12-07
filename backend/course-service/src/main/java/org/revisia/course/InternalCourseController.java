package org.revisia.course;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/courses")
@PreAuthorize("hasRole('SERVICE')")
public class InternalCourseController {
    private final CourseService service;
    public InternalCourseController(CourseService service) { this.service = service; }
    @GetMapping("/{id}") public CourseService.CourseContent content(@PathVariable String id) { return service.content(id); }
}
