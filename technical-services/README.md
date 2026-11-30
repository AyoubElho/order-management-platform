# Services techniques

- **Config Service** (`8888`) distribue la configuration commune et les routes de la Gateway.
- **Eureka** (`8761`) enregistre les applications Command, Query et Gateway.
- **Gateway** (`8080`) utilise Eureka pour router les requêtes : `GET` et `HEAD` vers Query ; les autres méthodes prises en charge vers Command.

La route `GET /analytics/orders` dirige les consultations vers Analytics-Service lorsqu'il est démarré et enregistré dans Eureka.

Spring Cloud `2025.0.0` est utilisé avec Spring Boot `3.5.5`. Config Service utilise le dépôt local contenu dans `config-server/src/main/resources/config-repo/`. Par défaut, ce dépôt est inclus dans le JAR : reconstruire le service après modification. Pour utiliser un dossier externe, démarrer Config Service avec `CONFIG_REPOSITORY=file:/chemin/absolu/` et fournir dans ce dossier les fichiers `application.yml` et `gateway.yml`.

## Lancement local

Prérequis : Java 21, Maven et le broker Kafka du [README principal](../README.md). Depuis la racine du projet, construire les services techniques et les trois services métier :

```bash
mvn -f technical-services/pom.xml clean package
mvn -f customer-service/pom.xml clean package
mvn -f inventory-service/pom.xml clean package
mvn -f order-service/pom.xml clean package
```

Arrêter les anciennes instances avant de les reconstruire ou de réutiliser leurs ports. Démarrer les services techniques dans trois terminaux :

```bash
java -jar technical-services/config-server/target/config-server-1.0-SNAPSHOT.jar
```

```bash
java -jar technical-services/discovery-server/target/discovery-server-1.0-SNAPSHOT.jar
```

```bash
java -jar technical-services/gateway/target/gateway-1.0-SNAPSHOT.jar
```

Attendre que Config Service soit prêt avant de lancer la Gateway, qui charge ses routes depuis ce service. Démarrer ensuite les six applications Command et Query avec les commandes de leurs README respectifs. Elles se connectent à Eureka et chargent la configuration distante si Config Service est disponible. L'import de configuration est facultatif pour les services métier afin qu'ils puissent aussi fonctionner seuls avec leurs paramètres locaux.

La propagation des enregistrements Eureka et leur prise en compte par la Gateway peuvent prendre plusieurs dizaines de secondes. Le tableau de bord est disponible à [http://localhost:8761](http://localhost:8761). Les URL de Config Service et d'Eureka sont configurables avec `CONFIG_SERVER_URL` et `EUREKA_URL`. Les adresses annoncées par les clients peuvent être changées avec `EUREKA_INSTANCE_HOSTNAME`.

## Tester la Gateway

Une fois les six applications enregistrées dans Eureka, utiliser un [jeton d'accès valide](../security/README.md) :

```bash
curl -H "Authorization: Bearer $ACCESS_TOKEN" http://localhost:8080/customers
curl -H "Authorization: Bearer $ACCESS_TOKEN" http://localhost:8080/categories
curl -H "Authorization: Bearer $ACCESS_TOKEN" http://localhost:8080/products
curl -H "Authorization: Bearer $ACCESS_TOKEN" http://localhost:8080/orders
```

Pour tester les écritures et lectures ensemble :

```bash
python3 technical-services/tests/smoke.py
```

Ce test utilise la variable `ACCESS_TOKEN` et crée un client, une catégorie, un produit et une commande activée dans les bases utilisées par les services ; il ne supprime pas ces données. Une autre adresse de Gateway peut être indiquée avec `GATEWAY_URL`.

Les API métier et la Gateway vérifient les jetons. Eureka et Config Service ne sont pas authentifiés et doivent rester sur un réseau privé ; les fichiers H2 et les paramètres réseau doivent être adaptés au déploiement en conteneurs de la question 11.
