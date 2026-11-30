# Order Management Platform

Architecture d'une application de gestion de commandes basée sur les microservices, CQRS et l'Event Sourcing.

- [Architecture technique](architecture-technique.mmd)
- [Diagramme de classes métier](diagramme-classes.mmd)
- [Customer-Service : installation et API](customer-service/README.md)
- [Inventory-Service : installation et API](inventory-service/README.md)
- [Order-Service : installation et API](order-service/README.md)
- [Gateway, Eureka et Config Service](technical-services/README.md)
- [Analytics-Service : statistiques temps réel](analytics-service/README.md)
- [Frontend React : installation et utilisation](frontend/README.md)
- [Sécurité : Keycloak, OAuth2/OIDC et JWT](security/README.md)

## Broker Kafka local

Avec Docker, lancer le broker :

```bash
docker run -d \
  --name exam-blanc-kafka \
  -p 127.0.0.1:9092:9092 \
  -v exam-blanc-kafka-data:/tmp/kraft-combined-logs \
  apache/kafka:4.3.2
```

Le broker est accessible à `localhost:9092` depuis la machine hôte. Le volume conserve les données. Pour redémarrer un conteneur existant :

```bash
docker start exam-blanc-kafka
```

Cette configuration à un seul broker est destinée au développement local. L'accès depuis d'autres conteneurs nécessitera une configuration des listeners Kafka.
