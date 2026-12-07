package org.revisia.attempt;

import java.util.List;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** A snapshot of the teacher-approved correction at the time of submission. */
@Embeddable
public class AnswerSnapshot {
    @Column(nullable = false, length = 40)
    private String questionId;
    @Column(nullable = false, columnDefinition = "text")
    private String prompt;
    @Column(nullable = false, columnDefinition = "text")
    private String optionA;
    @Column(nullable = false, columnDefinition = "text")
    private String optionB;
    @Column(nullable = false, columnDefinition = "text")
    private String optionC;
    @Column(nullable = false, columnDefinition = "text")
    private String optionD;
    @Column(nullable = false)
    private int selectedIndex;
    @Column(nullable = false)
    private int correctIndex;
    @Column(nullable = false, columnDefinition = "text")
    private String explanation;

    protected AnswerSnapshot() { }

    public AnswerSnapshot(AttemptDtos.GradingQuestion question, int selectedIndex) {
        this.questionId = question.id();
        this.prompt = question.prompt();
        this.optionA = question.options().get(0);
        this.optionB = question.options().get(1);
        this.optionC = question.options().get(2);
        this.optionD = question.options().get(3);
        this.selectedIndex = selectedIndex;
        this.correctIndex = question.correctIndex();
        this.explanation = question.explanation();
    }

    public String getQuestionId() { return questionId; }
    public String getPrompt() { return prompt; }
    public int getSelectedIndex() { return selectedIndex; }
    public int getCorrectIndex() { return correctIndex; }
    public String getExplanation() { return explanation; }
    public List<String> getOptions() { return List.of(optionA, optionB, optionC, optionD); }
    public boolean isCorrect() { return selectedIndex == correctIndex; }

    public AttemptDtos.AnswerResult view() {
        return new AttemptDtos.AnswerResult(questionId, prompt, getOptions(), selectedIndex, correctIndex, isCorrect());
    }
}
