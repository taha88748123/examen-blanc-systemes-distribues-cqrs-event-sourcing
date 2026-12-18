# RAPPORT — Examen Systèmes Distribués (Examen Blanc)

**Sujet** : Système distribué basé sur les micro-services, architecture pilotée par les événements, patterns **Event Sourcing** et **CQRS** pour la gestion de **commandes de produits appartenant à des clients**.
**Filières** : GLSID & II-BDCC — ENSET Mohammedia (Pr. Mohamed YOUSSFI).

**Stack réalisée** : Spring Boot 3.4.5 / Java 17, Spring Cloud 2024.0.1 (Gateway, Eureka, Config), **Axon Framework 4.10.1 + Axon Server**, **Apache Kafka 3.9 + Kafka Streams**, **MySQL 8**, **Keycloak 26 (OAuth2 / OIDC / JWT)**, **Angular 20**, **Docker Compose**, Swagger/OpenAPI (SpringDoc).

---

## Question 1 — Architecture technique du projet

```mermaid
flowchart TB
    subgraph PRES["Couche presentation"]
        ANG["Frontend Angular 20<br/>keycloak-js (Authorization Code + PKCE)"]
        POST["Postman / curl"]
    end

    subgraph TECH["Services techniques Spring Cloud"]
        GW["API Gateway :8080<br/>Spring Cloud Gateway + OAuth2 Resource Server"]
        EU["Discovery Service (Eureka) :8761"]
        CFG["Config Service :8888<br/>(Spring Cloud Config - profil native)"]
    end

    subgraph FUNC["Microservices fonctionnels (CQRS + Event Sourcing - Axon)"]
        CS["customer-service :8081<br/>Command Side / Query Side<br/>MySQL customers_db"]
        IS["inventory-service :8082<br/>Command Side / Query Side<br/>MySQL inventory_db"]
        OS["order-service :8083<br/>Command Side / Query Side<br/>MySQL orders_db<br/>OpenFeign + KafkaTemplate"]
    end

    subgraph INFRA["Infrastructure"]
        AXON[("Axon Server :8024 / 8124<br/>Event Store, Command Bus,<br/>Event Bus, Query Bus")]
        KAFKA[("Apache Kafka :9092<br/>topics order-events / order-analytics")]
        AS["analytics-service :8084<br/>Kafka Streams : fenetre 5 s<br/>REST + SSE"]
        MYSQL[("MySQL 8 :3306")]
        KC["Keycloak :8180<br/>Realm enset-realm"]
    end

    ANG -->|"HTTP + JWT Bearer"| GW
    POST -->|"JWT Bearer"| GW
    ANG -.->|"OIDC (tokens)"| KC

    GW -->|"lb://customer-service"| CS
    GW -->|"lb://inventory-service"| IS
    GW -->|"lb://order-service"| OS
    GW -->|"/api/analytics/** (public)"| AS
    GW -.-> EU
    CS -.-> EU
    IS -.-> EU
    OS -.-> EU
    AS -.-> EU
    CS --> CFG
    IS --> CFG
    OS --> CFG
    AS --> CFG
    GW --> CFG

    CS <-->|"Commandes / Evenements / Requetes"| AXON
    IS <--> AXON
    OS <--> AXON
    CS --> MYSQL
    IS --> MYSQL
    OS --> MYSQL

    OS -->|"OpenFeign GET /api/customers/{id}"| CS
    OS -->|"OpenFeign GET /api/products/{id}"| IS
    OS -->|"publish order-events"| KAFKA
    KAFKA -->|"consume order-events"| AS
    AS -->|"publish order-analytics"| KAFKA
    AS -->|"REST + SSE (temps reel)"| GW

    GW -.->|"validation JWT (jwk-set-uri)"| KC
    CS -.-> KC
    IS -.-> KC
    OS -.-> KC
```

**Principes d'architecture**

| Couche | Rôle | Composants |
|--------|------|------------|
| Présentation | Interface utilisateur et clients REST | Angular 20 (SPA), Postman/curl, Swagger UI |
| Technique | Point d'entrée unique, découverte, configuration centralisée | `gateway-service`, `discovery-service` (Eureka), `config-service` |
| Fonctionnelle | Métier découpé par domaine (database per service), chaque service est découpé en **Command Side** (agrégat Axon + Event Store) et **Query Side** (projection JPA MySQL) | `customer-service`, `inventory-service`, `order-service` |
| Événementielle / données | Bus de commandes/requêtes/événements, broker Kafka, stockage | Axon Server, Kafka, MySQL, Keycloak |

**Flux d'une création de commande** :
1. Angular/Postman envoie `POST /api/orders` avec un **JWT Keycloak** à la Gateway.
2. La Gateway valide le JWT (Resource Server), vérifie les rôles et route vers `order-service` (`lb://order-service` via Eureka).
3. `order-service` (côté commande) valide le client (**OpenFeign** → `customer-service`) et chaque produit (**OpenFeign** → `inventory-service` : existence, état, stock, prix unitaire).
4. `OrderCommandService` envoie une `CreateOrderCommand` sur le **Command Bus Axon**.
5. L'agrégat `OrderAggregate` vérifie les règles métier, calcule le montant total et émet `OrderCreatedEvent` (persisté dans l'**Event Store Axon Server**).
6. Les **Event Handlers** projettent l'événement dans MySQL (`orders`, `order_lines`) pour le **Query Side**.
7. Un processeur Axon dédié (`kafka-publisher`) publie un message `OrderCreatedEventMessage` sur le topic Kafka **`order-events`**.
8. `analytics-service` (Kafka Streams) agrège **le nombre et le montant total des commandes sur une fenêtre de 5 secondes** et publie sur `order-analytics`.
9. Le résultat est exposé en REST + **SSE** (`/api/analytics/stream`) et affiché en temps réel dans Angular.

---

## Question 2 — Diagramme de classes global

```mermaid
classDiagram
    direction LR

    class Customer {
        +String id
        +String name
        +String address
        +String email
        +String phone
    }

    class Category {
        +String id
        +String name
        +String description
    }

    class Product {
        +String id
        +String name
        +double price
        +int stockQuantity
        +ProductState state
        +String categoryId
    }

    class ProductState {
        <<enumeration>>
        DISPONIBLE
        RUPTURE
        PRODUCTION
        ABANDON
    }

    class Order {
        +String id
        +String customerId
        +String deliveryAddress
        +LocalDate orderDate
        +LocalDate deliveryDate
        +OrderStatus status
        +double totalAmount
        +List~OrderLine~ lines
    }

    class OrderLine {
        +Long id
        +String productId
        +int quantity
        +double unitPrice
        +double discount
    }

    class OrderStatus {
        <<enumeration>>
        CREE
        ACTIVEE
        ABANDONNEE
        EN_PREPARATION
        EXPEDIEE
        LIVREE
    }

    class OrderAnalytics {
        +String key
        +long count
        +double totalAmount
        +int totalQuantity
        +long windowStart
        +long windowEnd
    }

    Customer "1" --> "0..*" Order : passe (customerId)
    Category "1" --> "0..*" Product : contient (categoryId)
    Order "1" *-- "1..*" OrderLine : contient
    OrderLine "0..*" --> "1" Product : concerne (productId)
    Product ..> ProductState
    Order ..> OrderStatus
```

> Le couplage entre microservices se fait **par identifiants** (`customerId`, `productId`, `categoryId`) et non par clés étrangères croisées : chaque service possède sa propre base MySQL (`customers_db`, `inventory_db`, `orders_db`).

| Microservice | Agrégats / Entités | Énumérations | Événements |
|--------------|--------------------|--------------|------------|
| Customer-Service | `Customer` (`id`, `name`, `address`, `email`, `phone`) | — | `CustomerCreatedEvent`, `CustomerUpdatedEvent`, `CustomerDeletedEvent` |
| Inventory-Service | `Category` (`id`, `name`, `description`), `Product` (`id`, `name`, `price`, `stockQuantity`, `state`, `categoryId`) | `ProductState` | `CategoryCreated/Updated/DeletedEvent`, `ProductCreated/Updated/DeletedEvent` |
| Order-Service | `Order` (`id`, `customerId`, `deliveryAddress`, `orderDate`, `deliveryDate`, `status`, `totalAmount`), `OrderLine` (`id`, `productId`, `quantity`, `unitPrice`, `discount`) | `OrderStatus` | `OrderCreatedEvent`, `OrderStatusUpdatedEvent` |
| Analytics-Service | `OrderAnalytics`, `OrderAnalyticsAggregate`, `OrderCreatedEventMessage` | — | messages Kafka `order-events` / `order-analytics` |

---

## Question 3 — Déploiement du serveur AXON Server et du KAFKA Broker

Les deux serveurs sont déclarés dans `docker-compose.yml` :

```yaml
axonserver:
  image: axoniq/axonserver:latest
  container_name: examen-axonserver
  environment:
    AXONIQ_AXONSERVER_STANDALONE: "TRUE"
  ports:
    - "8024:8024"   # console web / API REST
    - "8124:8124"   # port gRPC utilise par les microservices

kafka:
  image: apache/kafka:3.9.0
  container_name: examen-kafka
  hostname: kafka
  ports:
    - "9092:9092"
  environment:
    KAFKA_NODE_ID: 1
    KAFKA_PROCESS_ROLES: broker,controller
    KAFKA_LISTENERS: PLAINTEXT://:9092,CONTROLLER://:9093,INTERNAL://:29092
    KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://localhost:9092,INTERNAL://kafka:29092
    KAFKA_CONTROLLER_QUORUM_VOTERS: 1@kafka:9093
    KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
    KAFKA_AUTO_CREATE_TOPICS_ENABLE: "true"
```

- **Axon Server** : Event Store distribué + bus de commandes, d'événements et de requêtes (gRPC 8124, dashboard http://localhost:8024). Configuration côté services :
  ```yaml
  axon:
    axonserver:
      servers: ${AXON_AXONSERVER_SERVERS:localhost:8124}
    serializer:
      general: jackson
      messages: jackson
      events: jackson
  ```
- **Kafka Broker** : mode KRaft (sans Zookeeper), listeners `PLAINTEXT` (hôte : 9092) et `INTERNAL` (réseau Docker : kafka:29092). Les topics `order-events` et `order-analytics` sont créés automatiquement (`KAFKA_AUTO_CREATE_TOPICS_ENABLE=true`).
- Commandes utiles :
  ```bash
  docker compose up -d axonserver kafka
  docker compose exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list
  docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic order-events --from-beginning
  ```

---

## Question 4 — Microservice Customer-Service (port 8081)

Découpage CQRS / Event Sourcing (package `ma.enset.sd.examen.customer`) :

| Partie | Classes |
|--------|---------|
| Command Side | `CreateCustomerCommand`, `UpdateCustomerCommand`, `DeleteCustomerCommand` (`@TargetAggregateIdentifier`), `CustomerAggregate` (`@Aggregate`, `@CommandHandler`, `@EventSourcingHandler`), `CustomerCommandController` (`CommandGateway`) |
| Events | `CustomerCreatedEvent`, `CustomerUpdatedEvent`, `CustomerDeletedEvent` |
| Query Side | `Customer` (entité JPA, table `customers`), `CustomerRepository`, `CustomerEventHandler` (`@EventHandler` → projection), `GetAllCustomersQuery`, `GetCustomerByIdQuery`, `CustomerQueryHandler` (`@QueryHandler`), `CustomerQueryController` (`QueryGateway`) |

**Règles métier (agrégat)** : nom obligatoire, email valide, téléphone obligatoire ; impossible de modifier/supprimer un client déjà supprimé.

**API REST**

| Méthode | Endpoint | Rôle | Rôles requis |
|---------|----------|------|--------------|
| POST | `/api/customers` | Créer un client (commande Axon) | ADMIN |
| PUT | `/api/customers/{id}` | Mettre à jour | ADMIN |
| DELETE | `/api/customers/{id}` | Supprimer | ADMIN |
| GET | `/api/customers` | Lister (projection MySQL) | USER, ADMIN |
| GET | `/api/customers/{id}` | Consulter | USER, ADMIN |

Erreurs normalisées en `ProblemDetail` (400 validation / règle métier, 404 introuvable). Swagger : `http://localhost:8081/swagger-ui.html`.

---

## Question 5 — Microservice Inventory-Service (port 8082)

Deux agrégats : **Category** et **Product** (`ma.enset.sd.examen.inventory`).

- **Category** : `CreateCategoryCommand`, `UpdateCategoryCommand`, `DeleteCategoryCommand` → `CategoryCreated/Updated/DeletedEvent` → projection `categories`.
- **Product** : `CreateProductCommand`, `UpdateProductCommand`, `DeleteProductCommand` → `ProductCreated/Updated/DeletedEvent` → projection `products`.
- **Règles métier** : nom obligatoire, `price >= 0`, `stockQuantity >= 0`, état ∈ {`DISPONIBLE`, `RUPTURE`, `PRODUCTION`, `ABANDON`}, catégorie obligatoire.
- **Queries** : `GetAllCategoriesQuery`, `GetCategoryByIdQuery`, `GetAllProductsQuery`, `GetProductByIdQuery`, `GetProductsByCategoryQuery`, `GetProductsByStateQuery`.

| Méthode | Endpoint | Rôle |
|---------|----------|------|
| POST / PUT / DELETE | `/api/categories`, `/api/categories/{id}` | Commandes catégories (ADMIN) |
| GET | `/api/categories`, `/api/categories/{id}` | Consultation catégories (USER, ADMIN) |
| POST / PUT / DELETE | `/api/products`, `/api/products/{id}` | Commandes produits (ADMIN) |
| GET | `/api/products`, `/api/products/{id}`, `/api/products/by-category/{id}`, `/api/products/by-state?state=` | Consultation produits (USER, ADMIN) |

---

## Question 6 — Microservice Order-Service (port 8083)

- **Agrégat `OrderAggregate`** :
  - `CreateOrderCommand` : validations (client, adresse, ≥ 1 ligne, quantité > 0, remise ∈ [0,100]), calcul du **montant total** (`Σ quantité × prix unitaire × (1 − remise/100)`) → `OrderCreatedEvent`.
  - `UpdateOrderStatusCommand` : machine à états stricte → `OrderStatusUpdatedEvent` :
    ```
    CREE ──► ACTIVEE ──► EN_PREPARATION ──► EXPEDIEE ──► LIVREE
      │          │              │
      └──────────┴──────────────┴──► ABANDONNEE
    ```
- **Validation distante (OpenFeign)** dans `OrderCommandService` :
  - `CustomerClient` (`@FeignClient(name = "customer-service")`) → `GET /api/customers/{id}`
  - `ProductClient` (`@FeignClient(name = "inventory-service")`) → `GET /api/products/{id}`
  - Contrôles : client existant, produit existant, état ≠ `RUPTURE`/`ABANDON`, stock suffisant, récupération du **prix unitaire**.
  - `FeignConfig` propage le header `Authorization` (JWT) de la requête entrante vers les appels sortants.
- **Projection** : `OrderEventHandler` crée `Order` + `OrderLine` dans `orders_db` ; `OrderStatusUpdatedEvent` met à jour le statut.
- **Publication Kafka** : `OrderEventKafkaPublisher` (`@ProcessingGroup("kafka-publisher")`) publie `OrderCreatedEventMessage {orderId, customerId, totalAmount, totalQuantity, orderDate, timestamp}` sur le topic `order-events` via `KafkaTemplate`.
- **Queries** : `GetAllOrdersQuery`, `GetOrderByIdQuery`, `GetOrdersByCustomerQuery` ; les contrôleurs de lecture enrichissent les noms client/produit via Feign (tolérant aux pannes).

| Méthode | Endpoint | Rôle |
|---------|----------|------|
| POST | `/api/orders` | Créer une commande (ADMIN) |
| PUT | `/api/orders/{id}/status` | Changer le statut (ADMIN) |
| GET | `/api/orders`, `/api/orders/{id}`, `/api/orders/by-customer/{customerId}` | Consulter (USER, ADMIN) |

---

## Question 7 — Services techniques : Gateway, Eureka, Config Service

| Service | Port | Rôle | Configuration clé |
|---------|------|------|-------------------|
| `discovery-service` | 8761 | Annuaire **Eureka** (`@EnableEurekaServer`) | `eureka.client.register-with-eureka=false`, dashboard http://localhost:8761 |
| `config-service` | 8888 | **Spring Cloud Config Server** (`@EnableConfigServer`, profil `native`) | `search-locations: classpath:/config`, `../config-repo` ; le dossier `config-repo/` contient `application.yml`, `customer-service.yml`, `inventory-service.yml`, `order-service.yml`, `analytics-service.yml`, `gateway-service.yml` |
| `gateway-service` | 8080 | **Spring Cloud Gateway** + OAuth2 Resource Server + CORS | routes `lb://` + `discovery.locator.enabled=true` |

Routes de la Gateway (`gateway-service/src/main/resources/application.yml`) :

```yaml
spring:
  cloud:
    gateway:
      discovery:
        locator:
          enabled: true
          lower-case-service-id: true
      routes:
        - id: customer-service
          uri: lb://customer-service
          predicates: [ Path=/api/customers/** ]
        - id: inventory-service
          uri: lb://inventory-service
          predicates: [ Path=/api/categories/**,/api/products/** ]
        - id: order-service
          uri: lb://order-service
          predicates: [ Path=/api/orders/** ]
        - id: analytics-service
          uri: lb://analytics-service
          predicates: [ Path=/api/analytics/** ]
```

- Chaque microservice déclare `spring.config.import: optional:configserver:${CONFIG_SERVER_URL:http://localhost:8888}` et s'enregistre auprès d'Eureka (`EUREKA_URL`).
- Swagger disponible sur chaque service (`/swagger-ui.html`) ; la Gateway expose aussi sa propre documentation (`/swagger-ui.html`).

---

## Question 8 — Real Time Data Analytics avec Kafka Streams (fenêtre de 5 secondes)

Microservice `analytics-service` (port 8084) — `ma.enset.sd.examen.analytics` :

- **Topologie** (`streams/OrderAnalyticsTopology.java`) :

```java
KStream<String, OrderCreatedEventMessage> orders = builder.stream(
        "order-events", Consumed.with(Serdes.String(), eventSerde));

orders.selectKey((key, event) -> "GLOBAL")
      .groupByKey(Grouped.with(Serdes.String(), eventSerde))
      .windowedBy(TimeWindows.ofSizeWithNoGrace(Duration.ofSeconds(5)))
      .aggregate(
          OrderAnalyticsAggregate::empty,
          (key, event, aggregate) -> new OrderAnalyticsAggregate(
              aggregate.getCount() + 1,
              aggregate.getTotalAmount() + event.getTotalAmount(),
              aggregate.getTotalQuantity() + event.getTotalQuantity()),
          Materialized.<String, OrderAnalyticsAggregate, WindowStore<Bytes, byte[]>>as("order-analytics-store")
              .withKeySerde(Serdes.String())
              .withValueSerde(aggregateSerde))
      .toStream()
      .map((windowedKey, aggregate) -> KeyValue.pair(windowedKey.key(), OrderAnalytics.builder() ... .build()))
      .to("order-analytics", Produced.with(Serdes.String(), analyticsSerde));
```

- **Fenêtre temporelle fixe (tumbling) de 5 secondes** sans période de grâce (`TimeWindows.ofSizeWithNoGrace`), agrégation de **3 indicateurs** : `count` (nombre de commandes), `totalAmount` (montant total), `totalQuantity` (quantité totale).
- **Consommation des résultats** : `OrderAnalyticsConsumer` (`@KafkaListener` sur `order-analytics`) → `AnalyticsStore` (stockage en mémoire + diffusion **SSE**).
- **API** :

| Méthode | Endpoint | Description |
|---------|----------|-------------|
| GET | `/api/analytics/latest?limit=20` | Dernières fenêtres de 5 s (plus récentes d'abord) |
| GET | `/api/analytics/history` | Historique chronologique |
| GET | `/api/analytics/summary` | Synthèse globale (total commandes, montant, quantité, nombre de fenêtres) |
| GET | `/api/analytics/stream` | Flux **SSE** (`text/event-stream`) : events `analytics` et `summary` |

- **Test unitaire** : `OrderAnalyticsTopologyTest` utilise `TopologyTestDriver` (aucun broker requis) et vérifie : 2 commandes dans une fenêtre → `count=2`, `totalAmount=350.5`, `totalQuantity=5` ; 1 commande dans la fenêtre suivante → `count=1`, `totalAmount=50`.
- **Frontend** : la page « Analytics » consomme `EventSource('/api/analytics/stream')` (avec polling de secours toutes les 5 s) et affiche cartes de synthèse, histogramme par fenêtre et historique.

---

## Question 9 — Application Frontend Angular 20

Dossier `frontend/` (Angular 20 standalone, `keycloak-js`, CSS maison, build vérifié `npm run build`).

| Élément | Fichier | Rôle |
|---------|---------|------|
| Configuration | `src/app/config.ts` | URL Gateway (`http://localhost:8080`), Keycloak (`http://localhost:8180`), realm `enset-realm`, client `enset-frontend` |
| Authentification | `services/keycloak.service.ts` | `keycloak.init({ onLoad: 'check-sso', pkceMethod: 'S256' })`, login/logout, refresh du token, rôles |
| Intercepteur HTTP | `services/auth.interceptor.ts` | Ajoute `Authorization: Bearer <token>` à chaque requête |
| Garde de routes | `services/auth.guard.ts` | Redirige vers Keycloak si non authentifié |
| Client API | `services/api.service.ts` | Tous les appels REST via la Gateway |
| Pages | `pages/dashboard`, `pages/customers`, `pages/categories`, `pages/products`, `pages/orders`, `pages/analytics` | Tableau de bord, CRUD clients/catégories/produits, création de commandes avec lignes dynamiques + transitions de statut, dashboard analytics temps réel |
| Docker | `Dockerfile`, `nginx.conf` | Build Node 24 puis service nginx (fallback SPA), port hôte 4200 |

Les boutons d'écriture (créer/modifier/supprimer, changer un statut) sont actifs uniquement pour le rôle **ADMIN** (le rôle **USER** est en lecture seule côté UI et côté serveur).

---

## Question 10 — Sécurisation OAuth2 / OIDC avec Keycloak

**Realm** `enset-realm` (`keycloak/realm-export.json`, importé automatiquement au démarrage par `start-dev --import-realm`) :

| Élément | Valeur |
|---------|--------|
| Rôles realm | `ADMIN`, `USER`, `CLIENT` |
| Utilisateurs | `admin / admin` (rôles `ADMIN`, `USER`) — `user / user` (rôle `USER`) |
| Client confidentiel | `enset-client`, secret `enset-secret`, *Direct Access Grants* + *Service Accounts* (tests Postman/curl) |
| Client public | `enset-frontend` (Angular), *Standard Flow* + **PKCE S256**, redirect `http://localhost:4200/*` |

**Chaîne de sécurité**

1. Angular obtient un **access token JWT** auprès de Keycloak (Authorization Code + PKCE, client public `enset-frontend`).
2. Chaque requête vers la Gateway porte `Authorization: Bearer <access_token>`.
3. **Gateway** = OAuth2 Resource Server (`spring-boot-starter-oauth2-resource-server`, `jwk-set-uri` Keycloak) : tout est authentifié sauf `/actuator/**`, Swagger et `/api/analytics/**` (dashboard public). Le header `Authorization` est relayé aux services.
4. **customer-service, inventory-service, order-service** = OAuth2 Resource Servers stateless :
   - `JwtAuthConverter` : `realm_access.roles` → autorités `ROLE_ADMIN`, `ROLE_USER`… + scopes.
   - Règles : `GET /api/**` → `hasAnyRole('USER','ADMIN')` ; `POST/PUT/DELETE /api/**` → `hasRole('ADMIN')` ; Swagger/health publics.
   - `FeignConfig` propage le JWT dans les appels service-à-service (order → customer/inventory).
5. **analytics-service** expose ses endpoints publiquement (SSE compatible `EventSource`).

**Obtenir un token (test rapide)**

```bash
curl -X POST "http://localhost:8180/realms/enset-realm/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=enset-client&client_secret=enset-secret&username=admin&password=admin"
```

---

## Question 11 — Déploiement Docker Compose

`docker-compose.yml` à la racine déclare 12 services sur le réseau `examen-net` :

| Service | Image / Build | Port(s) hôte | Dépendances (healthchecks) |
|---------|---------------|--------------|----------------------------|
| `mysql` | `mysql:8.4` + `mysql-init/init.sql` | 3306 | — |
| `axonserver` | `axoniq/axonserver:latest` | 8024, 8124 | — |
| `kafka` | `apache/kafka:3.9.0` (KRaft) | 9092 | — |
| `keycloak` | `quay.io/keycloak/keycloak:26.0` + realm importé | 8180 → 8080 | — |
| `discovery-service` | build `./discovery-service` | 8761 | — |
| `config-service` | build `./config-service` | 8888 | discovery |
| `gateway-service` | build `./gateway-service` | 8080 | discovery, config, keycloak |
| `customer-service` | build `./customer-service` | 8081 | mysql, axonserver, discovery, keycloak |
| `inventory-service` | build `./inventory-service` | 8082 | mysql, axonserver, discovery, keycloak |
| `order-service` | build `./order-service` | 8083 | mysql, axonserver, kafka, discovery, keycloak |
| `analytics-service` | build `./analytics-service` | 8084 | kafka, discovery, config |
| `frontend` | build `./frontend` (nginx) | 4200 → 80 | gateway |

Volumes nommés : `mysql-data`, `axon-data`, `axon-events`, `kafka-data`.

```bash
docker compose up -d --build     # démarrage complet
docker compose ps                # état des services
docker compose logs -f order-service analytics-service
docker compose down              # arrêt (ajouter -v pour supprimer les volumes)
```

---

## Vérifications effectuées

| Module | `mvn test` | `mvn package` |
|--------|-----------|---------------|
| discovery-service | 1 test OK | OK |
| config-service | 1 test OK | OK |
| gateway-service | 1 test OK | OK |
| customer-service | 8 tests OK (6 AggregateTestFixture + 2 JwtAuthConverterTest) | OK |
| inventory-service | 10 tests OK (CategoryAggregateTest + ProductAggregateTest) | OK |
| order-service | 13 tests OK (8 OrderAggregateTest + 5 OrderCommandServiceTest) | OK |
| analytics-service | 1 test OK (OrderAnalyticsTopologyTest via TopologyTestDriver) | OK |
| frontend | `npm run build` OK (Angular 20.3, bundle 424 kB) | — |

**Total backend : 35 tests, 0 échec.** Docker n'a pas pu être exécuté sur la machine de rédaction (daemon Docker arrêté) : le `docker-compose.yml` et les `Dockerfile` sont fournis et prêts à l'emploi.
