# user-service : CampusFlow, User Management Service

Microservice **Spring Boot 3.2 / Java 17** : comptes utilisateurs, profils, rôles, permissions et
authentification **JWT**. Base de données dédiée **MySQL** (`campusflow_user_db`), documentation **Swagger**.

> Responsable : Ben Atig Rana : voir `DEMARCHE.md` pour les étapes de réalisation et les choix expliqués.

## 1. Lancer le service

Prérequis : JDK 17, Maven, MySQL (XAMPP démarré sur `localhost:3306`, utilisateur `root` sans mot de passe) et, pour passer par la Gateway, l'Eureka Server du cours (`localhost:8761`).

```bash
mvn spring-boot:run
```
La base `campusflow_user_db` est créée automatiquement (`createDatabaseIfNotExist=true`) et les tables par Hibernate
(`ddl-auto=update`). Au démarrage, `BootstrapService` crée (une seule fois) :
- les **permissions** et les **3 rôles** ADMIN / STUDENT / CLUB_PRESIDENT ;
- un compte **administrateur** : `admin@campusflow.tn` / `Admin@12345` (modifiable dans `application.properties`).

| Quoi | URL |
|---|---|
| Swagger UI | http://localhost:8081/swagger-ui.html |
| OpenAPI JSON | http://localhost:8081/api/users/v3/api-docs |

**Tester dans Swagger** : `POST /api/users/login` → copier `accessToken` → bouton **Authorize** → coller le token.
Un fichier de requêtes prêtes à l'emploi est fourni : `docs/user-service.http`.

### Avec Docker (MySQL + RabbitMQ + service)
```bash
docker compose up --build
```

## 2. Endpoints

Le préfixe `/api/users` correspond à la présentation (slide 19). Les lignes marquées ⭐ sont celles de la présentation.

| Méthode | Chemin | Qui peut appeler | Codes |
|---|---|---|---|
| ⭐ POST | `/api/users/register` | public | 201, 400, 409 |
| ⭐ POST | `/api/users/login` | public | 200, 400, 401, 403 (compte suspendu) |
| GET | `/api/users?status=` | ADMIN | 200, 401, 403 |
| ⭐ GET | `/api/users/{id}` | utilisateur connecté | 200, 401, 404 |
| PUT | `/api/users/{id}` (email) | lui-même ou ADMIN | 200, 400, 403, 404, 409 |
| DELETE | `/api/users/{id}` | ADMIN | 204, 403, 404 |
| ⭐ GET | `/api/users/{id}/profile` | utilisateur connecté | 200, 404 |
| ⭐ PUT | `/api/users/{id}/profile` | lui-même ou ADMIN | 200, 400, 403, 404, 409 |
| ⭐ GET | `/api/users/{id}/roles` | utilisateur connecté | 200, 404 |
| ⭐ POST | `/api/users/{id}/roles` | ADMIN | 201, 400, 403, 404, 409 |
| DELETE | `/api/users/{id}/roles/{roleName}` | ADMIN | 200, 403, 404 |
| ⭐ PATCH | `/api/users/{id}/status` | ADMIN | 200, 400, 403, 404 |
| GET / POST | `/api/roles` | ADMIN | 200, 201, 400, 404, 409 |
| GET / PUT / DELETE | `/api/roles/{id}` | ADMIN | 200, 204, 400, 404, 409 |
| GET / POST | `/api/permissions` | ADMIN | 200, 201, 400, 409 |
| GET / PUT / DELETE | `/api/permissions/{id}` | ADMIN | 200, 204, 400, 404, 409 |

Les erreurs sont au format RFC 7807 (`application/problem+json`), comme dans le projet du cours.

### Exemple
```json
POST /api/users/register
{
  "email": "rana@campusflow.tn",
  "password": "Student123",
  "firstName": "Rana",
  "lastName": "Ben Atig",
  "phone": "+21620123456",
  "studentProfile": { "studentNumber": "21IT0457", "major": "Génie logiciel", "studyLevel": "3ème année" }
}
```

## 3. Rôles et permissions (données de départ)

| Rôle | Permissions |
|---|---|
| STUDENT | EVENT_REGISTER, CLUB_JOIN, RESERVATION_REQUEST, RIDE_PROPOSE, RIDE_BOOK, LOSTFOUND_DECLARE, LOSTFOUND_CLAIM |
| CLUB_PRESIDENT | celles de STUDENT + CLUB_CREATE, CLUB_MEMBERSHIP_MANAGE, EVENT_CREATE |
| ADMIN | toutes + USER_MANAGE, ROLE_MANAGE, ROOM_MANAGE, RESERVATION_MANAGE, EVENT_MANAGE |

Tout nouvel inscrit reçoit **STUDENT** ; seul un ADMIN peut ajouter CLUB_PRESIDENT ou ADMIN.

## 4. Configuration (`src/main/resources/application.properties`)

| Propriété | Rôle | Valeur par défaut |
|---|---|---|
| `server.port` | port du service | `8081` |
| `spring.datasource.*` | connexion MySQL | `localhost:3306`, `root`, mot de passe vide |
| `spring.jpa.hibernate.ddl-auto` | création des tables | `update` |
| `campusflow.jwt.secret` | clé de signature des JWT (≥ 32 caractères) : variable `JWT_SECRET` | clé de dev |
| `campusflow.jwt.expiration-minutes` | durée de vie du token | `60` |
| `campusflow.admin.email` / `.password` | compte admin créé au démarrage | `admin@campusflow.tn` / variable `ADMIN_PASSWORD` |
| `eureka.client.service-url.defaultZone` | adresse d'Eureka Server | `http://localhost:8761/eureka/` |
| `eureka.client.enabled` | variable `EUREKA_ENABLED` : `false` = ne pas s'enregistrer | `true` |
| `springdoc.api-docs.path` | chemin de la doc OpenAPI (compatible agrégation Gateway) | `/api/users/v3/api-docs` |
| `campusflow.messaging.enabled` | `true` = publier les événements dans RabbitMQ | `false` (logs seulement) |

Toute propriété peut être surchargée par une variable d'environnement (`SPRING_DATASOURCE_URL`, `JWT_SECRET`, ...).

## 5. Sécurité (résumé)
- Mots de passe hachés avec **BCrypt** (jamais stockés ni renvoyés en clair).
- **JWT** (HS256) : `sub` = id de l'utilisateur, `email`, `roles`. Envoyé dans `Authorization: Bearer <token>`.
- À chaque requête, l'utilisateur est rechargé depuis la base : un compte **suspendu / désactivé / supprimé perd l'accès immédiatement**, même avec un token encore valide.
- Droits fins avec `@PreAuthorize` (ADMIN, ou « lui-même »).
- Le **même `JWT_SECRET`** doit être configuré sur la Gateway / les autres services pour qu'ils valident les tokens.

## 6. Événements asynchrones (RabbitMQ)
Exchange topic **`campusflow.events`**, publié après le commit de la transaction :

| Événement | Clé de routage | Déclencheur |
|---|---|---|
| `UserCreated` | `user.created` | inscription |
| `UserUpdated` | `user.updated` | modification email/profil, réactivation |
| `UserDeactivated` | `user.deactivated` | statut INACTIVE/SUSPENDED, ou suppression (`status=DELETED`) |
| `UserRoleChanged` | `user.role.changed` | rôle ajouté ou retiré |

## 7. Intégration avec Eureka et l'API Gateway

Le service est un **client Eureka** (`spring-cloud-starter-netflix-eureka-client` + `@EnableDiscoveryClient`).
Il s'enregistre sous le nom **`user-service`** auprès d'Eureka (`http://localhost:8761/eureka/`).
Sans Eureka Server, il démarre quand même (`EUREKA_ENABLED=false` supprime les messages d'erreur).

La Gateway **n'est pas dans ce dépôt** : elle sera configurée sur le PC de validation. Les contrôleurs portent déjà
leur préfixe (`/api/users`, `/api/roles`, `/api/permissions`) : la Gateway **ne doit retirer aucun préfixe**.

### Routes à ajouter dans la Gateway
Pour une Gateway **Spring Cloud Gateway Server WebMVC** (Spring Boot 4 / Spring Cloud 2025+), dans son `application.properties` :
```properties
spring.cloud.gateway.server.webmvc.routes[N].id=USER
spring.cloud.gateway.server.webmvc.routes[N].uri=lb://user-service
spring.cloud.gateway.server.webmvc.routes[N].predicates[0]=Path=/api/users/**

spring.cloud.gateway.server.webmvc.routes[N+1].id=ROLES
spring.cloud.gateway.server.webmvc.routes[N+1].uri=lb://user-service
spring.cloud.gateway.server.webmvc.routes[N+1].predicates[0]=Path=/api/roles/**

spring.cloud.gateway.server.webmvc.routes[N+2].id=PERMISSIONS
spring.cloud.gateway.server.webmvc.routes[N+2].uri=lb://user-service
spring.cloud.gateway.server.webmvc.routes[N+2].predicates[0]=Path=/api/permissions/**
```
`N` = numéro de la première route libre. **Les numéros doivent se suivre sans trou** (0, 1, 2...), sinon la Gateway refuse de démarrer.
Le préfixe dépend du type de Gateway : `server.webmvc` pour le starter `gateway-server-webmvc`, `server.webflux` pour la version WebFlux.

### Swagger unifié (optionnel)
La doc OpenAPI du service est servie sous `/api/users/v3/api-docs` pour passer par la route ci-dessus :
```properties
springdoc.swagger-ui.urls[0].name=User
springdoc.swagger-ui.urls[0].url=/api/users/v3/api-docs
```
(la Gateway WebMVC sous Spring Boot 4 utilise `springdoc-openapi-starter-webmvc-ui` en version 3.x)

### JWT
La Gateway transmet l'en-tête `Authorization` tel quel ; c'est le User Service qui valide le token.
Tout autre service qui valide un token doit utiliser le **même `JWT_SECRET`** (≥ 32 caractères).

### Ports
User Service = `server.port` (8081 par défaut) : à choisir pour ne pas entrer en conflit avec les autres services de l'équipe.
La Gateway passe par Eureka (`lb://`), donc elle suit le port automatiquement.

### Postman (optionnel)
`docs/CampusFlow-User-Service.postman_collection.json` : collection de test ; mettre la variable `baseUrl` sur
l'adresse du service (`http://localhost:<port>`) ou de la Gateway.

## 8. Tests
```bash
mvn test
```
`UserApiIntegrationTest` (MockMvc + H2 en mémoire, MySQL non nécessaire) couvre : inscription, validation, doublons (409),
login (200/401/403), accès sans token (401), droits (403), profil, rôles, statut, suppression, CRUD rôles/permissions, Swagger.

## 9. Structure
```
com.campusflow.user
├── (racine)     UserServiceApplication (@EnableDiscoveryClient)
├── config       SecurityConfig, OpenApiConfig, RabbitConfig, DataInitializer
├── controller   AuthController, UserController, RoleController, PermissionController
├── dto          records de requête/réponse avec validation + @Schema
├── entity       User, Profile, StudentProfile, Role, Permission, UserRole, UserStatus, RoleName
├── event        UserEvent, UserEventType, publishers (logs / RabbitMQ), UserEventListener
├── exception    GlobalExceptionHandler, ResourceNotFound/Conflict/Unauthorized/Forbidden
├── mapper       UserMapper (entité <-> DTO)
├── repository   Spring Data JPA
├── security     JwtService, JwtAuthenticationFilter, UserPrincipal, CustomUserDetailsService, ...
└── service      AuthService, UserService, RoleService, PermissionService, BootstrapService
```