package org.revisia.quiz;

import jakarta.validation.Valid;
import org.revisia.common.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/teacher/quizzes")
@PreAuthorize("hasRole('TEACHER')")
public class TeacherQuizController {
    private final QuizService service;
    public TeacherQuizController(QuizService service) { this.service = service; }
    @PostMapping @ResponseStatus(HttpStatus.ACCEPTED)
    public QuizDtos.Full create(@Valid @RequestBody QuizDtos.Create request, Authentication auth) { return service.create(CurrentUser.id(auth), request); }
    @GetMapping public List<QuizDtos.Full> list(Authentication auth) { return service.list(CurrentUser.id(auth)); }
    @GetMapping("/{id}") public QuizDtos.Full get(@PathVariable String id, Authentication auth) { return service.get(id, CurrentUser.id(auth)); }
    @PutMapping("/{id}/questions/{qid}")
    public QuizDtos.Full edit(@PathVariable String id, @PathVariable String qid, @Valid @RequestBody QuizDtos.Edit request, Authentication auth) { return service.edit(id, qid, CurrentUser.id(auth), request); }
    @PostMapping("/{id}/questions/{qid}/approve")
    public QuizDtos.Full approve(@PathVariable String id, @PathVariable String qid, Authentication auth) { return service.approve(id, qid, CurrentUser.id(auth)); }
    @DeleteMapping("/{id}/questions/{qid}")
    public QuizDtos.Full delete(@PathVariable String id, @PathVariable String qid, Authentication auth) { return service.delete(id, qid, CurrentUser.id(auth)); }
    @PostMapping("/{id}/publish") public QuizDtos.Full publish(@PathVariable String id, Authentication auth) { return service.publish(id, CurrentUser.id(auth)); }
    @PostMapping("/{id}/retry") public QuizDtos.Full retry(@PathVariable String id, Authentication auth) { return service.retry(id, CurrentUser.id(auth)); }
}
