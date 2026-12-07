package org.revisia.ai;

import java.util.HashSet;
import java.util.Locale;
import org.revisia.proto.GenerateReply;

final class QuizDraftValidator {
    private QuizDraftValidator() {}
    static GenerateReply validate(GenerateReply reply, int expected) {
        if (reply.getQuestionsCount() != expected) throw new IllegalArgumentException("Nombre de questions incorrect dans la réponse IA.");
        var prompts = new HashSet<String>();
        for (var q : reply.getQuestionsList()) {
            if (q.getPrompt().isBlank() || q.getPrompt().length() > 2000
                    || q.getExplanation().isBlank() || q.getExplanation().length() > 6000
                    || q.getOptionsCount() != 4 || q.getCorrectIndex() < 0 || q.getCorrectIndex() > 3) {
                throw new IllegalArgumentException("La réponse IA contient une question incomplète.");
            }
            if (!prompts.add(q.getPrompt().trim().toLowerCase(Locale.ROOT)))
                throw new IllegalArgumentException("La réponse IA contient des questions identiques.");
            var options = new HashSet<String>();
            for (String option : q.getOptionsList()) {
                if (option.isBlank() || option.length() > 1000 || !options.add(option.trim().toLowerCase(Locale.ROOT)))
                    throw new IllegalArgumentException("Les quatre choix doivent être distincts et non vides.");
            }
        }
        return reply;
    }
}
