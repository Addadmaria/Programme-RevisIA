package org.revisia.quiz;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class QuizRulesTest {
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
    static List<QuestionSpec> fiveQuestions() {
        return java.util.stream.IntStream.range(0, 5).mapToObj(i -> new QuestionSpec(
            "Question " + i, List.of("Réponse A", "Réponse B", "Réponse C", "Réponse D"), i % 4,
            "Explication pédagogique " + i)).toList();
    }
    static Quiz draft() {
        Quiz quiz = new Quiz("course-1", "teacher-1", "Cours réseau", Difficulty.MEDIUM, 5, NOW);
        String token = quiz.claim(NOW);
        quiz.complete(token, fiveQuestions(), "fixture:test");
        return quiz;
    }
    static void approveAll(Quiz quiz) { quiz.getQuestions().forEach(q -> quiz.approveQuestion(q.getId(), "teacher-1", NOW)); }

    @Test void publicationIsImpossibleUntilEveryQuestionAndExplanationAreApproved() {
        Quiz quiz = draft();
        var error = assertThrows(ResponseStatusException.class, () -> quiz.publish(NOW));
        assertEquals(409, error.getStatusCode().value());
        quiz.approveQuestion(quiz.getQuestions().getFirst().getId(), "teacher-1", NOW);
        assertThrows(ResponseStatusException.class, () -> quiz.publish(NOW));
        approveAll(quiz); quiz.publish(NOW);
        assertEquals(QuizStatus.PUBLISHED, quiz.getStatus());
        assertEquals(NOW, quiz.getPublishedAt());
    }
    @Test void correctingAnExplanationInvalidatesItsApproval() {
        Quiz quiz = draft(); approveAll(quiz);
        String questionId = quiz.getQuestions().getFirst().getId();
        QuestionSpec correction = new QuestionSpec("Question reformulée", List.of("A", "B", "C", "D"), 0, "Explication corrigée par l'enseignant.");
        quiz.editQuestion(questionId, correction);
        assertFalse(quiz.question(questionId).isApproved());
        assertThrows(ResponseStatusException.class, () -> quiz.publish(NOW));
        quiz.approveQuestion(questionId, "teacher-1", NOW); quiz.publish(NOW);
        assertEquals(QuizStatus.PUBLISHED, quiz.getStatus());
    }
    @Test void publishedQuestionsCannotChangeAfterAnAttemptMayHaveStarted() {
        Quiz quiz = draft(); approveAll(quiz); quiz.publish(NOW);
        String id = quiz.getQuestions().getFirst().getId();
        assertThrows(ResponseStatusException.class, () -> quiz.deleteQuestion(id));
        assertThrows(ResponseStatusException.class, () -> quiz.editQuestion(id, fiveQuestions().getFirst()));
        assertThrows(ResponseStatusException.class, () -> quiz.approveQuestion(id, "teacher-1", NOW));
        assertThrows(ResponseStatusException.class, quiz::retry);
    }
    @Test void deletingBelowMinimumBlocksPublication() {
        Quiz quiz = draft(); approveAll(quiz);
        quiz.deleteQuestion(quiz.getQuestions().getFirst().getId());
        assertEquals(4, quiz.getQuestions().size());
        assertThrows(ResponseStatusException.class, () -> quiz.publish(NOW));
    }
    @Test void aLateResponseFromAnExpiredWorkerCannotOverwriteNewWork() {
        Quiz quiz = new Quiz("course-1", "teacher-1", "Cours", Difficulty.EASY, 5, NOW);
        String stale = quiz.claim(NOW);
        quiz.recoverExpired(NOW.plusSeconds(241));
        assertEquals(QuizStatus.QUEUED, quiz.getStatus());
        String current = quiz.claim(NOW.plusSeconds(242));
        assertFalse(quiz.complete(stale, fiveQuestions(), "old-worker"));
        assertEquals(QuizStatus.GENERATING, quiz.getStatus());
        assertTrue(quiz.complete(current, fiveQuestions(), "current-worker"));
        assertEquals("current-worker", quiz.getGenerationSource());
    }
    @Test void recoveryStopsAfterThreeInterruptedExecutions() {
        Quiz quiz = new Quiz("course-1", "teacher-1", "Cours", Difficulty.EASY, 5, NOW);
        for (int attempt = 0; attempt < 3; attempt++) {
            Instant start = NOW.plusSeconds(attempt * 300L);
            quiz.claim(start); quiz.recoverExpired(start.plusSeconds(241));
        }
        assertEquals(QuizStatus.FAILED, quiz.getStatus());
        quiz.retry(); assertEquals(QuizStatus.QUEUED, quiz.getStatus());
    }
    @Test void invalidAiResponsesDoNotBecomeDrafts() {
        Quiz quiz = new Quiz("course-1", "teacher-1", "Cours", Difficulty.EASY, 5, NOW);
        String token = quiz.claim(NOW);
        assertThrows(IllegalArgumentException.class, () -> quiz.complete(token, fiveQuestions().subList(0, 4), "model"));
        assertThrows(IllegalArgumentException.class, () -> new QuestionSpec("Question", List.of("A", "A", "B", "C"), 0, "Explication"));
        assertEquals(QuizStatus.GENERATING, quiz.getStatus());
        assertTrue(quiz.getQuestions().isEmpty());
    }
    @Test void anotherTeacherCannotApproveAQuestion() {
        Quiz quiz = draft();
        var error = assertThrows(ResponseStatusException.class, () -> quiz.approveQuestion(quiz.getQuestions().getFirst().getId(), "intruder", NOW));
        assertEquals(403, error.getStatusCode().value());
        assertFalse(quiz.getQuestions().getFirst().isApproved());
    }
}
