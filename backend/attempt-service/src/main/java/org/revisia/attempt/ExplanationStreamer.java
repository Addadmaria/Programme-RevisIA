package org.revisia.attempt;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Streams an already approved explanation; it never invokes an AI model. */
@Component
public class ExplanationStreamer {
    private static final Pattern WORDS = Pattern.compile("\\S+\\s*");

    public SseEmitter stream(String approvedText) {
        SseEmitter emitter = new SseEmitter(180_000L);
        AtomicBoolean closed = new AtomicBoolean();
        AtomicReference<Thread> worker = new AtomicReference<>();
        Runnable cancel = () -> {
            closed.set(true);
            Thread running = worker.get();
            if (running != null && running != Thread.currentThread()) { running.interrupt(); }
        };
        emitter.onCompletion(cancel);
        emitter.onTimeout(() -> { cancel.run(); emitter.complete(); });
        emitter.onError(error -> cancel.run());
        worker.set(Thread.startVirtualThread(() -> {
            try {
                Matcher words = WORDS.matcher(approvedText.strip());
                while (!closed.get() && words.find()) {
                    emitter.send(SseEmitter.event().name("token")
                            .data(Map.of("token", words.group()), MediaType.APPLICATION_JSON));
                    Thread.sleep(45L);
                }
                if (!closed.get()) {
                    emitter.send(SseEmitter.event().name("done").data(Map.of(), MediaType.APPLICATION_JSON));
                    emitter.complete();
                }
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                emitter.complete();
            } catch (IOException | IllegalStateException disconnected) {
                closed.set(true);
                emitter.completeWithError(disconnected);
            }
        }));
        return emitter;
    }
}
