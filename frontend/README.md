# Frontend React

L'interface permet de consulter et gérer les clients, catégories, produits et commandes, puis de suivre les activations par fenêtres de 5 secondes. Les données sont actualisées toutes les 5 secondes ; les projections CQRS peuvent apparaître avec un léger délai après une écriture.

## Démarrage local

Prérequis : Node.js 20.19+ ou 22.12+, npm, et les services du projet. Démarrer [Keycloak et créer un compte](../security/README.md), puis Kafka, Config Service, Eureka, la Gateway et les applications Command et Query en suivant les [instructions des services techniques](../technical-services/README.md). Démarrer également [Analytics-Service](../analytics-service/README.md) pour les statistiques.

Depuis ce dossier :

```bash
npm ci
npm run dev
```

Ouvrir l'adresse affichée par Vite, généralement [http://localhost:5173](http://localhost:5173). En développement, `/api` est transmis à la Gateway sur `http://localhost:8080` ; la variable `VITE_GATEWAY_URL` permet de choisir une autre adresse avant de démarrer Vite. Pour un build déployé derrière un proxy, `VITE_API_BASE` peut indiquer le préfixe d'accès à la Gateway au moment du build.

```bash
npm test
npm run build
```

La connexion utilise Keycloak avec Authorization Code et PKCE. Les variables `VITE_KEYCLOAK_URL`, `VITE_KEYCLOAK_REALM` et `VITE_KEYCLOAK_CLIENT_ID` permettent de modifier sa configuration au démarrage de Vite. Le service de commandes vérifie la disponibilité du stock, mais ne le réserve pas et ne le décrémente pas automatiquement.
