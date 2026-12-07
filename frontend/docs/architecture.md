# Architecture de RévisIA

![Architecture complète](architecture.svg)

Les trois services techniques exigés sont **Config Server, Eureka et API Gateway**. Le service Identité est un service technique supplémentaire. Les quatre services métier sont **Cours, Quiz, Tentatives et IA**. `common` et `ai-contract` sont des bibliothèques, pas des microservices supplémentaires.

Les services s'enregistrent auprès d'Eureka. Le gateway utilise leurs noms pour router les requêtes. Les clients Config Server chargent les paramètres partagés ; les secrets proviennent de l'environnement. Pour la lisibilité du schéma, ces liaisons transversales ne sont pas répétées sur chaque boîte.

La base PostgreSQL contient quatre bases logiques appartenant à des utilisateurs distincts. Aucun service ne lit directement les tables d'un autre. Le service IA est sans état métier persistant. Les PDF originaux utilisent un volume distinct, les métadonnées et le texte extrait restent dans la base Cours.

## Protocoles utilisés

| Protocole | Usage vérifiable |
|---|---|
| REST | Connexion, dépôt PDF, création et validation des quiz, soumission des tentatives |
| GraphQL | Catalogue publié et agrégation du tableau de bord enseignant via `POST /graphql` |
| gRPC | Appel typé du service Quiz au service IA, contrat `backend/ai-contract/src/main/proto/quiz_ai.proto` |
| SSE | Diffusion progressive d'une explication déjà validée par l'enseignant |

Le service IA utilise le protocole HTTP d'Ollama pour demander une sortie JSON structurée. La communication métier entre Quiz et IA est bien gRPC.

## Cycle de vie

```mermaid
stateDiagram-v2
    [*] --> QUEUED: demande persistée
    QUEUED --> GENERATING: réservation du travail
    GENERATING --> DRAFT: sortie IA contrôlée
    GENERATING --> FAILED: erreur
    GENERATING --> QUEUED: bail expiré et reprise autorisée
    FAILED --> QUEUED: relance par enseignant
    DRAFT --> DRAFT: correction ou approbation
    DRAFT --> PUBLISHED: toutes les questions approuvées
    PUBLISHED --> [*]
```

Une publication est immutable. Le contenu d'une tentative constitue un instantané du corrigé publié. L'étudiant ne reçoit ni les brouillons ni les indices de correction avant la soumission de sa tentative.
