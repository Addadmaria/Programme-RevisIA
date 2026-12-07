# Vérification du parcours complet

Le script `scripts/smoke_test.py` utilise uniquement la bibliothèque standard de Python 3.10 ou plus récent. Il s'exécute contre des services **déjà démarrés** ; il ne lance ni Docker, ni le backend, ni le modèle.

Depuis la racine du projet :

```bash
python3 scripts/smoke_test.py --base-url http://localhost:8080 --timeout 300 --report verification.json
```

Le cours de démonstration est `exemples/cours_demo.pdf`. Pour utiliser un autre cours :

```bash
python3 scripts/smoke_test.py --course /chemin/vers/cours.pdf --timeout 600 --report verification.json
```

Les trois comptes nécessaires sont `teacher@revisia.local`, `student01@revisia.local` et `student02@revisia.local`. Ils sont créés lorsque le service d'identité démarre avec `SEED_DEMO=true`. Le script lit `DEMO_PASSWORD`, avec la valeur locale `RevisIA2026!` par défaut. Si vous avez personnalisé ce mot de passe dans `.env`, fournissez la même valeur au processus Python. Une modification du mot de passe de démarrage ne change pas les comptes déjà enregistrés.

## Contrôles effectués

1. Lecture du PDF et connexion des trois comptes.
2. Dépôt du cours par l'enseignant, puis demande de cinq questions.
3. Accusé de réception HTTP 202 et attente du brouillon par interrogation périodique.
4. Refus d'accès au questionnaire non publié pour l'étudiant (404).
5. Refus de publication avant approbation (409).
6. Approbation des cinq questions, de leur corrigé et de leur explication, puis publication.
7. Présence dans le catalogue GraphQL et absence de `correctIndex` ou `explanation` dans le questionnaire étudiant.
8. Soumission de quatre bonnes réponses et d'une mauvaise : note attendue de 16/20.
9. Refus de consultation de la tentative par un autre étudiant (404).
10. Réception de plusieurs événements SSE `token`, puis d'un événement `done` ; le texte reconstitué doit être exactement l'explication approuvée.
11. Tableau de bord GraphQL : une tentative, moyenne de 16/20, taux d'erreur de 100 % pour la première question et aucune erreur pour les autres.
12. Refus d'une route réservée à l'enseignant pour un étudiant (403).

Les messages `[OK]` donnent le résultat de chaque contrôle. Le programme s'arrête dès la première erreur, avec un message explicite. Le code de sortie vaut `0` si tout réussit, `1` en cas d'échec, `130` en cas d'interruption au clavier.

## Effets sur les données

Chaque exécution crée un cours, un quiz publié et une tentative, avec un titre unique. Le script ne supprime aucune donnée existante. Il automatise les approbations avec le compte enseignant pour vérifier le mécanisme : utilisez une instance de démonstration ou de test. Dans l'application utilisée normalement, ces approbations suivent une relecture pédagogique réelle.

## Génération réelle et jeu déterministe

Le script affiche `generationSource`, la source déclarée par le service IA. En mode `fixture`, il valide le parcours technique avec un jeu déterministe ; cela ne constitue pas un essai du modèle Ollama. En mode `ollama`, le modèle doit être téléchargé et disponible, et le délai peut être augmenté selon la machine.

Un état de génération `FAILED` provoque un échec immédiat du scénario ; le script ne remplace pas silencieusement le résultat par des questions fabriquées. Une réussite du scénario atteste les conditions contrôlées, sans certifier la pertinence pédagogique des questions produites.

## Compte rendu JSON

`--report verification.json` écrit un résumé daté, le résultat de chaque contrôle, les identifiants des données créées, le délai de l'accusé de réception, le nombre d'événements SSE et la source de génération. Les jetons et mots de passe ne sont ni affichés ni enregistrés. Le compte rendu est également écrit lorsqu'un contrôle échoue.

`--timeout` borne la durée totale du scénario. Chaque requête HTTP classique possède en plus un délai de 30 secondes au maximum. Le flux SSE dispose d'un délai de lecture de 120 secondes au maximum, dans la limite du délai global restant.
