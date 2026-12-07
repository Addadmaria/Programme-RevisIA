package org.revisia.attempt;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static org.revisia.attempt.AttemptDtos.*;

public final class DashboardCalculator {
    private DashboardCalculator() { }

    public static Dashboard summarize(GradingQuiz quiz, List<QuizAttempt> attempts) {
        Map<String, int[]> counts = new HashMap<>();
        for (QuizAttempt attempt : attempts) {
            for (AnswerSnapshot answer : attempt.getAnswers()) {
                int[] counter = counts.computeIfAbsent(answer.getQuestionId(), ignored -> new int[2]);
                counter[0]++;
                if (!answer.isCorrect()) { counter[1]++; }
            }
        }
        List<QuestionStat> statistics = quiz.questions().stream().map(question -> {
            int[] counter = counts.getOrDefault(question.id(), new int[2]);
            double rate = counter[0] == 0 ? 0 : Math.round(1000.0 * counter[1] / counter[0]) / 10.0;
            return new QuestionStat(question.id(), question.prompt(), counter[1], counter[0], rate);
        }).sorted(Comparator.comparingInt(QuestionStat::wrong).reversed()
                .thenComparing(QuestionStat::questionId)).toList();
        double average = attempts.stream().mapToDouble(attempt -> 20.0 * attempt.getScore() / attempt.getTotal())
                .average().orElse(0);
        return new Dashboard(quiz.id(), quiz.title(), attempts.size(), Math.round(average * 100.0) / 100.0, statistics);
    }
}
