package org.revisia.attempt;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AttemptDtos {
    private AttemptDtos() { }

    public record SubmittedAnswer(@NotBlank @Size(max = 40) String questionId,
                                  @NotNull @Min(0) @Max(3) Integer selectedIndex) { }
    public record SubmitRequest(@NotBlank @Size(max = 40) String quizId,
                                @NotNull @Size(min = 5, max = 20) List<@Valid SubmittedAnswer> answers) { }
    public record AnswerResult(String questionId, String prompt, List<String> options,
                               int selectedIndex, int correctIndex, boolean correct) { }
    public record AttemptResult(String id, String quizId, String title, int score, int total,
                                double grade20, String submittedAt, List<AnswerResult> answers) { }
    public record PublishedQuiz(String id, String title, String difficulty, int questionCount, String publishedAt) { }
    public record GradingQuestion(String id, String prompt, List<String> options, int correctIndex,
                                  String explanation, boolean approved) { }
    public record GradingQuiz(String id, String courseId, String teacherId, String title, String difficulty,
                              String status, int questionCount, String generationSource, String errorMessage,
                              String createdAt, String publishedAt, List<GradingQuestion> questions) { }
    public record QuestionStat(String questionId, String prompt, int wrong, int total, double rate) { }
    public record Dashboard(String quizId, String title, int attempts, double average,
                            List<QuestionStat> mostMissed) { }
}
