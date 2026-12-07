# Contrats API de RévisIA

## Versions et modules
Java 21, Maven multi-modules, Spring Boot 4.2.0 / Cloud 2026.0.0; Angular 21.2 / TS 5.9 / RxJS 7.8.
Groupe Maven `org.revisia`, version `1.0.0`. Modules sous backend/: common, ai-contract, config-server (8888), discovery-server (8761), gateway (8080), identity-service (8090), course-service (8091), quiz-service (8092), attempt-service (8093), ai-service (HTTP8094 + gRPC9094).
PostgreSQL : bases séparées identity, course, quiz, attempt et utilisateurs dédiés dans Compose. Schéma JPA update (démonstration), fichiers persistés dans /data/courses.

## Authentification commune
`common` fournit `org.revisia.common.ApiSecurityConfig`, `CurrentUser.id(Authentication)` (String UUID), `ServiceTokenFilter`, `ApiExceptionHandler`.
Les apps MVC scannent leur paquet + `org.revisia.common`. `@PreAuthorize("hasRole('TEACHER')")` / STUDENT. JWT HS256 issuer `revisia`, sub UUID, claim role TEACHER/STUDENT. Config `app.jwt-secret` / JWT_SECRET >=32 caractères. Commun fournit JwtDecoder, pas JwtEncoder (identity le crée).
`/api/auth/login` et `/actuator/health` publics. `/internal/**` exige ROLE_SERVICE via en-tête `X-Service-Token` égal à `app.service-token`/SERVICE_TOKEN. Aucun appel interne par simple JWT utilisateur. Autres routes authentifiées. Utiliser `ResponseStatusException` pour 400/403/404/409.
HTTP interne avec Spring RestClient (builder bean créé par module si nécessaire), header X-Service-Token. URL properties `app.course-url`, `app.quiz-url`, defaults localhost8091/8092. Temps HTTP limités.

## Identité
POST /api/auth/login {email,password} -> {token,expiresIn:7200,user:{id,email,fullName,role}}.
GET /api/auth/me -> {id,email,fullName,role}.
Seed conditionnel app.seed-demo=true: 1 enseignant teacher@revisia.local + student01@revisia.local ... student30@revisia.local, noms aléatoires reproductibles; mot de passe env DEMO_PASSWORD (défaut RevisIA2026!), BCrypt. Aucun secret réel commité.

## Cours
POST /api/teacher/courses multipart `file` (PDF) et `title` -> 201 {id,title,teacherId,createdAt,fileName}.
GET /api/teacher/courses -> liste de ces objets (cours du professeur connecté uniquement).
GET /internal/courses/{id} -> {id,title,teacherId,text}.
Validation PDF taille 10 Mo maximum, PDFBox3 Loader.loadPDF, extraction <=120000 caractères et pages<=200; refuser scans vides avec message. Fichiers nommés UUID. Répertoire config app.upload-dir.

## Quiz
POST /api/teacher/quizzes {courseId,title,difficulty:EASY|MEDIUM|HARD,questionCount:5..20} -> 202 Quiz complet.
GET /api/teacher/quizzes -> Quiz[] du propriétaire; GET /api/teacher/quizzes/{id} -> Quiz.
Quiz = {id,courseId,teacherId,title,difficulty,status:QUEUED|GENERATING|DRAFT|FAILED|PUBLISHED,questionCount,generationSource,errorMessage,createdAt,publishedAt,questions:Question[]}.
Question = {id,prompt,options:[4 textes],correctIndex:0..3,explanation,approved:boolean}.
PUT /api/teacher/quizzes/{id}/questions/{qid} {prompt,options,correctIndex,explanation} -> Quiz ; annule approbation de cette question.
POST /api/teacher/quizzes/{id}/questions/{qid}/approve (sans corps) -> Quiz.
DELETE /api/teacher/quizzes/{id}/questions/{qid} -> Quiz.
POST /api/teacher/quizzes/{id}/publish (sans corps) -> Quiz; exige DRAFT, 5..20 questions et toutes validées; publication immutable.
POST /api/teacher/quizzes/{id}/retry -> Quiz; seulement FAILED; relance le même nombre de questions.
Tous les appels enseignant contrôlent teacherId; édition interdite pour quiz publié ou job non terminé.
POST génération répond immédiatement après persistance du job, worker @Scheduled toutes2s, durable en DB, claim atomique/verrou, reprises bornées après timeout; aucune transaction DB pendant appel IA.
GET /api/quizzes -> PublishedSummary[] publiés (authenticated).
GET /api/quizzes/{id} -> {id,title,difficulty,questions:[{id,prompt,options}]} UNIQUEMENT PUBLISHED, sans clé ni explication.
GET /internal/quizzes -> PublishedSummary[].
PublishedSummary={id,title,difficulty,questionCount,publishedAt}.
GET /internal/quizzes/{id}/grading -> Quiz complet; seulement PUBLISHED.

## gRPC
Module ai-contract proto `quiz_ai.proto`, java_package org.revisia.proto, java_multiple_files true.
service QuizGenerator { rpc Generate(GenerateRequest) returns (GenerateReply); }
GenerateRequest {string course_text=1; string difficulty=2; int32 question_count=3;}
GenerateReply {repeated QuestionDraft questions=1; string source=2;}
QuestionDraft {string prompt=1; repeated string options=2; int32 correct_index=3; string explanation=4;}
Client blocking stub avec deadline 180s, header x-service-token via MetadataUtils.newAttachHeadersInterceptor.
AI_HOST localhost, AI_GRPC_PORT9094, app.ai-host/app.ai-grpc-port. Max texte120000, validation sortie (count,4options,index,explication). Mode ollama (par défaut): JSON schema + texte traité comme données; mode fixture explicit pour démo déterministe, jamais présenté comme génération IA réelle. Génère aussi l'explication à valider.

## Tentatives et GraphQL
POST /api/attempts {quizId,answers:[{questionId,selectedIndex}]} -> 201 AttemptResult.
Chaque question répondue une fois, toutes les questions attendues, index0..3, aucune question étrangère. Appel grading interne; snapshot complet questions/réponses/explication validée gardé dans DB; note calculée côté serveur.
AttemptResult={id,quizId,title,score,total,grade20,submittedAt,answers:[{questionId,prompt,options,selectedIndex,correctIndex,correct}]}.
GET /api/attempts -> AttemptResult[] à soi; GET /api/attempts/{id} à soi.
GET /api/attempts/{aid}/questions/{qid}/explanation -> SSE pour question ratée appartenant à la tentative du connecté. Chaque événement `event: token`, `data: {"token":"mot "}`; fin `event: done`, `data: {}`. Aucun nouvel appel IA ici: contenu déjà validé. Non-bloquant SseEmitter + thread virtuel, annulation timeout.
POST /graphql (attempt-service) :
Query.publishedQuizzes: [PublishedQuiz!]! (authentifié), PublishedQuiz{id:ID!,title:String!,difficulty:String!,questionCount:Int!,publishedAt:String}
Query.dashboard(quizId:ID!): Dashboard! (enseignant propriétaire uniquement, vérifié via quiz grading interne).
Dashboard{quizId:ID!,title:String!,attempts:Int!,average:Float!,mostMissed:[QuestionStat!]!}
QuestionStat{questionId:ID!,prompt:String!,wrong:Int!,total:Int!,rate:Float!} (rate=0..100, average sur20).

## Frontend
Port4200 dev proxy /api,/graphql ->8080. Build nginx port80 proxygateway.
Login + espace enseignant (upload, génération, polling tant que QUEUED/GENERATING, relecture/édition/approbation publication, dashboardGraphQL) + étudiant (catalogueGraphQL, quiz, résultat, SSEfetch Authorization Bearer).
Angular standalone >=4 composants réels, responsive, accessibilité labels/focus, interfacesFrench, illustrationSVG originale. Auth en mémoire/sessionStorage (démo), logout supprime. Jamais résoudre vraie réponse côté client avant tentative.

