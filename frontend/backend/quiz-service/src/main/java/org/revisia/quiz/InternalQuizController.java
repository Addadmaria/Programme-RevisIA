package org.revisia.quiz;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/internal/quizzes")
@PreAuthorize("hasRole('SERVICE')")
public class InternalQuizController {
    private final QuizService service;
    public InternalQuizController(QuizService service) { this.service = service; }
    @GetMapping public List<QuizDtos.PublishedSummary> list() { return service.published(); }
    @GetMapping("/{id}/grading") public QuizDtos.Full grading(@PathVariable String id) { return service.grading(id); }
}
