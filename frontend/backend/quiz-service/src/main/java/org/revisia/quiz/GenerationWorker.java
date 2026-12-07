package org.revisia.quiz;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.worker-enabled", havingValue = "true", matchIfMissing = true)
public class GenerationWorker {
    private static final Logger log = LoggerFactory.getLogger(GenerationWorker.class);
    private final GenerationJobs jobs;
    private final CourseClient courses;
    private final AiGateway ai;
    public GenerationWorker(GenerationJobs jobs, CourseClient courses, AiGateway ai) { this.jobs = jobs; this.courses = courses; this.ai = ai; }
    @Scheduled(initialDelay = 3000, fixedDelayString = "${app.worker-delay-ms:2000}")
    public void tick() {
        jobs.recoverExpired();
        jobs.claimNext().ifPresent(this::generate);
    }
    private void generate(GenerationJobs.Claim claim) {
        try {
            var course = courses.get(claim.courseId());
            if (!claim.teacherId().equals(course.teacherId())) throw new IllegalStateException("Course ownership changed");
            var generated = ai.generate(course.text(), claim.difficulty(), claim.count());
            jobs.complete(claim, generated);
        } catch (Exception exception) {
            // Never log course content, model responses, authentication tokens or passwords.
            log.warn("Quiz generation failed: id={}, type={}", claim.quizId(), exception.getClass().getSimpleName());
            jobs.fail(claim, publicMessage(exception));
        }
    }
    private static String publicMessage(Exception exception) {
        if (exception instanceof StatusRuntimeException grpc && grpc.getStatus().getCode() == Status.Code.DEADLINE_EXCEEDED)
            return "La génération a dépassé trois minutes. Choisissez un cours plus court ou un modèle plus rapide, puis relancez.";
        if (exception instanceof IllegalArgumentException) return "La sortie du modèle ne respecte pas les contraintes du quiz. Relancez la génération ou vérifiez le modèle.";
        return "La génération a échoué. Vérifiez les services de cours, d'IA et le modèle Ollama, puis utilisez Relancer.";
    }
}
