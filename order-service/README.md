# Order-Service

Order-Service gère les commandes et leurs lignes avec deux applications Spring Boot :

- **Command** (`8085`) vérifie le client et les produits, calcule le montant et conserve les événements dans H2 avec Axon Framework. Un processeur publie les événements dans Kafka et reprend sa lecture après redémarrage.
- **Query** (`8086`) consomme le topic `order-events` et construit une projection H2. Les révisions empêchent les événements répétés ou plus anciens d'écraser une projection plus récente.

La lecture est asynchrone : une modification peut prendre un court instant avant d'apparaître. Le topic contient l'état de la commande et son total ; l'événement dont le statut devient `ACTIVEE` peut servir au calcul demandé à la question 8.

## Lancement local

Prérequis : Java 21, Maven, le broker Kafka et les applications Query de Customer-Service (`8082`) et Inventory-Service (`8084`). Leurs instructions se trouvent dans les README correspondants. Depuis la racine du projet :

```bash
mvn -f order-service/pom.xml clean package
```

Dans deux terminaux :

```bash
java -jar order-service/command/target/order-command-1.0-SNAPSHOT.jar
```

```bash
java -jar order-service/query/target/order-query-1.0-SNAPSHOT.jar
```

Les bases H2 persistantes sont dans `order-service/data/`, relativement au répertoire de lancement. `ORDER_COMMAND_DB_URL`, `ORDER_QUERY_DB_URL`, `CUSTOMER_QUERY_URL`, `INVENTORY_QUERY_URL` et `KAFKA_BOOTSTRAP_SERVERS` permettent de changer les connexions. Les deux applications doivent utiliser le même `ORDER_EVENTS_TOPIC` ; pour reconstruire une projection, utiliser un nouveau `ORDER_QUERY_GROUP_ID` et conserver tous les événements nécessaires dans Kafka.

Avec Eureka, Order-Service sélectionne une instance enregistrée de `customer-query` et `inventory-query`. Si aucune instance n'est connue, il utilise les adresses configurées `CUSTOMER_QUERY_URL` et `INVENTORY_QUERY_URL` pour le développement local.

## API

Ces exemples requièrent un jeton d'accès valide ; voir le [guide de sécurité](../security/README.md).

Créer une commande en remplaçant les identifiants par ceux d'un client actif et d'un produit disponible :

```bash
curl -X POST http://localhost:8085/orders -H "Authorization: Bearer $ACCESS_TOKEN" -H 'Content-Type: application/json' \
  -d '{"customerId":"ID_CLIENT","deliveryAddress":"Casablanca","lines":[{"productId":"ID_PRODUIT","quantity":2,"discount":10}]}'
```

La réponse contient l'identifiant de la commande. `discount` est un pourcentage entre 0 et 100. Le prix unitaire est lu depuis Inventory-Service et conservé dans la commande. Chaque ligne est arrondie à deux décimales avant le calcul du total. Un produit ne peut apparaître qu'une fois dans la requête.

```bash
curl -X PATCH http://localhost:8085/orders/ID_COMMANDE/status \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -H 'Content-Type: application/json' -d '{"status":"ACTIVEE"}'
```

Le parcours est `CREEE` → `ACTIVEE` → `EN_PREPARATION` → `EXPEDIEE` → `LIVREE`. Une commande créée, activée ou en préparation peut aussi passer à `ABANDONNEE`. La date de livraison est renseignée au passage à `LIVREE`.

| Méthode | URL | Action |
| --- | --- | --- |
| GET | `http://localhost:8086/orders` | Lister les commandes |
| GET | `http://localhost:8086/orders/{id}` | Consulter une commande et ses lignes |
| PATCH | `http://localhost:8085/orders/{id}/status` | Modifier le statut |

À la création, la disponibilité et la quantité sont vérifiées dans la projection Inventory, mais le stock n'est ni réservé ni décrémenté. Des commandes concurrentes peuvent donc dépasser le stock disponible ; une réservation atomique avec compensation est nécessaire pour la vente réelle. Les remises sont fournies par le client et nécessitent une politique d'autorisation avant utilisation réelle.

Tester avec `mvn -f order-service/pom.xml test`. Les API écoutent uniquement sur la machine locale par défaut et vérifient les jetons JWT.
