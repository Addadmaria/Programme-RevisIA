package org.revisia.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;

@Configuration
class Routes {
    @Bean RouteLocator revisiaRoutes(RouteLocatorBuilder builder) {
        // Aucun routage des chemins /internal. L'identité de service ne provient jamais du navigateur.
        return builder.routes()
            .route("auth", r -> r.path("/api/auth/**").filters(f -> f.removeRequestHeader("X-Service-Token")).uri("lb://identity-service"))
            .route("courses", r -> r.path("/api/teacher/courses", "/api/teacher/courses/**").filters(f -> f.removeRequestHeader("X-Service-Token")).uri("lb://course-service"))
            .route("quizzes", r -> r.path("/api/teacher/quizzes", "/api/teacher/quizzes/**", "/api/quizzes", "/api/quizzes/**").filters(f -> f.removeRequestHeader("X-Service-Token")).uri("lb://quiz-service"))
            .route("attempts", r -> r.path("/api/attempts", "/api/attempts/**", "/graphql").filters(f -> f.removeRequestHeader("X-Service-Token")).uri("lb://attempt-service"))
            .build();
    }
}
