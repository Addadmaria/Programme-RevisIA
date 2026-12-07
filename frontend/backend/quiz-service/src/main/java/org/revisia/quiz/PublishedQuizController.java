package org.revisia.quiz;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/quizzes")
public class PublishedQuizController {
    private final QuizService service;
    public PublishedQuizController(QuizService service) { this.service = service; }
    @GetMapping public List<QuizDtos.PublishedSummary> list() { return service.published(); }
    @GetMapping("/{id}") public QuizDtos.StudentQuiz get(@PathVariable String id) { return service.student(id); }
}
