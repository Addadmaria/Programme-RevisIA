package org.revisia.attempt;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import static org.revisia.attempt.AttemptDtos.*;

final class TestFixtures {
    private TestFixtures() { }

    static GradingQuiz quiz() {
        return quiz("PUBLISHED", true);
    }

    static GradingQuiz quiz(String status, boolean approved) {
        List<GradingQuestion> questions = IntStream.range(0, 5)
                .mapToObj(i -> new GradingQuestion("q" + i, "Question " + i,
                        new ArrayList<>(List.of("A", "B", "C", "D")), i % 4,
                        "Explication validée " + i, approved)).toList();
        return new GradingQuiz("quiz-1", "course-1", "teacher-1", "Architecture Web", "MEDIUM", status,
                5, "fixture", null, "2026-12-03T10:00:00Z", "2026-12-03T11:00:00Z", questions);
    }

    static SubmitRequest answers(int... wrongQuestions) {
        List<Integer> wrong = IntStream.of(wrongQuestions).boxed().toList();
        return new SubmitRequest("quiz-1", IntStream.range(0, 5)
                .mapToObj(i -> new SubmittedAnswer("q" + i, wrong.contains(i) ? (i + 1) % 4 : i % 4)).toList());
    }

    static QuizAttempt attempt(String studentId, int... wrongQuestions) {
        GradingQuiz quiz = quiz();
        return new QuizAttempt(studentId, quiz, GradingEngine.grade(quiz, answers(wrongQuestions)));
    }
}
