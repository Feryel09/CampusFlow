# CampusFlow — Lost and Found Service

Microservice backend de gestion des objets perdus et trouvés et des réclamations de récupération. Il suit les pages 28 et 29 de la présentation CampusFlow et peut être enregistré dans Eureka puis exposé par la API Gateway du groupe.

## Technologies

- Java 17, Spring Boot 3.3.6 et Spring Cloud 2023.0.4
- Spring Web, Spring Data JPA, Validation et Flyway
- Spring Security avec JWT en intégration
- MariaDB/MySQL via XAMPP en intégration, H2 en local et dans les tests
- RabbitMQ pour les événements métier
- Eureka Client, springdoc-openapi/Swagger UI et Postman
- Maven Wrapper, JUnit 5, Mockito et MockMvc
- Docker et Docker Compose

## Ouvrir le projet dans IntelliJ

1. Ouvrir IntelliJ IDEA.
2. Choisir **File > Open** et sélectionner le dossier `Microservice_Ibrahim` ou directement son `pom.xml`.
3. Choisir **Open as Project** si IntelliJ le demande.
4. Vérifier que le projet utilise **JDK 17** dans **File > Project Structure > Project SDK**.
5. Attendre la fin de l’import Maven.
6. Ouvrir `src/main/java/com/campusflow/lostfound/LostFoundApplication.java` et lancer la classe avec le bouton vert.

Le profil par défaut est `local`. Il ne demande ni MySQL, ni Eureka, ni RabbitMQ et utilise une base H2 en mémoire.

En ligne de commande, depuis le dossier du projet :

```bat
mvnw.cmd clean verify
mvnw.cmd spring-boot:run
```

Pour forcer le profil local dans une configuration IntelliJ, ajouter dans **Run > Edit Configurations > Active profiles** :

```text
local
```

## Utilisation locale

Le profil local simule l’identité avec deux en-têtes, uniquement pour le développement :

| En-tête | Exemple | Signification |
|---|---|---|
| `X-User-Id` | `1` | Identifiant de l’utilisateur courant |
| `X-User-Roles` | `STUDENT` ou `ADMIN` | Rôles de l’utilisateur ; `STUDENT` par défaut |

Ne pas utiliser ce mécanisme comme authentification de production. Le profil `integration` exige un vrai JWT Bearer.

Adresses utiles :

- API : `http://localhost:8087/lost-found/objects`
- Swagger : `http://localhost:8087/swagger-ui.html`
- OpenAPI JSON : `http://localhost:8087/v3/api-docs`
- Santé : `http://localhost:8087/actuator/health`
- Console H2 : `http://localhost:8087/h2-console`

Paramètres de la console H2 :

```text
JDBC URL: jdbc:h2:mem:lostfound
User: sa
Password: vide
```

## API

| Méthode | URI | Description |
|---|---|---|
| POST | `/lost-found/objects` | Créer une annonce `LOST` ou `FOUND` |
| GET | `/lost-found/objects` | Rechercher et paginer les annonces |
| GET | `/lost-found/objects/{id}` | Consulter une annonce |
| PUT | `/lost-found/objects/{id}` | Modifier une annonce |
| DELETE | `/lost-found/objects/{id}` | Supprimer une annonce sans réclamation |
| POST | `/lost-found/objects/{id}/claims` | Réclamer un objet trouvé |
| PUT | `/lost-found/claims/{id}/accept` | Accepter une réclamation |
| PUT | `/lost-found/claims/{id}/reject` | Refuser une réclamation |

Filtres disponibles sur `GET /lost-found/objects` : `type`, `statut`, `categorie`, `lieu`, `q`, `userId`, `page`, `size` et `sort`.

Exemple de création d’annonce :

```json
{
  "titre": "Téléphone noir",
  "description": "Téléphone trouvé près des casiers",
  "categorie": "Electronique",
  "type": "FOUND",
  "lieu": "Hall B"
}
```

Exemple de réclamation :

```json
{
  "message": "C’est mon téléphone ; je peux donner son code IMEI."
}
```

## Scénario Postman local

Importer `postman/LostAndFound.postman_collection.json` dans Postman.

Variables de collection :

| Variable | Valeur locale | Valeur avec la Gateway |
|---|---|---|
| `baseUrl` | `http://localhost:8087` | `http://<hote-gateway>:<port-gateway>` |
| `itemId` | identifiant retourné par la création | identique |
| `claimId` | identifiant retourné par la réclamation | identique |
| `jwt` | inutile en local | JWT du User Service |

Scénario conseillé :

1. Avec `X-User-Id: 1`, exécuter **Create FOUND item** et copier l’`id` dans `itemId`.
2. Avec `X-User-Id: 2`, exécuter **Create claim** et copier l’`id` dans `claimId`.
3. Remettre `X-User-Id: 1`, puis exécuter **Accept claim**.
4. Exécuter **Get item** : son statut doit être `CLAIMED`.
5. Essayer une deuxième acceptation : le service doit répondre `409`.

## Afficher le microservice dans Eureka, sans API Gateway

Cette démonstration utilise le profil `local` : H2, la sécurité locale et les événements simulés restent actifs. MySQL, JWT, RabbitMQ et la API Gateway ne sont pas nécessaires.

### 1. Démarrer le serveur Eureka fourni

Le serveur se trouve dans un projet indépendant. Avec Java 17 :

```bat
java -jar C:\Users\ibrah\Downloads\Web_Dist\eureka-server\target\eureka-server-0.0.1-SNAPSHOT.jar
```

Son dashboard est disponible sur `http://localhost:8761`. Le serveur fourni exige une authentification HTTP Basic. Utiliser les valeurs de `spring.security.user.name` et `spring.security.user.password` définies dans son `application.properties`.

Dans IntelliJ, il est aussi possible d’ouvrir le projet `eureka-server` et de lancer `EurekaApplication` avant le microservice.

Comme ce serveur est protégé, ajouter dans sa propre configuration de lancement si des erreurs de réplication `401` apparaissent :

```text
EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://<utilisateur>:<mot-de-passe>@localhost:8761/eureka/
```

Cela permet également au serveur d’utiliser l’authentification pour ses appels internes de réplication, sans modifier son code.

### 2. Configurer le microservice dans IntelliJ

Dans **Run > Edit Configurations**, sélectionner `LostFoundApplication` puis renseigner :

```text
Active profiles: local
```

Ajouter dans **Environment variables** :

```text
EUREKA_ENABLED=true
EUREKA_URL=http://<utilisateur>:<mot-de-passe>@localhost:8761/eureka/
```

Remplacer `<utilisateur>` et `<mot-de-passe>` par les identifiants du serveur Eureka. Ne pas enregistrer ces identifiants dans `.env`, dans le code ou dans le dépôt Git partagé.

Lancer ensuite `LostFoundApplication`. Le service conserve son port `8087` et s’enregistre auprès du serveur sur le port `8761`.

### 3. Vérifier l’enregistrement

Dans `http://localhost:8761`, la section **Instances currently registered with Eureka** doit afficher :

```text
Application: LOST-FOUND-SERVICE
Status: UP
Port: 8087
```

Il est également possible de vérifier le registre brut avec un client HTTP authentifié :

```text
GET http://localhost:8761/eureka/apps
```

L’API reste directement accessible sans Gateway :

```text
http://localhost:8087/lost-found/objects
http://localhost:8087/actuator/health
http://localhost:8087/swagger-ui.html
```

Eureka assure la découverte et le suivi des instances. Il ne remplace ni les endpoints du microservice ni la future API Gateway.

### 4. Revenir au mode local autonome

Sans variable d’environnement, ou avec la valeur suivante, le service ne contacte pas Eureka :

```text
EUREKA_ENABLED=false
```

Les tests Maven continuent ainsi à fonctionner sans serveur Eureka.

## Profil integration avec XAMPP, Eureka et RabbitMQ

1. Démarrer **MySQL** depuis le panneau XAMPP. La version XAMPP installée utilise MariaDB, supportée par le pilote du projet.
2. Démarrer le serveur Eureka du groupe sur le port `8761`. La Gateway reste facultative pour les appels directs au microservice.
3. Démarrer RabbitMQ et le User Service.
4. Reprendre `.env.example` pour configurer les variables d’environnement. Ne pas enregistrer de vrais secrets dans Git.
5. Utiliser le profil `integration`.

Sous Windows, les variables peuvent être définies dans la configuration IntelliJ **Run > Edit Configurations > Environment variables**, ou dans le système.

Configuration minimale pour un test local avec XAMPP :

```text
DB_URL=jdbc:mariadb://localhost:3306/campusflow_lostfound?createDatabaseIfNotExist=true
DB_USERNAME=root
DB_PASSWORD=
EUREKA_URL=http://<utilisateur>:<mot-de-passe>@localhost:8761/eureka/
USER_SERVICE_URL=http://localhost:8081
JWT_SECRET=un-secret-partage-dau-moins-32-octets-a-remplacer
RABBITMQ_HOST=localhost
RABBITMQ_PORT=5672
RABBITMQ_USERNAME=guest
RABBITMQ_PASSWORD=guest
```

Lancer ensuite :

```bat
mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=integration
```

Flyway crée les tables dans la base dédiée `campusflow_lostfound`. Le service appelle `GET {USER_SERVICE_URL}/api/users/{id}` avant une déclaration ou une réclamation.

Le JWT est validé avec HMAC SHA-256. L’identifiant est lu du claim `userId` ou du `sub`, et les rôles du claim `roles`. Si le User Service utilise RSA/JWKS ou d’autres noms de claims, adapter `SecurityConfig` et `JwtCurrentUserProvider` au contrat commun.

## Configuration à ajouter à la API Gateway du groupe

Routage dynamique avec Eureka :

```properties
spring.cloud.gateway.routes[0].id=LOST-FOUND-DOCS
spring.cloud.gateway.routes[0].uri=lb://lost-found-service
spring.cloud.gateway.routes[0].predicates[0]=Path=/lost-found/v3/api-docs
spring.cloud.gateway.routes[0].filters[0]=RewritePath=/lost-found/v3/api-docs,/v3/api-docs

spring.cloud.gateway.routes[1].id=LOST-FOUND
spring.cloud.gateway.routes[1].uri=lb://lost-found-service
spring.cloud.gateway.routes[1].predicates[0]=Path=/lost-found/**
```

Pour une configuration statique sans Eureka, remplacer les deux URI par :

```properties
http://localhost:8087
```

La route de documentation doit rester avant la route métier et réécrire uniquement `/lost-found/v3/api-docs`. Les routes métier ne suppriment pas le préfixe `/lost-found`.

Agrégation Swagger dans la Gateway :

```yaml
springdoc:
  swagger-ui:
    urls:
      - name: Lost and Found
        url: /lost-found/v3/api-docs
```

Le portail unifié de la Gateway est ensuite disponible sur `http://<hote-gateway>:<port-gateway>/swagger-ui.html`.

## Événements RabbitMQ

| Action | `eventType` |
|---|---|
| Création d’une annonce `LOST` | `LostItemReported` |
| Création d’une annonce `FOUND` | `FoundItemReported` |
| Création d’une réclamation | `ClaimSubmitted` |

Configuration par défaut :

```text
Exchange: campusflow.events
Routing key: lost-found.events
```

Chaque événement contient `eventId`, `eventType`, `occurredAt`, `objectId`, `claimId`, `userId`, `recipientUserId`, `itemType` et `titre`. Les champs non applicables sont `null`. L’équipe Notification Service doit confirmer l’exchange, la routing key, la file et le destinataire final.

En local, les événements sont écrits dans les logs et aucun serveur RabbitMQ n’est nécessaire.

## Règles métier importantes

- Une annonce démarre à `OPEN` et une réclamation à `PENDING`.
- Seules les annonces `FOUND` et `OPEN` acceptent une réclamation.
- Le déclarant ne peut pas réclamer sa propre annonce.
- Un même utilisateur ne peut pas avoir deux réclamations `PENDING` sur le même objet.
- Seuls le propriétaire ou un administrateur peuvent modifier, supprimer, accepter ou refuser.
- L’acceptation passe la réclamation à `ACCEPTED`, l’objet à `CLAIMED` et les autres demandes en attente à `REJECTED`.
- Une annonce ayant des réclamations ne peut pas être supprimée.
- Les verrous de base empêchent deux acceptations concurrentes sur le même objet.

Les énumérations `CANCELLED` et `RETURNED` sont présentes conformément au PDF. Leur workflow n’est pas exposé, car le PDF ne fournit pas les endpoints correspondants.

## Tests

Exécuter tous les tests sans dépendance externe :

```bat
mvnw.cmd clean verify
```

Les tests couvrent les services, les contrôleurs, les repositories, les autorisations, le scénario annonce/réclamation, les appels User Service et la publication des événements.

## Docker

Docker n’est pas requis pour IntelliJ ni pour les tests. Si Docker est disponible :

```bat
set JWT_SECRET=un-secret-local-dau-moins-32-octets
docker compose up --build
```

`compose.yaml` démarre MariaDB, RabbitMQ et le microservice. Eureka et le User Service restent des services externes du groupe. RabbitMQ Management est exposé sur `http://localhost:15672` avec `guest/guest` dans cet environnement de développement.

## Structure

```text
src/main/java/com/campusflow/lostfound/
├── config/
├── controller/
├── dto/
├── entity/
├── exception/
├── integration/
├── mapper/
├── repository/
├── security/
├── service/
└── LostFoundApplication.java
src/main/resources/
├── application.yml
├── application-local.yml
├── application-integration.yml
└── db/migration/V1__create_lost_found_tables.sql
src/test/
postman/
Dockerfile
compose.yaml
pom.xml
```
