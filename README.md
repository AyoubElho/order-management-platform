# 📦 Order Management Platform

Une plateforme de gestion de commandes construite avec des microservices, **CQRS**, **Event Sourcing** et **Kafka**. Elle sépare les écritures des lectures, projette les événements de façon asynchrone et calcule des statistiques en temps réel.

> **Customer · Inventory · Orders · Analytics** — une architecture distribuée sécurisée avec OAuth2/OIDC et JWT.

## Fonctionnalités

| Domaine | Fonctionnalités |
| --- | --- |
| **Clients** | Création, modification et suppression, avec une projection dédiée aux consultations. |
| **Inventaire** | Gestion des catégories et produits, disponibilité, prix et quantité. |
| **Commandes** | Vérification du client et des produits, calcul des lignes et suivi du statut. |
| **Analytique** | Nombre et total des commandes activées, agrégés par fenêtres de 5 secondes. |
| **Sécurité** | Connexion Keycloak avec OIDC/PKCE ; APIs protégées par des jetons JWT. |

## Architecture

```mermaid
flowchart LR
    Browser["Navigateur"] --> UI["Frontend React"]
    UI -->|"OIDC · PKCE"| KC["Keycloak"]
    UI -->|"HTTP · JWT"| GW["Spring Cloud Gateway"]

    GW --> CC["Customer Command"]
    GW --> CQ["Customer Query"]
    GW --> IC["Inventory Command"]
    GW --> IQ["Inventory Query"]
    GW --> OC["Order Command"]
    GW --> OQ["Order Query"]
    GW --> A["Analytics-Service"]

    OC -->|"vérifie le client"| CQ
    OC -->|"vérifie les produits"| IQ

    CC --> CES[("Event Store H2")]
    IC --> IES[("Event Store H2")]
    OC --> OES[("Event Store H2")]
    CES --> K["Kafka"]
    IES --> K
    OES --> K
    K --> CQ
    K --> IQ
    K --> OQ
    CQ --> CDB[("Projection H2")]
    IQ --> IDB[("Projection H2")]
    OQ --> ODB[("Projection H2")]
    K --> A
    A -->|"order-analytics-results"| K

    Config["Config Service"] -. "configuration" .-> GW
    Config -.-> CC
    Config -.-> CQ
    Config -.-> IC
    Config -.-> IQ
    Config -.-> OC
    Config -.-> OQ
    Config -.-> A
    Eureka["Eureka Discovery"] -. "registre" .-> GW
    Eureka -.-> CC
    Eureka -.-> CQ
    Eureka -.-> IC
    Eureka -.-> IQ
    Eureka -.-> OC
    Eureka -.-> OQ
    Eureka -.-> A
```

Les services **Command** enregistrent les événements dans leur Event Store H2 et les publient dans Kafka. Les services **Query** consomment ces événements pour construire leurs projections H2 : les lectures peuvent donc apparaître avec un léger délai après une écriture. Kafka transporte les événements ; il ne remplace pas les Event Stores.

## Démarrage avec Docker Compose

Prérequis : Docker avec Docker Compose v2. Depuis la racine du dépôt, définir le mot de passe administrateur Keycloak et démarrer l’ensemble :

```bash
read -r -s -p 'Mot de passe admin Keycloak : ' KEYCLOAK_ADMIN_PASSWORD
echo
export KEYCLOAK_ADMIN_PASSWORD
docker compose up --build
```

Compose construit les images Java et frontend, puis lance Kafka, Keycloak, Config Service, Eureka, la Gateway, les six applications métier et Analytics-Service. Le premier build peut prendre quelques minutes. Pour arrêter le premier plan, utilisez `Ctrl+C`, puis effacez la variable du terminal :

```bash
unset KEYCLOAK_ADMIN_PASSWORD
```

### Adresses locales

| Composant | Adresse |
| --- | --- |
| Frontend | [http://localhost:5173](http://localhost:5173) |
| API Gateway | [http://localhost:8080](http://localhost:8080) |
| Eureka Dashboard | [http://localhost:8761](http://localhost:8761) |
| Keycloak | [http://localhost:8090](http://localhost:8090) |
| Kafka | `localhost:9092` |

Les services métier et Config Service ne publient pas de ports sur l’hôte ; les appels API passent par la Gateway. Après le premier démarrage, ouvrez Keycloak, connectez-vous avec le compte administrateur, puis créez un utilisateur dans le realm `order-platform` pour accéder au frontend. Les étapes sont détaillées dans le [guide Sécurité](security/README.md).

Les données Kafka, Keycloak, H2 et Kafka Streams sont conservées dans des volumes Docker. `docker compose down` arrête et supprime les conteneurs en gardant ces volumes. **`docker compose down -v` supprime aussi les volumes et les données.**

## API via la Gateway

Toutes les routes métier nécessitent un jeton d’accès valide.

| Service | Méthodes | Routes |
| --- | --- | --- |
| Customer Query | `GET`, `HEAD` | `/customers`, `/customers/{id}` |
| Customer Command | `POST`, `PUT`, `DELETE` | `/customers`, `/customers/{id}` |
| Inventory Query | `GET`, `HEAD` | `/categories`, `/categories/{id}`, `/products`, `/products/{id}` |
| Inventory Command | `POST` | `/categories`, `/products` |
| Inventory Command | `PUT` | `/categories/{id}`, `/products/{id}` |
| Inventory Command | `DELETE` | `/products/{id}` |
| Order Query | `GET`, `HEAD` | `/orders`, `/orders/{id}` |
| Order Command | `POST` | `/orders` |
| Order Command | `PATCH` | `/orders/{id}/status` |
| Analytics-Service | `GET` | `/analytics/orders` |

Exemple de lecture authentifiée :

```bash
curl -H "Authorization: Bearer $ACCESS_TOKEN" http://localhost:8080/orders
```

Voir les guides [Customer-Service](customer-service/README.md), [Inventory-Service](inventory-service/README.md), [Order-Service](order-service/README.md) et [Analytics-Service](analytics-service/README.md) pour les formats de requête et les parcours métier.

## Stack technique

| Couche | Technologies |
| --- | --- |
| Services | Java 21, Spring Boot 3.5, Spring Cloud 2025 |
| Commandes et événements | Axon Framework, H2 |
| Transport et analytics | Apache Kafka, Kafka Streams |
| Routage et découverte | Spring Cloud Gateway, Eureka, Spring Cloud Config |
| Frontend | React 19, Vite 7, Keycloak JS |
| Identité | Keycloak, OAuth2/OIDC, JWT |
| Conteneurs | Docker, Docker Compose |

## Développement et tests

Docker Compose est le moyen le plus simple de lancer le système complet. Pour travailler sur un service séparément, consultez son README ; les applications Spring peuvent être construites avec Maven et le frontend avec npm.

Exécuter les tests d’un module depuis la racine :

```bash
mvn -f customer-service/pom.xml test
mvn -f inventory-service/pom.xml test
mvn -f order-service/pom.xml test
mvn -f analytics-service/pom.xml test
npm --prefix frontend test
```

## Documentation

- [Architecture technique](architecture-technique.mmd)
- [Diagramme de classes métier](diagramme-classes.mmd)
- [Services techniques : Config, Eureka et Gateway](technical-services/README.md)
- [Frontend React](frontend/README.md)
- [Sécurité : Keycloak, OAuth2/OIDC et JWT](security/README.md)

## Limites connues

- La création d’une commande vérifie la disponibilité, mais ne réserve pas et ne décrémente pas le stock.
- Analytics-Service utilise un état local et cette configuration est prévue pour une seule instance.
- La configuration Compose est destinée au développement local : Keycloak utilise `start-dev` et Kafka utilise le protocole PLAINTEXT. N’exposez pas ces services directement sur un réseau public.
