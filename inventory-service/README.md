# Inventory-Service

Inventory-Service gère les catégories et les produits. Les deux applications Spring Boot sont indépendantes :

- **Command** (`8083`) valide les requêtes. Axon reconstruit les agrégats à partir des événements conservés dans H2. Un processeur publie ces événements dans Kafka et reprend sa lecture après redémarrage.
- **Query** (`8084`) consomme le topic `inventory-events` et maintient des projections H2. Les révisions empêchent les doublons et les événements plus anciens d'écraser une projection récente.

Le traitement est asynchrone : une modification peut prendre un court instant avant d'apparaître en lecture. Les catégories ne peuvent pas être supprimées, afin de ne pas laisser de produits sans catégorie.

## Lancement local

Prérequis : Java 21, Maven et le broker Kafka décrit dans le [README principal](../README.md). Depuis la racine du projet :

```bash
mvn -f inventory-service/pom.xml clean package
```

Dans deux terminaux :

```bash
java -jar inventory-service/command/target/inventory-command-1.0-SNAPSHOT.jar
```

```bash
java -jar inventory-service/query/target/inventory-query-1.0-SNAPSHOT.jar
```

Les fichiers H2 sont dans `inventory-service/data/`, relativement au répertoire de lancement. `INVENTORY_COMMAND_DB_URL`, `INVENTORY_QUERY_DB_URL` et `KAFKA_BOOTSTRAP_SERVERS` permettent de changer les connexions. Les deux applications doivent utiliser le même `INVENTORY_EVENTS_TOPIC` ; pour reconstruire une projection, utiliser un nouveau `INVENTORY_QUERY_GROUP_ID` et conserver tous les événements nécessaires dans Kafka.

## API

Ces exemples requièrent un jeton d'accès valide ; voir le [guide de sécurité](../security/README.md).

Créer une catégorie :

```bash
curl -X POST http://localhost:8083/categories -H "Authorization: Bearer $ACCESS_TOKEN" -H 'Content-Type: application/json' \
  -d '{"name":"Informatique","description":"Matériel informatique"}'
```

La réponse contient l'identifiant de la catégorie. Utiliser cet identifiant pour créer un produit :

```bash
curl -X POST http://localhost:8083/products -H "Authorization: Bearer $ACCESS_TOKEN" -H 'Content-Type: application/json' \
  -d '{"name":"Laptop","categoryId":"REMPLACER_PAR_ID","price":8500.00,"quantity":10,"status":"DISPONIBLE"}'
```

Le prix et la quantité doivent être positifs ou nuls. Les états possibles sont `DISPONIBLE`, `RUPTURE`, `PRODUCTION` et `ABANDON`. Une catégorie existante est obligatoire.

| Méthode | URL | Action |
| --- | --- | --- |
| PUT | `http://localhost:8083/categories/{id}` | Modifier une catégorie avec le même format JSON |
| PUT | `http://localhost:8083/products/{id}` | Modifier un produit, notamment son stock |
| DELETE | `http://localhost:8083/products/{id}` | Supprimer un produit |
| GET | `http://localhost:8084/categories` ou `/categories/{id}` | Consulter les catégories |
| GET | `http://localhost:8084/products` ou `/products/{id}` | Consulter les produits actifs |

Tester avec `mvn -f inventory-service/pom.xml test`. Les API écoutent uniquement sur la machine locale par défaut et vérifient les jetons JWT.
