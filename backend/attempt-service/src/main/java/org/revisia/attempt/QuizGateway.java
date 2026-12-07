package org.revisia.attempt;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import static org.revisia.attempt.AttemptDtos.*;

@Component
public class QuizGateway {
    private final RestClient client;

    public QuizGateway(@Value("${app.quiz-url:http://localhost:8092}") String url,
                       @Value("${app.service-token}") String serviceToken) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(20));
        this.client = RestClient.builder().baseUrl(url).requestFactory(factory)
                .defaultHeader("X-Service-Token", serviceToken).build();
    }

    public GradingQuiz grading(String quizId) {
        try {
            GradingQuiz quiz = client.get().uri("/internal/quizzes/{id}/grading", quizId)
                    .retrieve().body(GradingQuiz.class);
            GradingEngine.requirePublished(quiz);
            return quiz;
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404 || ex.getStatusCode().value() == 409) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz publié introuvable.");
            }
            throw unavailable();
        } catch (RestClientException ex) {
            throw unavailable();
        }
    }

    public List<PublishedQuiz> catalogue() {
        try {
            PublishedQuiz[] quizzes = client.get().uri("/internal/quizzes").retrieve().body(PublishedQuiz[].class);
            return quizzes == null ? List.of() : Arrays.asList(quizzes);
        } catch (RestClientException ex) {
            throw unavailable();
        }
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Le service des quiz est indisponible. Réessayez dans quelques instants.");
    }
}
