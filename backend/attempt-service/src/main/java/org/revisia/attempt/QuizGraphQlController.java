package org.revisia.attempt;

import java.util.List;
import org.revisia.common.CurrentUser;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import static org.revisia.attempt.AttemptDtos.*;

@Controller
public class QuizGraphQlController {
    private final AttemptService service;
    public QuizGraphQlController(AttemptService service) { this.service = service; }

    @QueryMapping
    @PreAuthorize("isAuthenticated()")
    public List<PublishedQuiz> publishedQuizzes() { return service.catalogue(); }

    @QueryMapping
    @PreAuthorize("hasRole('TEACHER')")
    public Dashboard dashboard(@Argument String quizId, Authentication authentication) {
        return service.dashboard(CurrentUser.id(authentication), quizId);
    }
}
