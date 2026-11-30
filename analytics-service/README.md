# Analytics-Service

Ce micro-service Kafka Streams compte les commandes qui passent à `ACTIVEE` et additionne leur `total` sur des fenêtres consécutives de 5 secondes. Une commande n'est comptée qu'une fois, même si son événement d'activation est publié plusieurs fois.

Il lit le topic `order-events`, conserve ses états dans des stores Kafka Streams et publie les mises à jour dans `order-analytics-results`. Les résultats sont aussi accessibles par HTTP. Les topics d'entrée et de sortie sont créés avec une partition et une réplique s'ils n'existent pas ; ces paramètres sont destinés au développement local.

## Lancement

Prérequis : Java 21, Maven et le broker Kafka du [README principal](../README.md). Depuis la racine du projet :

```bash
mvn -f analytics-service/pom.xml clean package
java -jar analytics-service/target/analytics-service-1.0-SNAPSHOT.jar
```

Le service s'enregistre dans Eureka si celui-ci est disponible. Si Config Service est lancé, il fournit la configuration commune. Après reconstruction de Config Service et démarrage de la Gateway, l'API est accessible également sur le port `8080`.

| Adresse | Résultat |
| --- | --- |
| `http://localhost:8087/analytics/orders` | Statistiques directement depuis Analytics-Service |
| `http://localhost:8080/analytics/orders` | Même API via la Gateway |

L'API requiert un [jeton d'accès](../security/README.md). Elle retourne `[]` si aucune fenêtre ne contient de commande activée et `503` si le store Kafka Streams n'est pas encore prêt. Exemple :

```json
[
  {"start":"2026-11-30T19:30:40Z","end":"2026-11-30T19:30:45Z","count":2,"total":120.50}
]
```

Pour produire des données, créer une commande puis la passer à `ACTIVEE` en suivant le [guide d'Order-Service](../order-service/README.md). Pour lire les mises à jour publiées dans Kafka :

```bash
docker exec exam-blanc-kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic order-analytics-results \
  --from-beginning --isolation-level read_committed --formatter-property print.key=true
```

Les mises à jour d'une même fenêtre ont la même clé Kafka, correspondant à son début en millisecondes depuis l'époque Unix. Elles peuvent être émises plusieurs fois à mesure que le total évolue ; il faut conserver la dernière valeur par clé. La garantie Kafka Streams `exactly_once_v2` est activée.

## Temps et limites

Les fenêtres sont alignées sur l'époque Unix et utilisent l'horodatage du message Kafka, normalement celui de sa publication. Si la publication depuis Order-Service est retardée, cette heure peut différer de l'heure réelle d'activation. Une fenêtre accepte les événements en retard pendant 5 secondes de temps de flux ; les événements arrivant au-delà sont ignorés. Les résultats sont conservés pendant 24 heures et seules les fenêtres contenant des événements apparaissent dans l'API.

La déduplication conserve les identifiants des commandes activées sans limite de durée. L'API interroge uniquement l'état local : cette version est prévue pour une seule instance Analytics-Service. Elle est destinée au développement local et vérifie les jetons JWT.

Les variables `KAFKA_BOOTSTRAP_SERVERS`, `ORDER_EVENTS_TOPIC`, `ANALYTICS_OUTPUT_TOPIC`, `ANALYTICS_APP_ID` et `ANALYTICS_STATE_DIR` permettent de modifier les paramètres. Par défaut, les fichiers locaux sont dans `analytics-service/data/kafka-streams/` relativement au répertoire de lancement.

Exécuter les tests avec :

```bash
mvn -f analytics-service/pom.xml test
```
