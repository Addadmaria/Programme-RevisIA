package org.revisia.quiz;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class QuizServiceTest {
    private final QuizRepository repository = mock(QuizRepository.class);
    private final CourseClient courses = mock(CourseClient.class);
    private final QuizService service = new QuizService(repository, courses);
    @Test void studentsAndGradingClientsCannotReadDrafts() {
        Quiz quiz = QuizRulesTest.draft(); when(repository.findById(quiz.getId())).thenReturn(Optional.of(quiz));
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> service.student(quiz.getId())).getStatusCode().value());
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> service.grading(quiz.getId())).getStatusCode().value());
    }
    @Test void publicProjectionNeverCarriesAnAnswerKeyOrUnrequestedExplanation() {
        Quiz quiz = QuizRulesTest.draft(); QuizRulesTest.approveAll(quiz); quiz.publish(Instant.now());
        when(repository.findById(quiz.getId())).thenReturn(Optional.of(quiz));
        QuizDtos.StudentQuiz result = service.student(quiz.getId());
        Set<String> keys = new HashSet<>();
        for (RecordComponent c : result.questions().getFirst().getClass().getRecordComponents()) keys.add(c.getName());
        assertEquals(Set.of("id", "prompt", "options"), keys);
        assertEquals(5, result.questions().size());
    }
    @Test void aTeacherCannotCreateAQuizFromSomeoneElsesCourse() {
        when(courses.get("foreign-course")).thenReturn(new CourseClient.CourseContent("foreign-course", "Cours", "owner", "Texte du cours"));
        var error = assertThrows(ResponseStatusException.class, () -> service.create("intruder", new QuizDtos.Create("foreign-course", "Titre", Difficulty.EASY, 5)));
        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(repository);
    }
    @Test void aTeacherCannotInspectOrPublishSomeoneElsesDraft() {
        Quiz quiz = QuizRulesTest.draft();
        when(repository.findById(quiz.getId())).thenReturn(Optional.of(quiz));
        when(repository.findLockedById(quiz.getId())).thenReturn(Optional.of(quiz));
        assertEquals(403, assertThrows(ResponseStatusException.class, () -> service.get(quiz.getId(), "intruder")).getStatusCode().value());
        assertEquals(403, assertThrows(ResponseStatusException.class, () -> service.publish(quiz.getId(), "intruder")).getStatusCode().value());
    }
}
