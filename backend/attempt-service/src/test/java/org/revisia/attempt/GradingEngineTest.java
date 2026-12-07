package org.revisia.attempt;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.revisia.attempt.AttemptDtos.*;
import static org.revisia.attempt.TestFixtures.*;

class GradingEngineTest {
    @Test
    void fourCorrectAnswersOutOfFiveYieldSixteenOutOfTwenty() {
        QuizAttempt attempt = attempt("student-1", 2);
        assertEquals(4, attempt.getScore());
        assertEquals(5, attempt.getTotal());
        assertEquals(16.0, attempt.getGrade20());
        assertFalse(attempt.getAnswers().get(2).isCorrect());
    }

    @Test
    void draftOrUnapprovedContentCannotBeGraded() {
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> GradingEngine.grade(quiz("DRAFT", true), answers())).getStatusCode().value());
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> GradingEngine.grade(quiz("PUBLISHED", false), answers())).getStatusCode().value());
    }

    @Test
    void missingDuplicateForeignOrInvalidSelectionsAreRejected() {
        List<SubmittedAnswer> valid = answers().answers();
        List<SubmittedAnswer> duplicate = new ArrayList<>(valid);
        duplicate.set(4, valid.get(0));
        List<SubmittedAnswer> foreign = new ArrayList<>(valid);
        foreign.set(4, new SubmittedAnswer("other-quiz-question", 0));
        List<SubmittedAnswer> invalidIndex = new ArrayList<>(valid);
        invalidIndex.set(0, new SubmittedAnswer("q0", 4));
        List<SubmittedAnswer> nullIndex = new ArrayList<>(valid);
        nullIndex.set(0, new SubmittedAnswer("q0", null));
        for (List<SubmittedAnswer> invalid : List.of(valid.subList(0, 4), duplicate, foreign, invalidIndex, nullIndex)) {
            assertEquals(400, assertThrows(ResponseStatusException.class,
                    () -> GradingEngine.grade(quiz(), new SubmitRequest("quiz-1", invalid))).getStatusCode().value());
        }
    }

    @Test
    void snapshotDoesNotChangeWhenRemoteQuizOptionsChange() {
        GradingQuiz quiz = quiz();
        List<AnswerSnapshot> snapshots = GradingEngine.grade(quiz, answers(0));
        quiz.questions().get(0).options().set(0, "Changed upstream");
        assertEquals("A", snapshots.get(0).getOptions().get(0));
        assertEquals("Explication validée 0", snapshots.get(0).getExplanation());
        assertEquals(0, snapshots.get(0).getCorrectIndex());
    }
}
