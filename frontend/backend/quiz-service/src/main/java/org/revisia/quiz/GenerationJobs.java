package org.revisia.quiz;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.Optional;

/** Short transactions exclusively; a persisted lease survives process restarts. */
@Service
public class GenerationJobs {
    private final QuizRepository repository;
    public GenerationJobs(QuizRepository repository) { this.repository = repository; }
    @Transactional public void recoverExpired() {
        Instant now = Instant.now();
        repository.findExpiredJobs(QuizStatus.GENERATING, now, PageRequest.of(0, 20)).forEach(quiz -> quiz.recoverExpired(now));
    }
    @Transactional public Optional<Claim> claimNext() {
        return repository.findNextJobs(QuizStatus.QUEUED, PageRequest.of(0, 1)).stream().findFirst().map(quiz -> {
            String token = quiz.claim(Instant.now());
            return new Claim(quiz.getId(), quiz.getCourseId(), quiz.getTeacherId(), quiz.getDifficulty(), quiz.getRequestedCount(), token);
        });
    }
    @Transactional public void complete(Claim claim, AiGateway.Generated generated) {
        repository.findLockedById(claim.quizId()).ifPresent(quiz -> quiz.complete(claim.token(), generated.questions(), generated.source()));
    }
    @Transactional public void fail(Claim claim, String message) {
        repository.findLockedById(claim.quizId()).ifPresent(quiz -> quiz.fail(claim.token(), message));
    }
    public record Claim(String quizId, String courseId, String teacherId, Difficulty difficulty, int count, String token) {}
}
