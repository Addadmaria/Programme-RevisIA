package org.revisia.quiz;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import java.net.http.HttpClient;
import java.time.Duration;

@Component
public class CourseClient {
    private final RestClient client;
    public CourseClient(@Value("${app.course-url:http://localhost:8091}") String url,
                        @Value("${app.service-token}") String serviceToken) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.client = RestClient.builder().baseUrl(url).requestFactory(factory).defaultHeader("X-Service-Token", serviceToken).build();
    }
    public CourseContent get(String courseId) {
        try {
            CourseContent course = client.get().uri("/internal/courses/{id}", courseId).retrieve().body(CourseContent.class);
            if (course == null || course.text() == null || course.teacherId() == null) throw new RestClientException("Invalid course response");
            return course;
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Impossible de charger le cours. Vérifiez le cours choisi et la disponibilité du service de cours.");
        }
    }
    public record CourseContent(String id, String title, String teacherId, String text) {}
}
