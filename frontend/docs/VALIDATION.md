# Vérifications exécutées — 3 décembre 2026

## Résultats

| Vérification | Résultat |
|---|---|
| Maven, tous les modules backend | Compilation et packaging réussis |
| Tests backend | **38 réussis, 0 échec, 0 erreur, 0 ignoré** |
| Angular, compilation production | Réussie, contrôle strict des templates |
| Parseur SSE frontend | **3 tests réussis** |
| Démarrage des huit services Spring | Réussi |
| Scénario réseau via gateway | **18 contrôles réussis** |
| Tentative contrôlée | 4/5, note 16/20 |
| Explication SSE | 19 événements de texte, contenu approuvé restitué exactement |

La vérification entre services utilisait les applications Spring réellement démarrées, Eureka, Config Server et API Gateway. Les échanges REST, GraphQL et gRPC étaient réels. **La base de ce test était H2 en mode PostgreSQL, et le générateur utilisait explicitement `fixture`.**

Le test a confirmé l'acceptation asynchrone en HTTP 202, l'invisibilité du brouillon en 404, le refus de publication non approuvée en 409, la publication après approbation des cinq questions, le catalogue GraphQL, l'absence de corrigé dans la projection étudiant, la notation serveur, l'interdiction d'accéder à la tentative d'un autre étudiant, le flux SSE, les statistiques et le refus des routes enseignant pour un étudiant en 403.

## Détail des tests backend

- Identité et comptes de démonstration : 4 tests.
- Extraction PDF : 3 tests.
- Règles, persistance et droits des quiz : 14 tests.
- Notation, instantanés, droits et statistiques : 11 tests.
- Validation de la sortie IA et contrat HTTP Ollama : 6 tests.

Les deux tests HTTP Ollama utilisent un serveur local contrôlé. Ils vérifient la requête structurée, le mapping du résultat et le signalement d'une indisponibilité. Ils n'exécutent pas un modèle réel.

Les preuves structurées sont `verification_backend.json` et `verification_e2e.json`. Le test d'intégration est reproductible avec `python3 scripts/smoke_test.py --report verification.json` lorsque les services sont démarrés. Les comptes rendus ne contiennent pas de jetons ou de mots de passe.

## Limites matérielles de la vérification

- Docker et PostgreSQL réels n'ont pas été exécutés dans cet environnement. Les fichiers Compose ont été analysés en YAML ; le lancement doit être vérifié sur la machine de démonstration.
- Aucun modèle Ollama réel n'a été téléchargé ou exécuté. La qualité pédagogique et la durée de génération doivent être évaluées avec le modèle choisi sur cette machine.
- La compilation Angular et les tests SSE ont été exécutés. Le test visuel et le parcours navigateur ne l'ont pas été, faute de navigateur local disponible. Le script de test UI fourni utilise des réponses simulées réservées au test.

Le projet ne présente donc pas une simulation comme un essai réel d'IA et ne revendique pas un déploiement Docker vérifié. La recette de présentation doit compléter ces trois points, puis contrôler manuellement les questions avant toute publication.
