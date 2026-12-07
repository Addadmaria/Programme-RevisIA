package org.revisia.quiz;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;

@Service
public class QuizService {
    private final QuizRepository repository;
    private final CourseClient courses;
    public QuizService(QuizRepository repository, CourseClient courses) { this.repository = repository; this.courses = courses; }
    // The only external call occurs before persistence: no database lock is held while calling another service.
    public QuizDtos.Full create(String teacherId, QuizDtos.Create request) {
        CourseClient.CourseContent course = courses.get(request.courseId());
        if (!course.teacherId().equals(teacherId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ce cours appartient à un autre enseignant.");
        Quiz quiz = new Quiz(request.courseId(), teacherId, request.title(), request.difficulty(), request.questionCount(), Instant.now());
        return QuizDtos.full(repository.saveAndFlush(quiz));
    }
    @Transactional(readOnly = true)
    public List<QuizDtos.Full> list(String teacherId) { return repository.findByTeacherIdOrderByCreatedAtDesc(teacherId).stream().map(QuizDtos::full).toList(); }
    @Transactional(readOnly = true)
    public QuizDtos.Full get(String id, String teacherId) {
        Quiz quiz = find(id); quiz.requireOwner(teacherId); return QuizDtos.full(quiz);
    }
    @Transactional
    public QuizDtos.Full edit(String id, String questionId, String teacherId, QuizDtos.Edit request) {
        Quiz quiz = ownedLocked(id, teacherId); quiz.editQuestion(questionId, request.toSpec()); return QuizDtos.full(quiz);
    }
    @Transactional
    public QuizDtos.Full approve(String id, String questionId, String teacherId) {
        Quiz quiz = ownedLocked(id, teacherId); quiz.approveQuestion(questionId, teacherId, Instant.now()); return QuizDtos.full(quiz);
    }
    @Transactional
    public QuizDtos.Full delete(String id, String questionId, String teacherId) {
        Quiz quiz = ownedLocked(id, teacherId); quiz.deleteQuestion(questionId); return QuizDtos.full(quiz);
    }
    @Transactional
    public QuizDtos.Full publish(String id, String teacherId) {
        Quiz quiz = ownedLocked(id, teacherId); quiz.publish(Instant.now()); return QuizDtos.full(quiz);
    }
    @Transactional
    public QuizDtos.Full retry(String id, String teacherId) {
        Quiz quiz = ownedLocked(id, teacherId); quiz.retry(); return QuizDtos.full(quiz);
    }
    @Transactional(readOnly = true)
    public List<QuizDtos.PublishedSummary> published() {
        return repository.findByStatusOrderByPublishedAtDesc(QuizStatus.PUBLISHED).stream().map(QuizDtos::summary).toList();
    }
    @Transactional(readOnly = true)
    public QuizDtos.StudentQuiz student(String id) { return QuizDtos.student(publishedQuiz(id)); }
    @Transactional(readOnly = true)
    public QuizDtos.Full grading(String id) { return QuizDtos.full(publishedQuiz(id)); }
    private Quiz publishedQuiz(String id) {
        Quiz quiz = find(id);
        if (quiz.getStatus() != QuizStatus.PUBLISHED) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz publié introuvable.");
        return quiz;
    }
    private Quiz find(String id) { return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz introuvable.")); }
    private Quiz ownedLocked(String id, String teacherId) {
        Quiz quiz = repository.findLockedById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz introuvable."));
        quiz.requireOwner(teacherId); return quiz;
    }
}
