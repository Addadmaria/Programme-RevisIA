package org.revisia.quiz;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "quiz_questions")
public class QuizQuestion {
    @Id private String id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id", nullable = false) private Quiz quiz;
    @Column(nullable = false, length = 2000) private String prompt;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "quiz_question_options", joinColumns = @JoinColumn(name = "question_id"))
    @OrderColumn(name = "option_index")
    @Column(name = "option_text", nullable = false, length = 500)
    private List<String> options = new ArrayList<>();
    @Column(nullable = false) private int correctIndex;
    @Column(nullable = false, columnDefinition = "text") private String explanation;
    @Column(nullable = false) private boolean approved;
    private Instant approvedAt;
    private String approvedBy;
    protected QuizQuestion() {}
    QuizQuestion(Quiz quiz, QuestionSpec spec) { this.id = UUID.randomUUID().toString(); this.quiz = quiz; edit(spec); }
    void edit(QuestionSpec spec) {
        this.prompt = spec.prompt();
        this.options.clear(); this.options.addAll(spec.options());
        this.correctIndex = spec.correctIndex(); this.explanation = spec.explanation();
        this.approved = false; this.approvedAt = null; this.approvedBy = null;
    }
    void approve(String teacherId, Instant now) { approved = true; approvedBy = teacherId; approvedAt = now; }
    public String getId() { return id; }
    public String getPrompt() { return prompt; }
    public List<String> getOptions() { return List.copyOf(options); }
    public int getCorrectIndex() { return correctIndex; }
    public String getExplanation() { return explanation; }
    public boolean isApproved() { return approved; }
}
