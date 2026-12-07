package org.revisia.attempt;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

public interface AttemptRepository extends JpaRepository<QuizAttempt, String> {
    @EntityGraph(attributePaths = "answers")
    List<QuizAttempt> findByStudentIdOrderBySubmittedAtDesc(String studentId);
    @EntityGraph(attributePaths = "answers")
    List<QuizAttempt> findByQuizIdOrderBySubmittedAtDesc(String quizId);
}
