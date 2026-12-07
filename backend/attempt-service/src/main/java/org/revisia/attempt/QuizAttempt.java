package org.revisia.attempt;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "quiz_attempts", indexes = {
    @Index(name = "ix_attempt_student", columnList = "student_id"),
    @Index(name = "ix_attempt_quiz", columnList = "quiz_id")
})
public class QuizAttempt {
    @Id
    private String id;
    @Column(name = "quiz_id", nullable = false, length = 40)
    private String quizId;
    @Column(nullable = false, length = 40)
    private String teacherId;
    @Column(name = "student_id", nullable = false, length = 40)
    private String studentId;
    @Column(nullable = false, length = 240)
    private String title;
    @Column(nullable = false)
    private int score;
    @Column(nullable = false)
    private int total;
    @Column(nullable = false)
    private Instant submittedAt;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "attempt_answers", joinColumns = @JoinColumn(name = "attempt_id"))
    @OrderColumn(name = "answer_position")
    private List<AnswerSnapshot> answers = new ArrayList<>();

    protected QuizAttempt() { }

    public QuizAttempt(String studentId, AttemptDtos.GradingQuiz quiz, List<AnswerSnapshot> answers) {
        this.id = UUID.randomUUID().toString();
        this.studentId = studentId;
        this.quizId = quiz.id();
        this.teacherId = quiz.teacherId();
        this.title = quiz.title();
        this.answers = new ArrayList<>(answers);
        this.score = (int) answers.stream().filter(AnswerSnapshot::isCorrect).count();
        this.total = answers.size();
        this.submittedAt = Instant.now();
    }

    public String getId() { return id; }
    public String getQuizId() { return quizId; }
    public String getTeacherId() { return teacherId; }
    public String getStudentId() { return studentId; }
    public String getTitle() { return title; }
    public int getScore() { return score; }
    public int getTotal() { return total; }
    public Instant getSubmittedAt() { return submittedAt; }
    public List<AnswerSnapshot> getAnswers() { return List.copyOf(answers); }
    public double getGrade20() { return Math.round(2000.0 * score / total) / 100.0; }

    public AttemptDtos.AttemptResult view() {
        return new AttemptDtos.AttemptResult(id, quizId, title, score, total, getGrade20(),
                submittedAt.toString(), answers.stream().map(AnswerSnapshot::view).toList());
    }
}
