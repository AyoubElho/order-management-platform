# Sécurité : OAuth2/OIDC avec Keycloak

Le navigateur se connecte à Keycloak avec Authorization Code et PKCE S256. Le client React est public : il ne contient aucun secret. Le jeton d'accès est conservé en mémoire et renouvelé par l'adaptateur Keycloak. Le frontend l'envoie à la Gateway avec `Authorization: Bearer …`.

La Gateway, les six applications Command/Query et Analytics-Service vérifient la signature, l'émetteur, les dates et l'audience `order-api`. Les appels d'Order Command vers Customer Query et Inventory Query transmettent le jeton de l'utilisateur. Tous les utilisateurs authentifiés disposent des mêmes accès ; aucun rôle métier n'est encore configuré.

## Keycloak local

Prérequis : Docker. Depuis la racine du projet, choisir un mot de passe administrateur et lancer Keycloak :

```bash
read -r -s -p 'Mot de passe admin Keycloak : ' KEYCLOAK_ADMIN_PASSWORD
echo
export KEYCLOAK_ADMIN_PASSWORD
docker run -d --name order-platform-keycloak --memory 1g \
  -p 127.0.0.1:8090:8080 \
  -e KC_BOOTSTRAP_ADMIN_USERNAME=admin \
  -e KC_BOOTSTRAP_ADMIN_PASSWORD="$KEYCLOAK_ADMIN_PASSWORD" \
  -e KC_HOSTNAME=http://localhost:8090 \
  -e 'JAVA_OPTS_KC_HEAP=-Xms128m -Xmx512m' \
  -v order-platform-keycloak-data:/opt/keycloak/data \
  -v "$PWD/security/keycloak/realm.json:/opt/keycloak/data/import/order-platform-realm.json:ro" \
  quay.io/keycloak/keycloak:26.8.0 start-dev --import-realm
unset KEYCLOAK_ADMIN_PASSWORD
```

Attendre le démarrage, puis ouvrir [http://localhost:8090](http://localhost:8090) et accéder à **Administration Console** avec le compte admin. Dans le realm **order-platform**, créer un utilisateur activé et lui définir un mot de passe non temporaire dans **Credentials**. Aucun compte applicatif ni mot de passe n'est inclus dans le dépôt.

Le volume conserve la base Keycloak. Le realm est importé uniquement s'il n'existe pas déjà ; modifier le JSON ne met pas à jour un realm existant. Pour redémarrer le même conteneur : `docker start order-platform-keycloak`.

## Services et vérification

Reconstruire et redémarrer la Gateway, les trois services métier et Analytics-Service après avoir démarré Kafka, Config Service et Eureka, suivant leurs README. Redémarrer aussi Vite, puis ouvrir [http://localhost:5173](http://localhost:5173) : la connexion Keycloak précède l'accès à l'application.

Sans jeton, les API doivent répondre `401` :

```bash
curl -i http://localhost:8080/customers
curl -i http://localhost:8082/customers
```

Pour les exemples `curl` et le test de la Gateway, obtenir un jeton d'accès valide en utilisant le client OIDC et le placer localement dans `ACCESS_TOKEN`, sans le partager ni l'enregistrer dans le dépôt. Par exemple, après connexion dans le navigateur, copier la valeur Bearer d'une requête API dans les outils de développement, puis la saisir sans l'afficher :

```bash
read -r -s -p 'Jeton d’accès : ' ACCESS_TOKEN
echo
export ACCESS_TOKEN
curl -H "Authorization: Bearer $ACCESS_TOKEN" http://localhost:8080/customers
unset ACCESS_TOKEN
```

Les variables `OIDC_ISSUER_URI` et `OIDC_JWK_SET_URI` adaptent l'émetteur et l'URL des clés côté serveur. L'URL de l'émetteur doit correspondre exactement au champ `iss` du jeton. Pour changer l'adresse du frontend, autoriser ses origines et URL de retour dans le client Keycloak.

Cette configuration est destinée au développement local : Keycloak utilise HTTP et son mode développement. Eureka, Config Service, Kafka et H2 ne sont pas protégés par ces JWT ; ils doivent rester sur un réseau privé. Un déploiement réel nécessite HTTPS, une configuration Keycloak de production et des règles d'accès adaptées.
