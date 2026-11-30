# Customer-Service

Deux applications Spring Boot indépendantes appliquent CQRS :

- **Command** (`8081`) utilise Axon Framework et une base H2 pour conserver les événements et reconstruire les agrégats. Un processeur Axon lit ce journal et publie les événements dans Kafka ; il reprend au dernier événement traité après redémarrage.
- **Query** (`8082`) consomme le topic `customer-events-h2` et construit une projection dans une seconde base H2. Les révisions évitent qu'un événement répété ou ancien écrase une projection plus récente.

Kafka transporte les événements : il ne remplace pas l'Event Store H2. La lecture est asynchrone, donc une modification peut prendre un court instant avant d'apparaître.

## Lancement local

Prérequis : Java 21, Maven, Docker et le broker Kafka décrit dans le [README principal](../README.md). Depuis la racine du projet, construire les deux applications :

```bash
mvn -f customer-service/pom.xml clean package
```

Dans deux terminaux, depuis la racine du projet :

```bash
java -jar customer-service/command/target/customer-command-1.0-SNAPSHOT.jar
```

```bash
java -jar customer-service/query/target/customer-query-1.0-SNAPSHOT.jar
```

Les bases H2 sont persistées dans `customer-service/data/`, chemin relatif au répertoire depuis lequel les applications sont lancées. Les paramètres `CUSTOMER_COMMAND_DB_URL`, `CUSTOMER_QUERY_DB_URL` et `KAFKA_BOOTSTRAP_SERVERS` permettent de modifier les connexions.

Le passage de MySQL à H2 ne migre pas les données MySQL existantes. Un nouveau topic et un nouveau groupe Kafka isolent les nouvelles bases des anciens événements. Si la base Query est reconstruite, utiliser un nouveau `CUSTOMER_QUERY_GROUP_ID` pour relire les événements disponibles ; les deux applications doivent utiliser le même `CUSTOMER_EVENTS_TOPIC`.

## API

Ces exemples requièrent un jeton d'accès valide ; voir le [guide de sécurité](../security/README.md).

Créer un client :

```bash
curl -X POST http://localhost:8081/customers \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Alice","address":"Casablanca","email":"alice@example.com","phone":"0612345678"}'
```

La réponse contient l'identifiant du client. Utiliser ensuite :

| Méthode | URL | Action |
| --- | --- | --- |
| PUT | `http://localhost:8081/customers/{id}` | Remplacer les données avec le même format JSON |
| DELETE | `http://localhost:8081/customers/{id}` | Supprimer le client |
| GET | `http://localhost:8082/customers` | Lister les clients actifs |
| GET | `http://localhost:8082/customers/{id}` | Consulter un client actif |

Tester les agrégats et la projection avec `mvn -f customer-service/pom.xml test`.

Les API écoutent uniquement sur la machine locale par défaut et vérifient les jetons JWT. Pour un déploiement en conteneurs, l'adresse d'écoute peut être modifiée avec `SERVER_ADDRESS`. Une reconstruction complète de la projection nécessite de conserver ou republier tous les événements utiles, car la rétention Kafka est limitée.
