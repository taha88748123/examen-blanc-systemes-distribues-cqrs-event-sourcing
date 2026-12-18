# Examen Blanc — Systèmes Distribués (E-Commerce CQRS & Event Sourcing)

Système distribué à base de micro-services pour la **gestion de commandes de produits appartenant à des clients** :
architecture pilotée par les événements avec **CQRS** et **Event Sourcing** (Axon Framework + Axon Server), **Spring Cloud** (Gateway, Eureka, Config), **MySQL**, **Apache Kafka + Kafka Streams**, **Keycloak (OAuth2/OIDC)**, **Angular 20** et **Docker Compose**.

> Réponses complètes aux 11 questions de l'énoncé : voir **[RAPPORT.md](RAPPORT.md)**.

## 1. Architecture

```mermaid
flowchart LR
    ANG["Angular 20<br/>+ Keycloak JS"] --> GW["Gateway :8080"]
    GW --> CS["customer-service :8081<br/>Axon CQRS/ES · MySQL"]
    GW --> IS["inventory-service :8082<br/>Axon CQRS/ES · MySQL"]
    GW --> OS["order-service :8083<br/>Axon CQRS/ES · OpenFeign · MySQL"]
    GW --> AS["analytics-service :8084<br/>Kafka Streams · SSE"]
    OS -->|"Feign"| CS
    OS -->|"Feign"| IS
    OS -->|"order-events"| K[("Kafka :9092")]
    K --> AS
    CS --> AX[("Axon Server :8024/8124")]
    IS --> AX
    OS --> AX
    GW -.-> EU["Eureka :8761"]
    KC["Keycloak :8180"] -. JWT .-> GW
```

## 2. Modules

| Dossier | Port | Rôle | Stack |
|---------|------|------|-------|
| `discovery-service` | 8761 | Annuaire Eureka | Spring Cloud Netflix Eureka |
| `config-service` | 8888 | Spring Cloud Config Server (profil `native`, fichiers de `config-repo/`) | Spring Cloud Config |
| `gateway-service` | 8080 | Routage `lb://`, OAuth2 Resource Server, CORS | Spring Cloud Gateway (WebFlux) |
| `customer-service` | 8081 | Clients : création / maj / suppression / consultation | Axon 4.10.1 (CQRS + ES), MySQL, JPA, Keycloak Resource Server |
| `inventory-service` | 8082 | Catégories et produits (`DISPONIBLE`, `RUPTURE`, `PRODUCTION`, `ABANDON`) | Axon, MySQL, JPA, Keycloak Resource Server |
| `order-service` | 8083 | Commandes + lignes, cycle de vie (`CREE → ACTIVEE → EN_PREPARATION → EXPEDIEE → LIVREE` / `ABANDONNEE`), validation Feign, publication Kafka | Axon, MySQL, OpenFeign, Spring Kafka, Keycloak |
| `analytics-service` | 8084 | Analytics temps réel : **nombre + montant total des commandes sur fenêtre de 5 s** | Kafka Streams, REST + SSE |
| `frontend` | 4200 | SPA : dashboard, CRUD clients/catégories/produits, commandes, analytics live | Angular 20 + keycloak-js |
| `keycloak/` | 8180 | Realm `enset-realm` (rôles ADMIN/USER/CLIENT, clients `enset-client` et `enset-frontend`, users `admin/admin` et `user/user`) | Keycloak 26 |
| `mysql-init/` | 3306 | Création des bases `customers_db`, `inventory_db`, `orders_db` | MySQL 8.4 |
| `config-repo/` | — | Configuration centralisée des services | Spring Cloud Config |

## 3. Prérequis

- Docker Desktop + Docker Compose (pour le déploiement complet)
- Pour le développement local : Java 17, Maven 3.9+, Node 24 (Angular 20)
- Ports utilisés : 8080, 8081, 8082, 8083, 8084, 8761, 8888, 8180, 4200, 3306, 9092, 8024, 8124

## 4. Démarrage complet avec Docker

```bash
# Depuis le dossier Examen-Blanc-Systemes-Distribues
docker compose up -d --build
docker compose ps
```

Ordre de démarrage géré par les `healthcheck` + `depends_on` : `mysql`, `axonserver`, `kafka`, `keycloak` → `discovery-service` → `config-service` → `customer-service`, `inventory-service`, `order-service`, `analytics-service`, `gateway-service` → `frontend`.

### URLs utiles

| Service | URL |
|---------|-----|
| Frontend Angular | http://localhost:4200 |
| API Gateway | http://localhost:8080 |
| Eureka Dashboard | http://localhost:8761 |
| Config Server | http://localhost:8888/customer-service/default |
| Axon Server Dashboard | http://localhost:8024 |
| Keycloak Admin Console | http://localhost:8180 (admin / admin) |
| Swagger Customer | http://localhost:8081/swagger-ui.html |
| Swagger Inventory | http://localhost:8082/swagger-ui.html |
| Swagger Order | http://localhost:8083/swagger-ui.html |
| Swagger Analytics | http://localhost:8084/swagger-ui.html |

### Comptes de démonstration Keycloak

| Utilisateur | Mot de passe | Rôles | Droits |
|-------------|--------------|-------|--------|
| `admin` | `admin` | ADMIN, USER | Lecture + écriture |
| `user` | `user` | USER | Lecture seule |

## 5. Scénario de test complet (curl)

```bash
# 1) Obtenir un token JWT (client confidentiel enset-client)
TOKEN=$(curl -s -X POST "http://localhost:8180/realms/enset-realm/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=enset-client&client_secret=enset-secret&username=admin&password=admin" \
  | python -c "import sys,json; print(json.load(sys.stdin)['access_token'])")

# 2) Créer un client (via la Gateway)
CUSTOMER=$(curl -s -X POST http://localhost:8080/api/customers \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"name":"Ali Benali","address":"12 Rue Mohammed V, Rabat","email":"ali@enset.ma","phone":"0601020304"}')
echo "$CUSTOMER"            # -> { "id": "...", ... }

# 3) Créer une catégorie
CATEGORY=$(curl -s -X POST http://localhost:8080/api/categories \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"name":"Informatique","description":"Materiel informatique"}')

# 4) Créer un produit
curl -s -X POST http://localhost:8080/api/products \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"name":"Laptop HP ProBook","price":8500,"stockQuantity":20,"state":"DISPONIBLE","categoryId":"<CATEGORY_ID>"}'

# 5) Créer une commande (validation Feign client + produit, agrégat Axon, projection MySQL, publication Kafka)
curl -s -X POST http://localhost:8080/api/orders \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{
        "customerId": "<CUSTOMER_ID>",
        "deliveryAddress": "12 Rue Mohammed V, Rabat",
        "deliveryDate": "2026-12-25",
        "lines": [
          {"productId": "<PRODUCT_ID>", "quantity": 2, "discount": 10},
          {"productId": "<PRODUCT_ID_2>", "quantity": 1, "discount": 0}
        ]
      }'

# 6) Consulter les commandes (Query Side) et changer le statut
curl -s http://localhost:8080/api/orders -H "Authorization: Bearer $TOKEN"
curl -s -X PUT http://localhost:8080/api/orders/<ORDER_ID>/status \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d '{"status":"ACTIVEE"}'

# 7) Analytics temps reel (public, sans token)
curl -s http://localhost:8080/api/analytics/summary
curl -s http://localhost:8080/api/analytics/latest
curl -N http://localhost:8080/api/analytics/stream     # flux SSE

# 8) Verifier avec un utilisateur USER (lecture seule)
TOKEN_USER=$(curl -s -X POST "http://localhost:8180/realms/enset-realm/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=enset-client&client_secret=enset-secret&username=user&password=user" \
  | python -c "import sys,json; print(json.load(sys.stdin)['access_token'])")
curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8080/api/customers -H "Authorization: Bearer $TOKEN_USER"   # 200
curl -s -o /dev/null -w "%{http_code}\n" -X POST http://localhost:8080/api/customers -H "Authorization: Bearer $TOKEN_USER" \
  -H "Content-Type: application/json" -d '{"name":"X","address":"Y","email":"x@x.ma","phone":"06"}'                    # 403
```

Une collection Postman prête à l'emploi se trouve dans `postman/Examen-Blanc-SD.postman_collection.json` et un fichier `requests.http` à la racine.

## 6. Démarrage local (développement, sans rebuild Docker)

Chaque module est un projet Maven autonome (parent `spring-boot-starter-parent:3.4.5`, Java 17).

```bash
# Infrastructure minimale (MySQL, Axon Server, Kafka, Keycloak)
docker compose up -d mysql axonserver kafka keycloak

# Services techniques
cd discovery-service && mvn spring-boot:run
cd config-service    && mvn spring-boot:run

# Microservices fonctionnels (profil par defaut = local => H2 en memoire ; SPRING_PROFILES_ACTIVE=docker pour MySQL)
cd customer-service  && mvn spring-boot:run
cd inventory-service && mvn spring-boot:run
cd order-service     && mvn spring-boot:run
cd analytics-service && mvn spring-boot:run
cd gateway-service   && mvn spring-boot:run

# Frontend
cd frontend && npm install && npm start      # http://localhost:4200
```

> Profils : par défaut `local` (bases H2 en mémoire pour customer/inventory/order), profil `docker` pour MySQL (utilisé par docker-compose). Axon Server et Keycloak restent nécessaires au fonctionnement complet.

## 7. Tests

```bash
# A la racine : compile + tests de tous les modules backend
mvn -B test

# Frontend
cd frontend && npm run build
```

Résultat : **35 tests backend OK** (agrégats Axon via `AggregateTestFixture`, convertisseur JWT, service de commande avec Feign mocké, topologie Kafka Streams via `TopologyTestDriver`, contextes Spring des services techniques) + **build Angular OK**.

## 8. Structure du dépôt

```
Examen-Blanc-Systemes-Distribues/
├── pom.xml                    (agrégateur Maven)
├── docker-compose.yml
├── README.md / RAPPORT.md
├── requests.http
├── postman/Examen-Blanc-SD.postman_collection.json
├── docs/                      (diagrammes Mermaid + PlantUML)
├── config-repo/               (configuration centralisée)
├── mysql-init/init.sql
├── keycloak/realm-export.json
├── discovery-service/
├── config-service/
├── gateway-service/
├── customer-service/
├── inventory-service/
├── order-service/
├── analytics-service/
└── frontend/                  (Angular 20 + keycloak-js)
```

## 9. Points d'attention

- **Cohérence éventuelle** : les projections (Query Side) sont mises à jour de manière asynchrone par Axon après l'émission de l'événement ; un léger délai (quelques centaines de ms) est normal entre une commande et sa visibilité en lecture.
- **Analytics** : une commande n'apparaît dans une fenêtre qu'après la publication Kafka ; la fenêtre de 5 s est calculée sur le temps de l'événement (`TimeWindows.ofSizeWithNoGrace(Duration.ofSeconds(5))`).
- **Keycloak** : le realm est importé automatiquement (`start-dev --import-realm`). Si vous modifiez `realm-export.json`, supprimez le volume/conteneur Keycloak avant de redémarrer.
- **Docker** : `axoniq/axonserver:latest` peut être épinglé (ex. `2024.2`) pour plus de reproductibilité.
