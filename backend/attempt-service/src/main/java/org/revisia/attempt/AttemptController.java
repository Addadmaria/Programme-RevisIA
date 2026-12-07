package org.revisia.attempt;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.revisia.common.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import static org.revisia.attempt.AttemptDtos.*;

@RestController
@RequestMapping("/api/attempts")
@PreAuthorize("hasRole('STUDENT')")
public class AttemptController {
    private final AttemptService service;
    private final ExplanationStreamer streamer;

    public AttemptController(AttemptService service, ExplanationStreamer streamer) {
        this.service = service;
        this.streamer = streamer;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AttemptResult submit(@Valid @RequestBody SubmitRequest request, Authentication authentication) {
        return service.submit(CurrentUser.id(authentication), request);
    }

    @GetMapping
    public List<AttemptResult> history(Authentication authentication) {
        return service.history(CurrentUser.id(authentication));
    }

    @GetMapping("/{id}")
    public AttemptResult result(@PathVariable String id, Authentication authentication) {
        return service.result(CurrentUser.id(authentication), id);
    }

    @GetMapping(value = "/{attemptId}/questions/{questionId}/explanation", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter explanation(@PathVariable String attemptId, @PathVariable String questionId,
                                  Authentication authentication, HttpServletResponse response) {
        String approved = service.approvedExplanation(CurrentUser.id(authentication), attemptId, questionId);
        response.setHeader("Cache-Control", "no-cache, no-transform");
        response.setHeader("X-Accel-Buffering", "no");
        return streamer.stream(approved);
    }
}
