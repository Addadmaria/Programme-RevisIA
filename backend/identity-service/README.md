# Service d'identité

Responsabilités : connexion, émission de jetons JWT signés et consultation du profil courant.

- `POST /api/auth/login` : `{ "email": "teacher@revisia.local", "password": "RevisIA2026!" }`.
- `GET /api/auth/me` : en-tête `Authorization: Bearer <token>`.
- Les mots de passe sont hachés avec BCrypt. Le rôle du jeton provient de la base, jamais du formulaire de connexion.
- Les jetons portent l'émetteur `revisia`, l'identifiant du compte, son rôle et une expiration à deux heures.

## Données de démonstration

Si `SEED_DEMO=true`, le démarrage crée un enseignant et 30 étudiants. Les noms des étudiants sont tirés au hasard avec une graine fixe (`2026`) pour reproduire les démonstrations. Les identifiants sont stables et un redémarrage ne duplique pas les comptes.

| Profil | Adresse | Mot de passe de démonstration |
| --- | --- | --- |
| Enseignant | `teacher@revisia.local` | `RevisIA2026!` |
| Étudiant | `student01@revisia.local` à `student30@revisia.local` | `RevisIA2026!` |

Le mot de passe initial se configure avec `DEMO_PASSWORD`. Une fois les comptes créés, changer cette variable ne modifie pas leurs mots de passe enregistrés. Les valeurs locales livrées servent uniquement à la démonstration.

## Configuration

Port `8090`, base PostgreSQL `identity`. Variables : `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `SERVICE_TOKEN`, `SEED_DEMO`, `DEMO_PASSWORD`, `CONFIG_SERVER_URL`, `EUREKA_URL`.

`JWT_SECRET` doit être identique dans les services et contenir au moins 32 octets. Le service refuse une clé trop courte. En déploiement public, remplacer les identifiants de démonstration et utiliser HTTPS ; une solution OIDC avec clés asymétriques est une évolution recommandée.

## Tests

`AuthServiceTest` vérifie une vraie signature HS256, les rôles/expiration et les échecs de connexion. `DemoSeederTest` vérifie 30 étudiants, un enseignant, les hachages et l'absence de duplication au redémarrage.
