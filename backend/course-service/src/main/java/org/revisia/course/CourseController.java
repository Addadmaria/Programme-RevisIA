package org.revisia.course;

import org.revisia.common.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

@RestController
@RequestMapping("/api/teacher/courses")
@PreAuthorize("hasRole('TEACHER')")
public class CourseController {
    private final CourseService service;
    public CourseController(CourseService service) { this.service = service; }
    @PostMapping(consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    public CourseService.Summary upload(@RequestParam("title") String title, @RequestParam("file") MultipartFile file, Authentication authentication) {
        return service.upload(CurrentUser.id(authentication), title, file);
    }
    @GetMapping public List<CourseService.Summary> list(Authentication authentication) { return service.list(CurrentUser.id(authentication)); }
}
