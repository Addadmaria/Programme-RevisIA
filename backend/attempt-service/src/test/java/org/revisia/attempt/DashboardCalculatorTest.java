package org.revisia.attempt;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.revisia.attempt.TestFixtures.*;

class DashboardCalculatorTest {
    @Test
    void reportsAttemptCountMeanAndMostMissedQuestions() {
        var dashboard = DashboardCalculator.summarize(quiz(), List.of(attempt("s1"), attempt("s2", 1, 3)));
        assertEquals(2, dashboard.attempts());
        assertEquals(16.0, dashboard.average());
        assertEquals("q1", dashboard.mostMissed().get(0).questionId());
        assertEquals(1, dashboard.mostMissed().get(0).wrong());
        assertEquals(2, dashboard.mostMissed().get(0).total());
        assertEquals(50.0, dashboard.mostMissed().get(0).rate());
        assertEquals("q3", dashboard.mostMissed().get(1).questionId());
    }

    @Test
    void emptyDashboardHasZeroesWithoutDivisionByZero() {
        var dashboard = DashboardCalculator.summarize(quiz(), List.of());
        assertEquals(0, dashboard.attempts());
        assertEquals(0, dashboard.average());
        assertTrue(dashboard.mostMissed().stream().allMatch(question -> question.rate() == 0 && question.total() == 0));
    }
}
