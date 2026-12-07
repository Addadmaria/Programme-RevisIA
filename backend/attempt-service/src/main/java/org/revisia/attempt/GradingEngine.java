package org.revisia.attempt;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import static org.revisia.attempt.AttemptDtos.*;

/** All grading decisions are performed on the server against approved content. */
public final class GradingEngine {
    private GradingEngine() { }

    public static List<AnswerSnapshot> grade(GradingQuiz quiz, SubmitRequest request) {
        requirePublished(quiz);
        if (!quiz.id().equals(request.quizId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le quiz ne correspond pas à la tentative.");
        }
        if (request.answers() == null || request.answers().size() != quiz.questions().size()) {
            throw invalidAnswers();
        }
        Map<String, Integer> selected = new HashMap<>();
        for (SubmittedAnswer answer : request.answers()) {
            if (answer == null || answer.questionId() == null || answer.selectedIndex() == null
                    || answer.selectedIndex() < 0 || answer.selectedIndex() > 3
                    || selected.putIfAbsent(answer.questionId(), answer.selectedIndex()) != null) {
                throw invalidAnswers();
            }
        }
        Set<String> expectedIds = new HashSet<>();
        quiz.questions().forEach(question -> expectedIds.add(question.id()));
        if (!expectedIds.equals(selected.keySet())) {
            throw invalidAnswers();
        }
        return quiz.questions().stream()
                .map(question -> new AnswerSnapshot(question, selected.get(question.id())))
                .toList();
    }

    public static void requirePublished(GradingQuiz quiz) {
        if (quiz == null || !"PUBLISHED".equals(quiz.status()) || quiz.questions() == null
                || quiz.questions().size() < 5 || quiz.questions().size() > 20) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Le quiz publié n'est pas disponible.");
        }
        Set<String> identifiers = new HashSet<>();
        for (GradingQuestion question : quiz.questions()) {
            if (question == null || !question.approved() || question.id() == null || !identifiers.add(question.id())
                    || question.options() == null || question.options().size() != 4
                    || question.options().stream().anyMatch(option -> option == null || option.isBlank())
                    || question.correctIndex() < 0 || question.correctIndex() > 3
                    || question.prompt() == null || question.prompt().isBlank()
                    || question.explanation() == null || question.explanation().isBlank()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Le corrigé doit être intégralement validé.");
            }
        }
    }

    private static ResponseStatusException invalidAnswers() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Répondez une seule fois à chacune des questions, avec une option valide.");
    }
}
