# Service des tentatives, résultats et suivi

## REST

Toutes les routes `/api/attempts` exigent le rôle `STUDENT`.

- `POST /api/attempts` reçoit `quizId` et `answers`, liste d'objets `{questionId, selectedIndex}`.
- `GET /api/attempts` renvoie l'historique de l'étudiant connecté.
- `GET /api/attempts/{id}` renvoie sa tentative et le corrigé.
- `GET /api/attempts/{id}/questions/{questionId}/explanation` diffuse l'explication validée, pour une réponse incorrecte seulement.

Le calcul compare les sélections aux bonnes réponses transmises par le service quiz via une route interne protégée. Toute question absente, dupliquée, étrangère ou dont l'index est hors de `[0,3]` provoque un rejet. Chaque bonne réponse vaut un point ; la note sur 20 est `20 × bonnes réponses / nombre de questions`, arrondie à deux décimales.

La tentative conserve un instantané du libellé, des options, de la bonne réponse et de l'explication approuvée. Aucune décision de notation ne repose sur une note ou un corrigé fourni par le navigateur.

## GraphQL

`POST /graphql`, avec `Authorization: Bearer <token>` :

```graphql
query {
  publishedQuizzes {
    id title difficulty questionCount publishedAt
  }
}
```

Le tableau de bord est réservé à l'enseignant propriétaire du quiz publié :

```graphql
query Suivi($quizId: ID!) {
  dashboard(quizId: $quizId) {
    quizId title attempts average
    mostMissed { questionId prompt wrong total rate }
  }
}
```

`average` est sur 20 ; `rate` est le pourcentage de réponses incorrectes, de 0 à 100. Les questions sont triées par nombre d'erreurs décroissant. En l'absence de tentatives, les statistiques valent zéro.

## Diffusion des explications

La réponse HTTP est `text/event-stream`. Chaque mot produit un événement `token` contenant un objet JSON `{"token":"mot "}`. Un événement `done` termine le flux. La diffusion emploie un thread virtuel, interrompu à la fermeture de la connexion ou au dépassement du délai.

L'explication a été générée en amont, relue par l'enseignant et copiée dans la tentative. Le flux ne déclenche pas une nouvelle réponse du modèle. Ce choix garantit qu'aucun contenu non validé ne parvient aux étudiants.

## Configuration et tests

Port `8093`, base PostgreSQL `attempt`. Variables communes et `QUIZ_URL` pour la communication interne authentifiée par `X-Service-Token`.

Les tests couvrent les notes, les questionnaires non publiés/non approuvés, les réponses invalides, la stabilité des instantanés, les accès à une tentative étrangère, les droits du propriétaire du tableau de bord et les agrégats statistiques.
