package org.revisia.quiz;

import jakarta.persistence.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "quizzes", indexes = {
    @Index(name = "idx_quiz_owner", columnList = "teacher_id"),
    @Index(name = "idx_quiz_work", columnList = "status,created_at")
})
public class Quiz {
    @Id private String id;
    @Version private Long version;
    @Column(nullable = false) private String courseId;
    @Column(name = "teacher_id", nullable = false) private String teacherId;
    @Column(nullable = false, length = 200) private String title;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Difficulty difficulty;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private QuizStatus status;
    @Column(nullable = false) private int requestedCount;
    @Column(length = 500) private String generationSource;
    @Column(length = 1000) private String errorMessage;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    private Instant publishedAt;
    private Instant leaseUntil;
    private String jobToken;
    @Column(nullable = false) private int generationAttempts;
    @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderColumn(name = "question_position")
    private List<QuizQuestion> questions = new ArrayList<>();

    protected Quiz() {}
    Quiz(String courseId, String teacherId, String title, Difficulty difficulty, int requestedCount, Instant now) {
        if (courseId == null || courseId.isBlank() || teacherId == null || teacherId.isBlank()) throw new IllegalArgumentException("Cours ou propriétaire manquant.");
        if (title == null || title.isBlank() || title.strip().length() > 200) throw new IllegalArgumentException("Titre invalide.");
        if (difficulty == null || requestedCount < 5 || requestedCount > 20) throw new IllegalArgumentException("Choisissez entre 5 et 20 questions et une difficulté.");
        this.id = UUID.randomUUID().toString(); this.courseId = courseId; this.teacherId = teacherId;
        this.title = title.strip(); this.difficulty = difficulty; this.requestedCount = requestedCount;
        this.createdAt = now; this.status = QuizStatus.QUEUED;
    }
    void requireOwner(String userId) {
        if (!teacherId.equals(userId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ce quiz appartient à un autre enseignant.");
    }
    void requireDraft() {
        if (status != QuizStatus.DRAFT) throw conflict("Seul un brouillon terminé peut être modifié. Un quiz publié est définitif.");
    }
    void editQuestion(String questionId, QuestionSpec spec) { requireDraft(); question(questionId).edit(spec); }
    void approveQuestion(String questionId, String teacherId, Instant now) {
        requireOwner(teacherId); requireDraft(); question(questionId).approve(teacherId, now);
    }
    void deleteQuestion(String questionId) { requireDraft(); questions.remove(question(questionId)); }
    void publish(Instant now) {
        requireDraft();
        if (questions.size() < 5 || questions.size() > 20) throw conflict("La publication exige entre 5 et 20 questions. Vous pouvez créer un nouveau quiz si trop de questions ont été supprimées.");
        if (questions.stream().anyMatch(question -> !question.isApproved())) throw conflict("Validez explicitement chaque question, ses réponses et son explication avant de publier.");
        this.status = QuizStatus.PUBLISHED; this.publishedAt = now;
    }
    String claim(Instant now) {
        if (status != QuizStatus.QUEUED) throw conflict("Ce travail n'est pas en attente.");
        status = QuizStatus.GENERATING; generationAttempts++; errorMessage = null;
        jobToken = UUID.randomUUID().toString(); leaseUntil = now.plusSeconds(240);
        return jobToken;
    }
    boolean accepts(String token) { return status == QuizStatus.GENERATING && Objects.equals(jobToken, token); }
    boolean complete(String token, List<QuestionSpec> generated, String source) {
        if (!accepts(token)) return false;
        if (generated == null || generated.size() != requestedCount) throw new IllegalArgumentException("Le modèle n'a pas produit le nombre demandé de questions.");
        if (generated.stream().map(QuestionSpec::prompt).distinct().count() != generated.size()) throw new IllegalArgumentException("Le modèle a produit des questions dupliquées.");
        questions.clear(); generated.forEach(spec -> questions.add(new QuizQuestion(this, spec)));
        generationSource = source == null ? "unknown" : source.substring(0, Math.min(source.length(), 500));
        status = QuizStatus.DRAFT; errorMessage = null; leaseUntil = null; jobToken = null;
        return true;
    }
    void fail(String token, String message) {
        if (!accepts(token)) return;
        status = QuizStatus.FAILED; leaseUntil = null; jobToken = null;
        errorMessage = message.substring(0, Math.min(1000, message.length()));
    }
    void recoverExpired(Instant now) {
        if (status != QuizStatus.GENERATING || leaseUntil == null || !leaseUntil.isBefore(now)) return;
        leaseUntil = null; jobToken = null;
        if (generationAttempts >= 3) {
            status = QuizStatus.FAILED;
            errorMessage = "La génération a été interrompue trois fois. Vérifiez le service IA puis relancez-la.";
        } else {
            status = QuizStatus.QUEUED;
            errorMessage = "Le travail interrompu a été remis en attente automatiquement.";
        }
    }
    void retry() {
        if (status != QuizStatus.FAILED) throw conflict("Seule une génération échouée peut être relancée.");
        status = QuizStatus.QUEUED; generationAttempts = 0; jobToken = null; leaseUntil = null; errorMessage = null;
    }
    QuizQuestion question(String questionId) {
        return questions.stream().filter(question -> question.getId().equals(questionId)).findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Question introuvable dans ce quiz."));
    }
    private static ResponseStatusException conflict(String message) { return new ResponseStatusException(HttpStatus.CONFLICT, message); }
    public String getId() { return id; }
    public String getCourseId() { return courseId; }
    public String getTeacherId() { return teacherId; }
    public String getTitle() { return title; }
    public Difficulty getDifficulty() { return difficulty; }
    public QuizStatus getStatus() { return status; }
    public int getRequestedCount() { return requestedCount; }
    public String getGenerationSource() { return generationSource; }
    public String getErrorMessage() { return errorMessage; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getPublishedAt() { return publishedAt; }
    public List<QuizQuestion> getQuestions() { return List.copyOf(questions); }
}
