# Library API

Exemple complet d'API REST avec Spring Boot 4 : gestion d'**auteurs** et de leurs **livres**, sur PostgreSQL.
Le projet sert de référence pour les bonnes pratiques REST, la gestion globale des erreurs et la stratégie de tests.

- Vocabulaire du domaine : [GLOSSARY.md](GLOSSARY.md)
- Décisions d'architecture : [docs/adr](docs/adr)

## Pile technique

| Sujet | Choix |
|---|---|
| Langage / framework | Java 21, Spring Boot 4.1 (Spring MVC, Jackson 3) |
| Persistance | PostgreSQL 15, Spring Data JPA (Hibernate 7), Flyway, `ddl-auto=validate` |
| Erreurs | RFC 9457 Problem Details (`application/problem+json`) |
| Documentation | springdoc-openapi, Swagger UI |
| Tests | JUnit 5, Mockito, MockMvc, PostgreSQL embarqué (Zonky) |
| Qualité | Spotless (Google Java Format), JaCoCo, GitHub Actions |

## Démarrer

### Prérequis

- **JDK 21**, par exemple `winget install EclipseAdoptium.Temurin.21.JDK`, avec `JAVA_HOME` pointant dessus.
- **PostgreSQL** local, pour lancer l'application uniquement. Les tests n'en ont pas besoin.

Maven n'a pas besoin d'être installé : le wrapper `mvnw` télécharge la bonne version au premier lancement et vérifie son empreinte.

### Base de données locale

Une seule fois, exécuter [db/init-local.sql](db/init-local.sql) dans DBeaver, connecté en `postgres`. Le script crée l'utilisateur `library` et la base `library`. Les tables sont créées par Flyway au démarrage de l'application.

La connexion se configure par variables d'environnement. Les valeurs par défaut conviennent au poste de développement :

| Variable | Défaut |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/library` |
| `DB_USERNAME` | `library` |
| `DB_PASSWORD` | `library` |

### Commandes

```powershell
./mvnw spring-boot:run          # lance l'API sur http://localhost:8080
./mvnw verify                   # formatage, tests, couverture (target/site/jacoco/index.html)
./mvnw spotless:apply           # reformate le code
```

- Swagger UI : http://localhost:8080/swagger-ui.html
- Santé : http://localhost:8080/actuator/health

## Organisation du code

Packages **par fonctionnalité**, et non par couche :

```
com.example.library
├── author/    Author, AuthorController, AuthorService, AuthorRepository, DTO, mapper...
├── book/      Book, BookController, BookService, BookRepository, DTO, mapper...
└── common/
    ├── config/        audit JPA, OpenAPI
    ├── error/         ProblemType, exceptions métier, GlobalExceptionHandler
    ├── persistence/   BaseEntity (UUID, @Version, audit), LIKE échappé
    ├── validation/    @Isbn, @PastOrPresentYear
    └── web/           ETag, pagination, JSON Merge Patch, X-Request-Id
```

Dans chaque fonctionnalité : `Controller` (HTTP uniquement) → `Service` (transactions, règles métier) → `Repository`.
Les entités ne sortent jamais du service : les contrôleurs ne manipulent que des `record` (requêtes et réponses), convertis à la main par un `*Mapper`.

## Contrat de l'API

### Ressources

| Méthode | URL | Succès | Description |
|---|---|---|---|
| GET | `/api/v1/authors?name=&page=&size=&sort=` | 200 | Recherche paginée |
| POST | `/api/v1/authors` | 201 | Création (`Location` + `ETag`) |
| GET | `/api/v1/authors/{id}` | 200 / 304 | Lecture (`ETag`) |
| PUT | `/api/v1/authors/{id}` | 200 | Remplacement complet |
| PATCH | `/api/v1/authors/{id}` | 200 | Mise à jour partielle (JSON Merge Patch) |
| DELETE | `/api/v1/authors/{id}` | 204 | Suppression (409 si l'auteur a des livres) |
| GET | `/api/v1/authors/{id}/books` | 200 | Livres de l'auteur, en lecture seule |
| GET | `/api/v1/books?title=&authorId=&publishedFrom=&publishedTo=` | 200 | Recherche paginée |
| POST | `/api/v1/books` | 201 | Création |
| GET / PUT / PATCH / DELETE | `/api/v1/books/{id}` | 200 / 204 | Comme pour les auteurs |

### Conventions

- **Versionnement** dans le chemin (`/api/v1`).
- **Pagination** : `page` (à partir de 0) et `size` (20 par défaut, 100 au maximum). Réponse : `{ "content": [...], "page": { "size", "number", "totalElements", "totalPages" } }`.
- **Tri** : `sort=title,desc`, limité à une liste blanche de propriétés par ressource ; toute autre propriété donne un 400 `invalid-sort`.
- **Filtres** : facultatifs et combinés (ET). Les recherches textuelles ignorent la casse, et `%` et `_` y sont des caractères ordinaires.
- **PATCH** : uniquement en `application/merge-patch+json` (RFC 7396). Un champ absent n'est pas modifié, `null` efface la valeur. Le résultat est validé avec les mêmes règles qu'un PUT.
- **Concurrence** : chaque ressource expose sa version dans `ETag`. Si `If-Match` est envoyé sur PUT, PATCH ou DELETE et ne correspond plus, la réponse est 412. Voir [ADR 0003](docs/adr/0003-if-match-optionnel.md).
- **Corrélation** : `X-Request-Id` est repris s'il est fourni, sinon généré. Il est renvoyé dans la réponse, présent dans chaque ligne de log et dans chaque erreur.

### Exemple

```http
POST /api/v1/books
Content-Type: application/json

{ "title": "Dune", "isbn": "9780441013593", "publicationYear": 1965, "authorId": "…" }
```

```http
HTTP/1.1 201 Created
Location: http://localhost:8080/api/v1/books/5f0c…
ETag: "0"

{ "id": "5f0c…", "title": "Dune", "isbn": "9780441013593", "publicationYear": 1965,
  "author": { "id": "…", "fullName": "Frank Herbert" },
  "createdAt": "2026-12-01T10:00:00Z", "updatedAt": "2026-12-01T10:00:00Z" }
```

## Gestion des erreurs

Toutes les erreurs, y compris 404 sur une URL inconnue, 405 et 415, ont le même format RFC 9457 :

```json
{
  "type": "https://example.com/problems/validation-error",
  "title": "Validation failed",
  "status": 400,
  "detail": "Request validation failed on 2 field(s)",
  "instance": "/api/v1/books",
  "code": "validation-error",
  "requestId": "3f6c1b0e-…",
  "errors": [
    { "field": "isbn", "message": "must be a valid ISBN-13 (13 digits, no hyphens)" },
    { "field": "title", "message": "must not be blank" }
  ]
}
```

Les clients s'appuient sur `code` (ou `type`), jamais sur `detail`, qui est destiné aux humains.

| Code | Statut | Cas |
|---|---|---|
| `validation-error` | 400 | Corps invalide (détail par champ dans `errors`) |
| `malformed-request` | 400 | JSON illisible, patch qui n'est pas un objet, type de valeur incorrect |
| `invalid-parameter` | 400 | Paramètre d'URL invalide (UUID mal formé...) |
| `invalid-sort` | 400 | Tri sur une propriété non autorisée |
| `resource-not-found` | 404 | La ressource de l'URL n'existe pas |
| `isbn-already-exists` | 409 | ISBN déjà utilisé |
| `author-has-books` | 409 | Suppression d'un auteur qui a encore des livres |
| `concurrent-modification` | 409 | Deux écritures simultanées (verrouillage optimiste) |
| `data-conflict` | 409 | Contrainte de base violée (filet de sécurité) |
| `version-mismatch` | 412 | `If-Match` ne correspond plus à la version courante |
| `referenced-resource-not-found` | 422 | `authorId` du corps inexistant |
| `internal-error` | 500 | Erreur inattendue (journalisée, jamais de stacktrace exposée) |

Le point d'entrée est `GlobalExceptionHandler`. Les erreurs métier sont des sous-classes de `ApiException` associées à un `ProblemType`.

## Tests

| Niveau | Outil | Ce qui est vérifié |
|---|---|---|
| Unitaire | JUnit + Mockito | Règles métier des services, validateurs, ETag, merge patch |
| Web | `@WebMvcTest` + MockMvc | Contrat HTTP : codes, en-têtes, format des erreurs (service simulé) |
| Persistance | `@RepositoryTest` (`@DataJpaTest`) | Requêtes, filtres, absence de N+1, contraintes, audit |
| Intégration | `@IntegrationTest` (`@SpringBootTest`) | Scénarios complets à travers toutes les couches |

Les tests de persistance et d'intégration tournent sur un **vrai PostgreSQL 15 embarqué**, sans Docker ni installation ([ADR 0004](docs/adr/0004-postgresql-embarque-pour-les-tests.md)) : `./mvnw verify` est autonome.

## Hors périmètre

- Sécurité (authentification, autorisations) : pas de Spring Security dans cette version.
- HATEOAS : écarté délibérément ([ADR 0002](docs/adr/0002-pas-de-hateoas.md)).
- Emprunts et exemplaires (voir le [glossaire](GLOSSARY.md)).
