package org.revisia.quiz;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class QuizDtos {
    private QuizDtos() {}
    public record Create(@NotBlank String courseId, @NotBlank @Size(max = 200) String title,
                         @NotNull Difficulty difficulty, @NotNull @Min(5) @Max(20) Integer questionCount) {}
    public record Edit(@NotBlank @Size(max = 2000) String prompt,
                       @NotNull @Size(min = 4, max = 4) List<@NotBlank @Size(max = 500) String> options,
                       @NotNull @Min(0) @Max(3) Integer correctIndex,
                       @NotBlank @Size(max = 8000) String explanation) {
        QuestionSpec toSpec() { return new QuestionSpec(prompt, options, correctIndex, explanation); }
    }
    public record Question(String id, String prompt, List<String> options, int correctIndex, String explanation, boolean approved) {}
    public record Full(String id, String courseId, String teacherId, String title, Difficulty difficulty, QuizStatus status,
                       int questionCount, String generationSource, String errorMessage, Instant createdAt, Instant publishedAt,
                       List<Question> questions) {}
    public record PublishedSummary(String id, String title, Difficulty difficulty, int questionCount, Instant publishedAt) {}
    public record StudentQuestion(String id, String prompt, List<String> options) {}
    public record StudentQuiz(String id, String title, Difficulty difficulty, List<StudentQuestion> questions) {}
    static Full full(Quiz quiz) {
        return new Full(quiz.getId(), quiz.getCourseId(), quiz.getTeacherId(), quiz.getTitle(), quiz.getDifficulty(), quiz.getStatus(),
            quiz.getStatus() == QuizStatus.DRAFT || quiz.getStatus() == QuizStatus.PUBLISHED ? quiz.getQuestions().size() : quiz.getRequestedCount(),
            quiz.getGenerationSource(), quiz.getErrorMessage(), quiz.getCreatedAt(), quiz.getPublishedAt(),
            quiz.getQuestions().stream().map(q -> new Question(q.getId(), q.getPrompt(), q.getOptions(), q.getCorrectIndex(), q.getExplanation(), q.isApproved())).toList());
    }
    static PublishedSummary summary(Quiz quiz) { return new PublishedSummary(quiz.getId(), quiz.getTitle(), quiz.getDifficulty(), quiz.getQuestions().size(), quiz.getPublishedAt()); }
    static StudentQuiz student(Quiz quiz) {
        return new StudentQuiz(quiz.getId(), quiz.getTitle(), quiz.getDifficulty(), quiz.getQuestions().stream()
            .map(q -> new StudentQuestion(q.getId(), q.getPrompt(), q.getOptions())).toList());
    }
}
