package org.revisia.ai;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.revisia.proto.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
final class QuizGeneratorEndpoint extends QuizGeneratorGrpc.QuizGeneratorImplBase {
    private final OllamaGenerator ollama;
    private final String mode;
    private final int maxChars;
    QuizGeneratorEndpoint(OllamaGenerator ollama, @Value("${app.ai-mode}") String mode,
            @Value("${app.max-context-chars}") int maxChars) {
        if (!mode.equals("ollama") && !mode.equals("fixture")) throw new IllegalArgumentException("AI_MODE doit valoir ollama ou fixture.");
        this.ollama = ollama; this.mode = mode; this.maxChars = maxChars;
    }
    @Override public void generate(GenerateRequest request, StreamObserver<GenerateReply> observer) {
        try {
            if (request.getQuestionCount() < 5 || request.getQuestionCount() > 20)
                throw new IllegalArgumentException("Le nombre de questions doit être compris entre 5 et 20.");
            if (!java.util.Set.of("EASY", "MEDIUM", "HARD").contains(request.getDifficulty()))
                throw new IllegalArgumentException("Difficulté inconnue.");
            if (request.getCourseText().isBlank()) throw new IllegalArgumentException("Le cours est vide.");
            if (request.getCourseText().length() > maxChars)
                throw new IllegalArgumentException("Cours trop long pour le contexte IA configuré (" + maxChars + " caractères). Déposer un chapitre plus court.");
            GenerateReply reply = mode.equals("fixture") ? FixtureGenerator.generate(request.getQuestionCount()) : ollama.generate(request);
            observer.onNext(QuizDraftValidator.validate(reply, request.getQuestionCount()));
            observer.onCompleted();
        } catch (IllegalArgumentException ex) {
            observer.onError(Status.INVALID_ARGUMENT.withDescription(ex.getMessage()).asRuntimeException());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            observer.onError(Status.CANCELLED.withDescription("Génération interrompue.").asRuntimeException());
        } catch (Exception ex) {
            // Ne pas exposer le cours, les prompts ou le corps HTTP du fournisseur dans l'erreur.
            org.slf4j.LoggerFactory.getLogger(getClass()).warn("Échec de génération: {}", ex.getClass().getSimpleName());
            observer.onError(Status.UNAVAILABLE.withDescription("Génération impossible. Vérifier Ollama, le modèle et les ressources de la machine, puis réessayer.").asRuntimeException());
        }
    }
}
