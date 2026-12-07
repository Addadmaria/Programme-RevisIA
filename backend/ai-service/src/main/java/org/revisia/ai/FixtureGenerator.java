package org.revisia.ai;

import java.util.List;
import org.revisia.proto.*;

/** Jeu fixe de démonstration : réservé au cours exemples/cours_demo.pdf, sans appel à un modèle. */
final class FixtureGenerator {
    private record Item(String prompt, List<String> options, int answer, String explanation) {}
    private static Item q(String p, String a, String b, String c, String d, String e) {
        return new Item(p, List.of(a,b,c,d), 0, e);
    }
    private static final List<Item> ITEMS = List.of(
        q("Quel est le rôle principal de HTTP ?", "Échanger des requêtes et réponses sur le Web", "Compiler Java", "Chiffrer une base de données", "Dessiner une image", "HTTP définit les échanges de requêtes et de réponses entre clients et serveurs. Il ne compile pas les programmes."),
        q("Quelle méthode HTTP sert à lire une ressource ?", "GET", "POST", "DELETE", "PATCH", "GET sert à consulter une ressource. Une lecture ne doit pas modifier son état métier."),
        q("Quel code confirme la création d'une ressource ?", "201 Created", "404 Not Found", "500 Internal Server Error", "401 Unauthorized", "Le code 201 confirme qu'une ressource a été créée. Une erreur d'authentification utilise le code 401."),
        q("Pourquoi répondre 202 après une demande de génération ?", "Le traitement est accepté mais non terminé", "Toutes les réponses sont déjà validées", "L'utilisateur est interdit", "La ressource a disparu", "202 Accepted signifie que la demande a été prise en compte pour un traitement différé. Un identifiant permet ensuite de suivre son état."),
        q("À quoi sert une clé primaire ?", "Identifier chaque ligne de manière unique", "Cacher une colonne", "Stocker un fichier vidéo", "Créer un mot de passe", "Une clé primaire identifie une ligne sans ambiguïté. Les autres tables peuvent conserver cette identité comme référence."),
        q("Quel avantage apporte GraphQL au tableau de bord ?", "Choisir les champs nécessaires dans une requête", "Éviter toute authentification", "Remplacer le navigateur", "Créer les questions sans modèle", "GraphQL décrit un schéma typé et permet au client de demander les champs utiles au tableau de bord."),
        q("Quel format définit les contrats gRPC du projet ?", "Protocol Buffers", "Une image PNG", "Un document Word", "Une feuille CSS", "Le fichier .proto définit messages et services. Des outils génèrent ensuite les classes clientes et serveurs."),
        q("Quel est le rôle d'une API Gateway ?", "Router les appels vers les services", "Valider pédagogiquement toutes les questions", "Remplacer PostgreSQL", "Former le modèle IA", "Le gateway fournit un point d'entrée et dirige les requêtes. La sécurité doit aussi être contrôlée dans chaque service."),
        q("Pourquoi conserver les tâches dans la base ?", "Pouvoir les reprendre après un redémarrage", "Afficher automatiquement le corrigé", "Éviter tous les tests", "Partager un mot de passe", "Une file persistée conserve les tâches en attente quand le processus s'arrête. Le worker peut reprendre une tâche expirée."),
        q("Quel principe s'applique aux quiz RévisIA ?", "L'enseignant valide avant publication", "L'IA publie directement", "L'étudiant modifie le corrigé", "Les brouillons sont publics", "Le modèle produit un brouillon. Seule la validation explicite de l'enseignant autorise sa publication."),
        q("Pourquoi calculer la note sur le serveur ?", "Le navigateur est modifiable par l'utilisateur", "Le serveur connaît le mot de passe en clair", "Le navigateur ne sait pas additionner", "Cela supprime les réponses", "Le client peut être modifié ou contourné. Le serveur vérifie les réponses reçues et applique le barème officiel."),
        q("Que représente un jeton JWT signé ?", "Des informations dont on peut vérifier l'intégrité", "Une preuve de validation pédagogique", "Un mot de passe obligatoirement chiffré", "Une sauvegarde complète", "La signature permet de détecter une modification des données du jeton. Elle ne rend pas son contenu confidentiel."),
        q("Quelle fonction permet BCrypt ?", "Hacher un mot de passe", "Décompresser un PDF", "Générer un quiz", "Diffuser du son", "BCrypt est une fonction de hachage de mots de passe avec sel et coût de calcul. On compare un essai au hachage enregistré."),
        q("Quel mécanisme convient à l'affichage progressif d'un texte ?", "Server-Sent Events", "Une clé étrangère", "Une compilation Maven", "Un index SQL", "SSE maintient une réponse HTTP ouverte pour envoyer des événements au client. RévisIA transmet ainsi les mots d'une explication validée."),
        q("Quand une approbation doit-elle être retirée ?", "Dès que la question ou son explication est modifiée", "Après chaque connexion étudiante", "Quand le navigateur grandit", "Jamais", "La validation porte sur un contenu précis. Après une modification, l'enseignant doit relire et approuver la nouvelle version."),
        q("Pourquoi séparer les données des microservices ?", "Limiter le couplage et clarifier la responsabilité", "Supprimer les sauvegardes", "Rendre tous les cours publics", "Partager toutes les tables", "Chaque service gère ses données et expose des contrats. Les autres services passent par son API au lieu d'écrire directement dans ses tables."),
        q("Quelle règle protège une tentative étudiante ?", "Vérifier son propriétaire côté serveur", "Masquer seulement le bouton", "Utiliser un identifiant difficile à lire", "Faire confiance au rôle transmis en texte", "Même avec un identifiant UUID, le serveur doit vérifier que la tentative appartient à l'étudiant connecté."),
        q("Pourquoi stocker un instantané du corrigé dans une tentative ?", "Conserver la justification de la note", "Éviter la validation de l'enseignant", "Effacer les erreurs", "Exposer les brouillons", "L'instantané conserve les questions et réponses utilisées au moment de la correction. Il rend le résultat explicable dans le temps."),
        q("Que faut-il vérifier après une réponse JSON du modèle ?", "La structure et les contraintes métier", "Seulement la couleur du texte", "Le nombre de navigateurs", "Rien si le JSON est valide", "Un JSON valide peut contenir un index erroné ou des choix vides. Les contraintes métier complètent la validation du format."),
        q("Que mesure le taux d'erreur d'une question ?", "La proportion de réponses incorrectes", "La taille du PDF", "Le temps de compilation", "Le nombre de serveurs", "Le taux d'erreur correspond au nombre de réponses incorrectes divisé par le nombre de réponses, multiplié par cent.")
    );
    static GenerateReply generate(int count) {
        var builder = GenerateReply.newBuilder().setSource("FIXTURE — jeu de démonstration sans appel IA");
        for (int i=0; i<count; i++) {
            Item q = ITEMS.get(i);
            // Déplace la bonne réponse pour tester l'ensemble des index.
            var opts = new java.util.ArrayList<>(q.options());
            int correct = i % 4;
            java.util.Collections.swap(opts, 0, correct);
            builder.addQuestions(QuestionDraft.newBuilder().setPrompt(q.prompt()).addAllOptions(opts)
                    .setCorrectIndex(correct).setExplanation(q.explanation()));
        }
        return builder.build();
    }
}
