package org.revisia.quiz;

import java.util.List;

/** Validated content, before assigning an entity identifier or teacher approval. */
public record QuestionSpec(String prompt, List<String> options, int correctIndex, String explanation) {
    public QuestionSpec {
        if (prompt == null || prompt.isBlank() || prompt.length() > 2000) throw new IllegalArgumentException("Question vide ou trop longue.");
        if (options == null || options.size() != 4 || options.stream().anyMatch(option -> option == null || option.isBlank() || option.length() > 500))
            throw new IllegalArgumentException("Chaque question doit comporter exactement quatre réponses non vides (500 caractères maximum).");
        if (options.stream().map(String::strip).distinct().count() != 4) throw new IllegalArgumentException("Les quatre réponses doivent être différentes.");
        if (correctIndex < 0 || correctIndex > 3) throw new IllegalArgumentException("L'indice de la bonne réponse est invalide.");
        if (explanation == null || explanation.isBlank() || explanation.length() > 8000) throw new IllegalArgumentException("L'explication doit contenir entre 1 et 8 000 caractères.");
        prompt = prompt.strip();
        options = options.stream().map(String::strip).toList();
        explanation = explanation.strip();
    }
}
