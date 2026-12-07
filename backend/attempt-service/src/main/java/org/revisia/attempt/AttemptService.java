package org.revisia.attempt;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.revisia.attempt.AttemptDtos.*;

@Service
public class AttemptService {
    private final AttemptRepository attempts;
    private final QuizGateway quizzes;
    private final AttemptStore store;

    public AttemptService(AttemptRepository attempts, QuizGateway quizzes, AttemptStore store) {
        this.attempts = attempts;
        this.quizzes = quizzes;
        this.store = store;
    }

    public AttemptResult submit(String studentId, SubmitRequest request) {
        // The remote call precedes the repository transaction; no DB lock is held while waiting.
        GradingQuiz quiz = quizzes.grading(request.quizId());
        List<AnswerSnapshot> answers = GradingEngine.grade(quiz, request);
        return store.saveAndView(new QuizAttempt(studentId, quiz, answers));
    }

    @Transactional(readOnly = true)
    public List<AttemptResult> history(String studentId) {
        return attempts.findByStudentIdOrderBySubmittedAtDesc(studentId).stream().map(QuizAttempt::view).toList();
    }

    @Transactional(readOnly = true)
    public AttemptResult result(String studentId, String attemptId) {
        return ownedAttempt(studentId, attemptId).view();
    }

    @Transactional(readOnly = true)
    public String approvedExplanation(String studentId, String attemptId, String questionId) {
        AnswerSnapshot answer = ownedAttempt(studentId, attemptId).getAnswers().stream()
                .filter(item -> item.getQuestionId().equals(questionId)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Question introuvable dans cette tentative."));
        if (answer.isCorrect()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "L'explication est proposée pour les questions ratées.");
        }
        return answer.getExplanation();
    }

    public Dashboard dashboard(String teacherId, String quizId) {
        GradingQuiz quiz = quizzes.grading(quizId);
        if (!teacherId.equals(quiz.teacherId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ce tableau de bord appartient à un autre enseignant.");
        }
        return DashboardCalculator.summarize(quiz, attempts.findByQuizIdOrderBySubmittedAtDesc(quizId));
    }

    public List<PublishedQuiz> catalogue() { return quizzes.catalogue(); }

    private QuizAttempt ownedAttempt(String studentId, String attemptId) {
        QuizAttempt attempt = attempts.findById(attemptId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tentative introuvable."));
        if (!studentId.equals(attempt.getStudentId())) {
            // Identical response for missing and foreign attempts avoids exposing their existence.
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tentative introuvable.");
        }
        return attempt;
    }
}
