# RévisIA - interface Angular

Interface en français pour le sujet 1. Le navigateur appelle uniquement la passerelle `/api` et `/graphql`. Les données de l'application viennent des microservices ; aucun faux résultat n'est affiché silencieusement.

## Lancer

Node.js 24 et npm sont recommandés pour ce projet.

```bash
npm ci
npm start
```

Ouvrir `http://localhost:4200`. La passerelle doit écouter sur `http://localhost:8080` ; `proxy.conf.json` lui transfère les appels.

```bash
npm run build
npm test
```

Le build de production est dans `dist/revisia/browser`. Le Dockerfile produit une image Nginx qui transmet les requêtes à `gateway:8080`. Le buffering Nginx est désactivé pour conserver la diffusion progressive des explications.

## Organisation

- `src/app/core` : modèles typés, client REST/GraphQL, authentification, garde par rôle et parseur SSE.
- `src/app/pages` : connexion, espace enseignant, relecture, tableau de bord, catalogue étudiant, passage d'un quiz et résultat.
- `src/app/shared` : composant de notification et dépôt de cours.
- `public` : illustration SVG originale et icône, intégrées aux écrans.

Il y a **10 composants Angular standalone** : App, Login, Teacher, Review, Dashboard, Catalogue, Player, Result, Notice et CourseUpload.

Les formulaires ont des libellés, les notifications sont annoncées aux lecteurs d'écran, la navigation au clavier dispose d'un focus visible, les pages s'adaptent aux petits écrans et les animations respectent `prefers-reduced-motion`.

## Règles du parcours

Le brouillon reste dans l'espace enseignant. Chaque question, ses choix, la bonne réponse et l'explication nécessitent une validation explicite. Modifier un champ désactive sa validation dans l'interface jusqu'à l'enregistrement, puis une nouvelle approbation est nécessaire. Les corrections non enregistrées sur d'autres questions sont conservées pendant une action.

La publication nécessite entre 5 et 20 questions approuvées. L'interface désactive la suppression lorsque le brouillon ne contient plus que 5 questions, afin de conserver un quiz publiable. Pour supprimer des propositions, générer initialement plus de 5 questions. Un quiz publié n'est plus modifiable.

Les étudiants ne reçoivent pas le corrigé avant d'avoir remis leur tentative. La note vient du serveur. Sur une erreur, le bouton d'explication lit le texte préalablement approuvé, par événements SSE, avec un en-tête Bearer. Il n'y a pas de nouvelle génération de contenu non validé à ce stade.

La génération est suivie par interrogation toutes les 4 secondes pendant les états `QUEUED` et `GENERATING`. Une notification apparaît quand le brouillon devient disponible. Un échec reste visible et peut être relancé.

Le jeton est conservé dans `sessionStorage` pour cette démonstration ; la déconnexion l'efface. Le contrôle des permissions et de propriété des ressources reste assuré par le backend. Les identifiants de démonstration ne fonctionnent que si le jeu de données est activé, avec le mot de passe configuré au démarrage.

## Vérification effectuée

- Compilation de production Angular 21.2.0 avec TypeScript strict et `strictTemplates` : réussie.
- Tests Node du parseur SSE : 3 réussis (fragmentation caractère par caractère / CRLF, événements incomplets et données multilignes, préservation des espaces).
- Test navigateur préparé dans `tests/ui-smoke.py`, avec API simulée uniquement pour les tests : **non exécuté dans l'environnement de réalisation**, car le binaire Chromium est absent et son téléchargement a été refusé. Il ne constitue pas une preuve d'intégration avec les microservices réels.

Pour exécuter ce dernier test sur une machine équipée :

```bash
pip install playwright
python -m playwright install chromium
python -m http.server 4310 --directory dist/revisia/browser
# Dans un autre terminal :
python tests/ui-smoke.py
```

Le test parcourt la connexion, l'édition et l'approbation des questions, la publication, le tableau de bord, le passage du quiz et l'explication. Ses captures sont enregistrées dans `.visualtmp/`. Ce répertoire, `node_modules`, `.angular` et `dist` ne doivent pas être ajoutés à l'archive de sources ni au dépôt Git.
