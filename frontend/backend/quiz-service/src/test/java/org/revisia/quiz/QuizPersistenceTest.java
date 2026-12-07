package org.revisia.quiz;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
    "spring.cloud.config.enabled=false", "spring.cloud.discovery.enabled=false", "eureka.client.enabled=false",
    "spring.datasource.url=jdbc:h2:mem:quiztest;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
    "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop", "app.worker-enabled=false",
    "app.jwt-secret=test-jwt-secret-at-least-thirty-two-characters",
    "app.service-token=test-service-token-at-least-thirty-two-characters"
})
@Transactional
class QuizPersistenceTest {
    @Autowired QuizRepository repository;
    @Autowired EntityManager entityManager;
    @MockitoBean CourseClient courseClient;
    @MockitoBean AiGateway aiGateway;

    @Test void approvedContentAndQuestionOrderSurvivePersistenceAndReload() {
        Quiz quiz = QuizRulesTest.draft(); QuizRulesTest.approveAll(quiz); quiz.publish(Instant.now());
        repository.saveAndFlush(quiz);
        String first = quiz.getQuestions().getFirst().getId();
        entityManager.clear();
        Quiz reloaded = repository.findById(quiz.getId()).orElseThrow();
        assertEquals(QuizStatus.PUBLISHED, reloaded.getStatus());
        assertEquals(5, reloaded.getQuestions().size());
        assertEquals(first, reloaded.getQuestions().getFirst().getId());
        assertTrue(reloaded.getQuestions().stream().allMatch(QuizQuestion::isApproved));
        assertEquals("Réponse C", reloaded.getQuestions().getFirst().getOptions().get(2));
    }
    @Test void aQueuedJobAndItsClaimPersistWithoutAnInMemoryQueue() {
        Quiz quiz = repository.saveAndFlush(new Quiz("course", "teacher", "Travail durable", Difficulty.EASY, 5, Instant.now()));
        entityManager.clear();
        Quiz reloaded = repository.findLockedById(quiz.getId()).orElseThrow();
        assertEquals(QuizStatus.QUEUED, reloaded.getStatus());
        String token = reloaded.claim(Instant.now());
        repository.flush(); entityManager.clear();
        Quiz claimed = repository.findById(quiz.getId()).orElseThrow();
        assertEquals(QuizStatus.GENERATING, claimed.getStatus());
        assertTrue(claimed.accepts(token));
    }
}
