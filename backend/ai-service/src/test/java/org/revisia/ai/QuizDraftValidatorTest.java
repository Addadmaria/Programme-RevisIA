package org.revisia.ai;

import org.junit.jupiter.api.Test;
import org.revisia.proto.*;
import static org.junit.jupiter.api.Assertions.*;

class QuizDraftValidatorTest {
    @Test void fixtureProvidesTwentyDistinctCompleteQuestionsWithDistributedAnswers() {
        var reply = FixtureGenerator.generate(20);
        assertEquals(20, QuizDraftValidator.validate(reply, 20).getQuestionsCount());
        assertTrue(reply.getSource().startsWith("FIXTURE"));
        assertEquals(4, reply.getQuestionsList().stream().map(QuestionDraft::getCorrectIndex).distinct().count());
    }
    @Test void rejectsWrongQuestionCount() {
        assertThrows(IllegalArgumentException.class, () -> QuizDraftValidator.validate(FixtureGenerator.generate(5), 6));
    }
    @Test void rejectsMissingExplanation() {
        var reply = FixtureGenerator.generate(5).toBuilder();
        reply.setQuestions(0, reply.getQuestions(0).toBuilder().clearExplanation());
        assertThrows(IllegalArgumentException.class, () -> QuizDraftValidator.validate(reply.build(), 5));
    }
    @Test void rejectsAnOutOfRangeAnswerAndDuplicateOptions() {
        var reply = FixtureGenerator.generate(5).toBuilder();
        reply.setQuestions(0, reply.getQuestions(0).toBuilder().setCorrectIndex(4));
        var invalidIndex = reply.build();
        assertThrows(IllegalArgumentException.class, () -> QuizDraftValidator.validate(invalidIndex, 5));
        reply = FixtureGenerator.generate(5).toBuilder();
        reply.setQuestions(0, reply.getQuestions(0).toBuilder().setOptions(1, reply.getQuestions(0).getOptions(0)));
        var invalid = reply.build();
        assertThrows(IllegalArgumentException.class, () -> QuizDraftValidator.validate(invalid, 5));
    }
}
