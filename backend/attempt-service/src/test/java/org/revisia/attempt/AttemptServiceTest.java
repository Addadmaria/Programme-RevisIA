package org.revisia.attempt;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.revisia.attempt.TestFixtures.*;

class AttemptServiceTest {
    private AttemptRepository repository;
    private QuizGateway gateway;
    private AttemptStore store;
    private AttemptService service;

    @BeforeEach
    void setUp() {
        repository = mock(AttemptRepository.class);
        gateway = mock(QuizGateway.class);
        store = mock(AttemptStore.class);
        service = new AttemptService(repository, gateway, store);
    }

    @Test
    void anotherStudentCannotReadResultsOrExplanations() {
        QuizAttempt attempt = attempt("student-1", 0);
        when(repository.findById(attempt.getId())).thenReturn(Optional.of(attempt));
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> service.result("student-2", attempt.getId())).getStatusCode().value());
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> service.approvedExplanation("student-2", attempt.getId(), "q0")).getStatusCode().value());
    }

    @Test
    void explanationComesFromSavedApprovalAndOnlyForAnIncorrectAnswer() {
        QuizAttempt attempt = attempt("student-1", 0);
        when(repository.findById(attempt.getId())).thenReturn(Optional.of(attempt));
        assertEquals("Explication validée 0", service.approvedExplanation("student-1", attempt.getId(), "q0"));
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> service.approvedExplanation("student-1", attempt.getId(), "q1")).getStatusCode().value());
        verifyNoInteractions(gateway);
    }

    @Test
    void dashboardRequiresTheTeacherWhoOwnsTheQuizBeforeReadingAttempts() {
        when(gateway.grading("quiz-1")).thenReturn(quiz());
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> service.dashboard("other-teacher", "quiz-1")).getStatusCode().value());
        verifyNoInteractions(repository);
    }

    @Test
    void submissionUsesServerCorrectionAndPersistsSnapshot() {
        when(gateway.grading("quiz-1")).thenReturn(quiz());
        when(store.saveAndView(any(QuizAttempt.class))).thenAnswer(call -> ((QuizAttempt) call.getArgument(0)).view());
        var result = service.submit("student-1", answers(0, 4));
        assertEquals(12.0, result.grade20());
        assertEquals(3, result.score());
        assertEquals(0, result.answers().get(0).correctIndex());
        verify(store).saveAndView(argThat(value -> value.getStudentId().equals("student-1")
                && value.getAnswers().get(0).getExplanation().equals("Explication validée 0")));
    }

    @Test
    void historyIsQueriedForCurrentStudentOnly() {
        when(repository.findByStudentIdOrderBySubmittedAtDesc("student-1")).thenReturn(List.of(attempt("student-1")));
        assertEquals(1, service.history("student-1").size());
        verify(repository).findByStudentIdOrderBySubmittedAtDesc("student-1");
    }
}
