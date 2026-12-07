# Cours de démonstration : ingénierie Web et RévisIA

## 1. Le Web et les échanges HTTP

HTTP organise les échanges de requêtes et de réponses entre un client et un serveur. Une requête indique une méthode, une adresse, des en-têtes et parfois un corps. La réponse contient un code de statut et, lorsque cela est nécessaire, une représentation de la ressource.

La méthode GET sert à consulter une ressource et ne doit pas modifier son état métier. POST permet notamment de soumettre un formulaire ou de demander la création d’une ressource. PUT représente le remplacement d’une représentation ; PATCH une modification partielle ; DELETE une suppression.

Le statut 200 indique un succès courant. Le statut 201 Created confirme la création d’une ressource. Le statut 202 Accepted signifie que la demande a été acceptée mais que son traitement n’est pas encore terminé. Une tâche longue peut donc répondre immédiatement en 202 avec un identifiant de suivi. Les statuts 401, 403 et 404 correspondent respectivement à une authentification requise ou invalide, un accès interdit et une ressource introuvable.

## 2. Données et architecture en services

Une clé primaire identifie chaque ligne de manière unique dans une table. Une clé étrangère relie des lignes lorsque les données appartiennent à la même base et qu’une contrainte relationnelle est pertinente.

Dans une architecture en microservices, chaque service possède une responsabilité métier précise. Il gère ses propres données et expose des contrats d’échange. Les autres services ne modifient pas directement ses tables. Cette séparation limite le couplage et rend les responsabilités explicites.

Une API Gateway constitue un point d’entrée qui route les appels du navigateur vers les services. Elle ne remplace ni les bases ni les vérifications métier. Un service de découverte maintient un registre des instances disponibles. Un serveur de configuration fournit des paramètres partagés.

## 3. REST, GraphQL et gRPC

REST représente les ressources par des adresses et utilise les méthodes HTTP pour les opérations. Les commandes de création, les modifications et le dépôt d’un fichier se prêtent bien à des API REST.

GraphQL décrit un schéma typé dans lequel le client sélectionne les champs qu’il souhaite recevoir. Une requête peut demander les données utiles à un catalogue ou à un tableau de bord. Les règles d’autorisation restent vérifiées sur le serveur.

gRPC utilise un contrat Protocol Buffers écrit dans un fichier .proto. Le contrat décrit les messages et les opérations du service. Des outils génèrent les classes clientes et serveurs. Dans RévisIA, le service Quiz demande au service IA de produire des questions par gRPC.

## 4. Travail asynchrone et validation humaine

Une génération de quiz peut durer plus longtemps qu’une interaction HTTP ordinaire. L’application enregistre d’abord la demande dans la base, répond en 202, puis un worker traite le travail. La persistance permet de retrouver les tâches en attente après un redémarrage.

Un bail limité dans le temps permet de détecter un travail abandonné. Un jeton propre à chaque exécution empêche une réponse tardive de remplacer le résultat d’une nouvelle exécution. Les reprises sont limitées pour éviter une boucle permanente.

Le principe de RévisIA est que l’IA propose et que l’enseignant décide. Le modèle prépare un brouillon contenant les questions, les quatre choix, la bonne réponse et l’explication. L’enseignant relit et approuve explicitement chaque question avant publication. Modifier le contenu retire l’approbation précédente : la nouvelle version doit être relue.

Un format JSON valide ne prouve pas qu’une question est exploitable. Il faut également vérifier le nombre de questions, les choix distincts et non vides, l’indice de réponse et la présence d’une explication. La validation structurelle ne remplace pas la validation pédagogique.

## 5. Authentification et contrôle des accès

Un JWT signé contient des informations dont le serveur peut vérifier l’intégrité. Sa signature ne rend pas son contenu confidentiel. Le serveur vérifie notamment la signature, l’émetteur et la date d’expiration. Un rôle détermine les opérations autorisées.

BCrypt sert à hacher les mots de passe avec un sel et un coût de calcul. Le système conserve le hachage et compare les tentatives de connexion à cette valeur. Il ne renvoie jamais le mot de passe au navigateur.

Le contrôle du rôle ne suffit pas. Un enseignant ne peut modifier que ses propres quiz et un étudiant ne peut consulter que ses propres tentatives. Masquer un bouton ou utiliser un UUID ne remplace pas la vérification du propriétaire côté serveur.

La note doit être calculée sur le serveur, car l’utilisateur peut modifier le navigateur et les requêtes qu’il envoie. Le client soumet les choix, puis le serveur les compare au corrigé approuvé.

## 6. Correction, suivi et affichage progressif

Pour N questions de même poids, le score compte les réponses correctes et la note sur vingt vaut 20 multiplié par le score puis divisé par N. Avec quatre réponses correctes sur cinq, la note est 16 sur 20. Aucune pénalité supplémentaire n’est appliquée aux réponses incorrectes.

Le tableau de bord présente le nombre de tentatives et la moyenne des notes. Le taux d’erreur d’une question est le nombre de réponses incorrectes divisé par le nombre de réponses reçues, multiplié par cent. Une question ratée par tous les répondants a donc un taux d’erreur de 100 pour cent.

Une tentative conserve un instantané du questionnaire et du corrigé utilisés. Cet instantané permet de justifier la note dans le temps et de retrouver le contexte exact de la correction.

Server-Sent Events, ou SSE, permet de maintenir une réponse HTTP ouverte pour transmettre des événements progressivement. RévisIA envoie ainsi les mots de l’explication déjà approuvée. L’affichage progressif ne signifie pas que le modèle invente une nouvelle explication pendant la consultation. La validation humaine préalable reste respectée.
