# Checklist d'intégration
- [ ] Démarrer Eureka existant (8761).
- [ ] Démarrer MySQL/RabbitMQ avec `docker compose up -d`.
- [ ] Configurer `USER_SERVICE_URL` avec le vrai port du User Service.
- [ ] Lancer Club Service (8086) et vérifier son enregistrement Eureka.
- [ ] Vérifier Swagger.
- [ ] Ajouter les routes Gateway `/clubs/**`, `/memberships/**`, `/activities/**` vers `lb://club-service`.
- [ ] Tester CRUD clubs, adhésions et activités.
- [ ] Tester attribution de rôles sur une adhésion ACCEPTED.
- [ ] Tester inscription et présence aux activités.
- [ ] Tester les statistiques.
- [ ] Aligner JWT, permissions et contrats RabbitMQ avec l'équipe.

- [ ] Vérifier que la Gateway écoute sur 8090 (ne pas utiliser 8085 ni 8082, déjà pris par les collègues).
- [ ] Vérifier que Club Service et Notification Service utilisent le même broker RabbitMQ et le même exchange `campusflow.events`.
- [ ] Vérifier les queues/bindings côté consommateur pour `MembershipRequested`, `MembershipAccepted` et `ActivityCreated`.
