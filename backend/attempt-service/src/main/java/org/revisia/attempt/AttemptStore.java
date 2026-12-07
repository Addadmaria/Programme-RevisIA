package org.revisia.attempt;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A short transaction dedicated to persisting and materializing the returned snapshot. */
@Service
public class AttemptStore {
    private final AttemptRepository attempts;

    public AttemptStore(AttemptRepository attempts) { this.attempts = attempts; }

    @Transactional
    public AttemptDtos.AttemptResult saveAndView(QuizAttempt attempt) {
        return attempts.save(attempt).view();
    }
}
