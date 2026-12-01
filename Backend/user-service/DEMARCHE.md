# Démarche suivie pour réaliser le User Management Service

Ce document explique **dans quel ordre** le microservice a été construit et **pourquoi** chaque choix a été fait.
Il suit la même méthode que le projet du cours (`candidat`) et s'appuie sur la présentation CampusFlow (slides 16 à 19).

---

## Étape 1 : Lire la spécification (la présentation)

On ne code rien avant d'avoir relevé ce que la présentation impose pour ce service :

| Information | Source | Conséquence |
|---|---|---|
| Classes : `User, Profile, StudentProfile, Role, Permission, UserRole` | slide 18 | 6 entités JPA |
| Énumérations : `UserStatus, RoleName` | slide 18 | 2 enums |
| 8 endpoints sous `/api/users` avec leurs codes HTTP | slide 19 | contrôleur + gestion d'erreurs |
| Rôles : Admin, Étudiant, Président de club | slide 8 et 18 | `RoleName` = ADMIN, STUDENT, CLUB_PRESIDENT |
| Sync : les autres services appellent le User Service pour vérifier identité, statut, rôles | slide 19 | `GET /{id}` et `GET /{id}/roles` accessibles aux autres services |
| Async : événements `UserCreated, UserUpdated, UserDeactivated, UserRoleChanged` | slide 19 | publication RabbitMQ |
| Technologies : Spring Boot, Java 17, MySQL, Spring Security + JWT, Swagger, Docker | slides 33-34 | choix du `pom.xml` |
| Une base de données dédiée par service | slide 33 | base `campusflow_user_db` propre à ce service |

Les endpoints demandés par le professeur (**CRUD + configuration**) sont ajoutés autour de ces 8 endpoints :
liste, modification et suppression des utilisateurs, et CRUD des rôles et permissions.

---

## Étape 2 : Modéliser les données

### Diagramme de classes
```mermaid
classDiagram
    class User {
        Long id
        String email
        String passwordHash
        UserStatus status
        Instant createdAt
        Instant updatedAt
    }
    class Profile {
        Long id
        String firstName
        String lastName
        String phone
        String bio
        String avatarUrl
    }
    class StudentProfile {
        Long id
        String studentNumber
        String major
        String studyLevel
    }
    class Role {
        Long id
        RoleName name
        String description
    }
    class Permission {
        Long id
        String name
        String description
    }
    class UserRole {
        Long id
        Instant assignedAt
    }
    class UserStatus { <<enumeration>> ACTIVE INACTIVE SUSPENDED }
    class RoleName { <<enumeration>> ADMIN STUDENT CLUB_PRESIDENT }

    User "1" -- "1" Profile
    Profile "1" -- "0..1" StudentProfile
    User "1" -- "*" UserRole
    Role "1" -- "*" UserRole
    Role "*" -- "*" Permission
    User --> UserStatus
    Role --> RoleName
```

### Choix de conception
- **`User` ↔ `Profile` : one-to-one.** Séparer le compte (identifiants, statut) des informations personnelles : on peut modifier le profil sans toucher aux données de sécurité. `Profile` porte la clé étrangère `user_id`. C'est le même principe que `Candidate` ↔ `Address` dans le cours.
- **`Profile` ↔ `StudentProfile` : one-to-one optionnel.** Les informations universitaires (numéro d'étudiant, filière, niveau) ne concernent que les étudiants.
- **`User` ↔ `Role` : many-to-many via l'entité `UserRole`.** On a choisi une entité d'association (et non un simple `@ManyToMany`) car la présentation la nomme et qu'elle permet de stocker la date d'attribution du rôle. Une contrainte unique `(user_id, role_id)` empêche les doublons.
- **`Role` ↔ `Permission` : many-to-many** (table `role_permissions`). Un rôle regroupe des droits ; modifier les droits d'un rôle ne demande aucun changement de code.
- **Table `users`** (et non `user`) : `user` est un mot réservé en SQL.
- **Mot de passe** : seul le hash BCrypt est stocké (`password_hash`).
- **Cascade** : supprimer un `User` supprime son profil, son profil étudiant et ses attributions de rôles (`cascade = ALL` + `orphanRemoval`).

---

## Étape 3 : Choisir l'architecture en couches

Même organisation que `candidat` et `job` :

```
Requête HTTP → Controller → Service → Repository → Base MySQL
                  ↑            ↑
                 DTO        Mapper (entité ↔ DTO)
```

| Couche | Responsabilité | Pourquoi séparée |
|---|---|---|
| **Controller** | reçoit la requête, valide le JSON (`@Valid`), vérifie les droits (`@PreAuthorize`), retourne le bon code HTTP | aucune logique métier ici |
| **Service** | règles métier (email unique, rôle déjà attribué, interdiction de se suspendre soi-même...), transactions | testable, réutilisable |
| **Repository** | accès base via Spring Data JPA (`findByEmailIgnoreCase`...) | pas de SQL à écrire |
| **DTO (records)** | ce que l'API reçoit et renvoie | on n'expose jamais l'entité (donc jamais `passwordHash`) |
| **Mapper** | conversion entité ↔ DTO | un seul endroit à modifier |
| **Exception** | `GlobalExceptionHandler` : transforme les erreurs en réponses HTTP propres | réponses cohérentes (format RFC 7807) |

---

## Étape 4 : Configurer le projet

### 4.1 `pom.xml`
Mêmes bases que les microservices du cours (Spring Boot 3.2.5, Java 17, BOM Spring Cloud 2023.0.4, springdoc 2.5.0) avec :
`web` (REST), `data-jpa` (persistance), `validation`, `security`, `netflix-eureka-client` (découverte de services, atelier n°6), `amqp` (RabbitMQ), `mysql-connector-j`, `jjwt` (JWT), `springdoc` (Swagger), et `h2` en scope **test** seulement.

### 4.2 `application.properties`
- port `8081`, nom `user-service` ;
- connexion MySQL (XAMPP) avec `createDatabaseIfNotExist=true` : la base se crée toute seule ;
- `ddl-auto=update` : Hibernate crée les tables à partir des entités ;
- `open-in-view=false` : bonne pratique (pas de requêtes SQL cachées dans la couche web) ;
- **Eureka** : `spring.application.name=user-service` + `eureka.client.service-url.defaultZone` + `@EnableDiscoveryClient` sur la classe main. C'est ce nom qui permet à la Gateway d'écrire `lb://user-service` (atelier, Partie 3) ;
- paramètres Swagger. La doc OpenAPI est servie sous `/api/users/v3/api-docs` : la Gateway route `/api/users/**`, donc `url: /api/users/v3/api-docs` fonctionne dans le portail Swagger unifié (atelier, Partie 4) ;
- paramètres propres à CampusFlow : secret et durée du JWT, compte admin, activation de RabbitMQ ;
- les valeurs sensibles (`JWT_SECRET`, `ADMIN_PASSWORD`) peuvent être remplacées par des **variables d'environnement** : on ne met pas de secret réel dans le dépôt Git.

### 4.3 Données de départ (`BootstrapService`)
Au démarrage, si elles n'existent pas : permissions, 3 rôles, compte administrateur.
Sans cela, personne ne pourrait attribuer le rôle ADMIN ni même s'inscrire (l'inscription donne le rôle STUDENT, qui doit déjà exister). L'opération est **idempotente** : la relancer ne crée pas de doublons.

### 4.4 Docker
`Dockerfile` (compilation Maven puis image JRE légère) et `docker-compose.yml` (MySQL + RabbitMQ + service) : c'est ce que prévoit la slide « Technologies ».

---

## Étape 5 : Écrire le code, couche par couche

Ordre suivi (du plus « bas » au plus « haut », comme dans le cours) :

1. **Entités** : annotations JPA (`@Entity`, `@OneToOne`, `@ManyToMany`, `@Enumerated(STRING)`), méthodes qui gardent les deux côtés d'une relation synchronisés (`User.setProfile`).
2. **Repositories** : requêtes dérivées du nom des méthodes (`existsByEmailIgnoreCase`...).
3. **DTO** : `record` Java + contraintes Bean Validation (`@NotBlank`, `@Email`, `@Pattern`, `@Size`) + `@Schema` pour Swagger.
4. **Exceptions + `GlobalExceptionHandler`** : 400 (validation), 401, 403, 404, 409.
5. **Mapper** : conversions entité ↔ DTO.
6. **Services** : logique métier, `@Transactional`.
7. **Contrôleurs** : endpoints + annotations Swagger (`@Operation`, `@ApiResponse`).

### Règles métier implémentées
| Règle | Code HTTP |
|---|---|
| Email déjà utilisé (insensible à la casse) / numéro d'étudiant déjà utilisé | 409 |
| Mot de passe < 8 caractères ou sans lettre + chiffre ; email invalide | 400 |
| Mauvais email **ou** mauvais mot de passe (même message : on ne révèle pas quels comptes existent) | 401 |
| Compte INACTIVE ou SUSPENDED : connexion refusée | 403 |
| Rôle déjà possédé / rôle inexistant / rôle non possédé | 409 / 400 / 404 |
| Un admin ne peut pas changer son propre statut ni retirer son propre rôle ADMIN | 403 |
| Supprimer un rôle encore attribué, ou une permission encore utilisée | 409 |

---

## Étape 6 : Sécurité (Spring Security + JWT)

### Principe de l'authentification
```
1. POST /api/users/login  {email, password}
2. AuthService : cherche l'utilisateur → BCrypt.matches(password, hash) → statut ACTIVE ?
3. JwtService  : génère un token signé (HS256) contenant id, email, rôles, date d'expiration
4. Le client envoie ensuite  Authorization: Bearer <token>  à chaque requête
5. JwtAuthenticationFilter : valide la signature et l'expiration, recharge l'utilisateur en base
   et le place dans le SecurityContext
6. @PreAuthorize vérifie les droits de la route (ADMIN ? lui-même ?)
```

### Points importants
- **API stateless** : pas de session ni de cookie, donc le CSRF est désactivé (`csrf.disable()`) ; c'est le token qui authentifie.
- **BCrypt** : hachage lent avec sel intégré ; deux utilisateurs ayant le même mot de passe n'ont pas le même hash.
- **Rechargement de l'utilisateur à chaque requête** : si un admin suspend un compte, le token déjà émis cesse de fonctionner immédiatement (testé dans `suspendedAccountCannotLoginAndOldTokenStopsWorking`).
- **401 ≠ 403** : 401 = « je ne sais pas qui tu es » (token absent/invalide) ; 403 = « je sais qui tu es, mais tu n'as pas le droit ».
- **Routes publiques** : uniquement `register`, `login` et Swagger.
- **Lecture ouverte aux utilisateurs connectés** pour `GET /{id}`, `/{id}/profile`, `/{id}/roles` : la présentation demande que les autres microservices puissent vérifier l'identité, le statut et les rôles d'un utilisateur (ils transmettent le JWT). Modification et administration restent protégées. Si l'équipe préfère restreindre, il suffit d'ajouter un `@PreAuthorize`.
- **Secret JWT partagé** : la Gateway ou les autres services doivent connaître la même clé (`JWT_SECRET`) pour valider les tokens.

---

## Étape 7 : Communication asynchrone (RabbitMQ)

La présentation indique que le User Service **publie** quatre événements. L'implémentation :

- `UserEvent` : message JSON (type, userId, email, statut, rôles, date) : **jamais de donnée sensible** ;
- les services métier publient l'événement avec `ApplicationEventPublisher` ;
- `UserEventListener` l'envoie **après le commit** (`AFTER_COMMIT`) : si la transaction est annulée, aucun message parasite n'est publié ;
- deux publishers interchangeables selon `campusflow.messaging.enabled` :
  - `false` (défaut) : `LoggingUserEventPublisher` écrit dans les logs → le service fonctionne **sans broker** (pratique pour développer et tester) ;
  - `true` : `RabbitUserEventPublisher` publie dans l'exchange topic `campusflow.events` avec les clés `user.created`, `user.updated`, `user.deactivated`, `user.role.changed`. Le Notification Service n'aura qu'à créer une file liée à `user.#`.

---

## Étape 8 : Documenter avec Swagger
`OpenApiConfig` définit le titre, la description et le schéma de sécurité « Bearer JWT » (bouton **Authorize**).
Chaque endpoint a `@Operation` et `@ApiResponse` pour chaque code possible, comme dans les contrôleurs du cours.

---

## Étape 9 : Tester
`UserApiIntegrationTest` : tests d'intégration avec `MockMvc` (même style que `CandidatApiIntegrationTest`), sur H2 en mémoire pour ne pas dépendre de MySQL. 17 scénarios : inscription et validation, doublons, login 200/401/403, routes sans token, droits « lui-même » et ADMIN, profil, rôles, statut, suppression, CRUD rôles/permissions, Swagger.
Lancer : `mvn test`.

---

## Étape 10 : Intégrer avec le reste du projet (atelier API Gateway)
1. **Eureka** : démarrer l'Eureka Server (`localhost:8761`), puis le User Service : il apparaît dans le tableau de bord sous le nom `USER-SERVICE`.
2. **API Gateway** : ajouter la route `Path=/api/users/**, /api/roles/**, /api/permissions/**` vers `lb://user-service` (README §7, méthodes 1 et 2 de l'atelier). Le chemin est conservé tel quel : les contrôleurs portent déjà `/api/users`.
3. **Swagger unifié** : ajouter `User → /api/users/v3/api-docs` dans `springdoc.swagger-ui.urls` de la Gateway.
4. **Postman** : importer `docs/CampusFlow-User-Service.postman_collection.json` et l'exécuter via la Gateway (`http://localhost:8085`).
5. **Autres microservices** (Club, Event, Réservation...) : appeler `GET /api/users/{id}` en transmettant le JWT de l'utilisateur pour vérifier qu'il existe et que son statut est `ACTIVE`, et `GET /api/users/{id}/roles` pour ses rôles/permissions.
6. **Notification Service** : s'abonner à `user.#` sur l'exchange `campusflow.events`.
7. **Git** : le dossier est à placer dans `Backend/user-service/` du dépôt `campusflow-classe-groupe` (slide 35).

---

## Questions probables du professeur

**Pourquoi des DTO plutôt que renvoyer les entités ?**
Pour ne jamais exposer `passwordHash`, éviter les boucles JSON infinies (User ↔ Profile) et pouvoir faire évoluer la base sans casser l'API.

**Pourquoi stocker un hash et pas le mot de passe ?**
Si la base fuite, les mots de passe restent protégés. BCrypt est lent exprès (résiste au brute-force) et ajoute un sel aléatoire.

**Qu'est-ce qu'un JWT et pourquoi pas une session ?**
Un token signé contenant l'identité et les rôles. Le serveur ne garde pas d'état : adapté aux microservices qui doivent chacun pouvoir vérifier l'utilisateur sans partager de session.

**Différence entre 401 et 403 ? Entre 400 et 409 ?**
401 non authentifié, 403 authentifié mais interdit. 400 requête mal formée/invalide, 409 conflit avec l'état actuel (email déjà pris).

**Pourquoi la Gateway utilise `lb://user-service` plutôt que `http://localhost:8081` ?**
`lb://` demande à Eureka l'adresse réelle des instances de `user-service` : si le port ou l'IP change, ou si on lance plusieurs instances, la Gateway s'adapte et répartit la charge (Spring Cloud LoadBalancer). Avec l'URL fixe (configuration statique), il faut modifier la Gateway à chaque changement.

**Pourquoi le chemin `/api/users/v3/api-docs` pour la doc ?**
La Gateway ne transmet à un service que les chemins de ses routes (`/api/users/**`). En plaçant la doc OpenAPI sous ce préfixe, elle est joignable à travers la Gateway et agrégeable dans le portail Swagger unique.

**Pourquoi une base de données par microservice ?**
Chaque service est indépendant (déploiement, panne, évolution). Les autres services ne référencent un utilisateur que par son `userId` : aucune clé étrangère entre bases.

**Pourquoi publier les événements après le commit ?**
Pour ne jamais annoncer un changement qui a finalement été annulé par la base.

**Comment un autre microservice sait-il qu'un utilisateur est suspendu ?**
Synchrone : il appelle `GET /api/users/{id}` et lit `status`. Asynchrone : il écoute `UserDeactivated`.

**Pourquoi `@Transactional(readOnly = true)` sur les lectures ?**
Optimisation Hibernate (pas de vérification des modifications) et intention claire dans le code.
