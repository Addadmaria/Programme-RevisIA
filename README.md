# Programme RévisIA — Sujet 1

Application web Spring + Angular : dépôt d'un cours PDF, génération de quiz, validation par l'enseignant, publication, réponses étudiantes, notes, statistiques et explications progressives.

## Démarrer le programme

Prérequis : **Docker avec Compose v2** et **Python 3**. Démarrer Docker Desktop avant le lanceur. Le premier lancement télécharge les dépendances et construit les applications.

- **Windows :** double-cliquer sur `Lancer_Windows.bat`.
- **Linux ou macOS :** ouvrir un terminal dans ce dossier et exécuter `bash lancer.sh`.

Ouvrir ensuite **http://localhost:4200**. Si les services sont encore en cours de démarrage, patienter puis actualiser la page.

| Profil | Adresse | Mot de passe initial |
|---|---|---|
| Enseignant | teacher@revisia.local | RevisIA2026! |
| Étudiant | student01@revisia.local | RevisIA2026! |
| Autres étudiants | student02@revisia.local à student30@revisia.local | RevisIA2026! |

Le mot de passe se configure avec `DEMO_PASSWORD` avant la première création des comptes. Modifier cette variable ne change pas les mots de passe d'une base déjà initialisée.

### Mode utilisé par les lanceurs

Les lanceurs démarrent le **mode de démonstration**, qui utilise des questions fixes sans appeler un modèle d'IA. Utiliser le fichier `exemples/cours_demo.pdf` : les questions préparées portent sur ce cours. Ce mode permet de parcourir l'application et de tester la validation, la publication et les résultats. Pour générer des questions à partir de vos propres cours, activer le modèle réel ci-dessous.

## Générer avec le modèle d'IA réel

Depuis le dossier du programme :

```bash
python3 scripts/setup.py
docker compose up --build -d
docker compose exec ollama ollama pull qwen2.5:3b
```

Sous Windows, remplacer `python3` par `py -3` ou `python`. Le script de configuration crée `.env` avec `AI_MODE=ollama` par défaut. Vérifier cette valeur si vous avez modifié le fichier. Attendre la fin du téléchargement du modèle avant de demander un quiz.

Ouvrir **http://localhost:4200**, se connecter comme enseignant et déposer un PDF textuel. Choisir la difficulté et le nombre de questions, attendre le brouillon, corriger si nécessaire et valider chaque question avant publication. Une question modifiée doit être validée à nouveau.

Le traitement accepte des PDF jusqu'à 10 Mo et 200 pages. Le contexte du modèle est limité par défaut à 24 000 caractères : utiliser un chapitre plus court si cette limite est dépassée. Les PDF scannés demandent un OCR préalable. La durée de génération dépend des ressources de la machine.

## Contenu du programme

- `frontend/` : Angular, dix composants et les images de l'interface.
- `backend/` : huit services Spring, bibliothèques communes et tests.
- `compose.yml` : lancement avec PostgreSQL et Ollama.
- `compose.demo.yml` : surcharge pour la démonstration sans modèle.
- `infra/` : initialisation des quatre bases et de leurs utilisateurs.
- `scripts/` : configuration et scénario de vérification.
- `exemples/` : cours de démonstration.
- `docs/` : contrats API, schéma d'architecture et résultats des vérifications.

Les services techniques sont Config Server, Eureka et API Gateway, avec un service Identité supplémentaire. Les quatre services métier gèrent les cours, les quiz, les tentatives et l'IA. REST, GraphQL et gRPC sont utilisés par l'application. Les explications diffusées mot par mot ont été approuvées par l'enseignant avant leur consultation.

## Tester et modifier

Pour travailler directement sur le code, utiliser un JDK 21 complet et Maven 3.9+, puis Node 24 pour Angular :

```bash
cd backend
mvn clean verify
```

```bash
cd frontend
npm ci
npm test
npm run build
```

Lorsque les services sont démarrés, depuis la racine du programme :

```bash
python3 scripts/smoke_test.py --report verification.json
```

La compilation du backend et du frontend a été vérifiée, ainsi que 38 tests backend, 3 tests SSE et 18 contrôles réseau entre les services. Le test réseau utilisait H2 compatible PostgreSQL et le générateur de démonstration. Le déploiement Docker/PostgreSQL, le modèle réel et le parcours visuel dans un navigateur restent à vérifier sur votre machine ; les limites sont détaillées dans `docs/VALIDATION.md`.

## Arrêter le programme

```bash
docker compose down
```

Cette commande conserve les données et le modèle dans les volumes Docker. Ne pas publier le fichier `.env`, les dépendances téléchargées ou les bases locales. Le code peut être importé dans votre IDE et déposé dans votre propre dépôt GitHub.
