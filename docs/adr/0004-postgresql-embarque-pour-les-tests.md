# PostgreSQL embarqué (Zonky) pour les tests, plutôt que H2

Les tests qui touchent la base (`@DataJpaTest` et `@SpringBootTest`) tournent sur un vrai PostgreSQL 15. Ce sont les binaires officiels, embarqués par `io.zonky.test:embedded-postgres` et démarrés une fois par JVM. Les migrations Flyway, le type `uuid`, le `LIKE ... ESCAPE`, les contraintes d'unicité et le verrouillage se comportent donc exactement comme en production. H2 n'en émule qu'une partie, et un test vert sur H2 ne prouve rien sur PostgreSQL.

## Options écartées

- **Testcontainers** : la référence habituelle, mais il exige Docker, absent du poste de développement.
- **Base PostgreSQL locale dédiée aux tests** : rend `./mvnw verify` dépendant d'un serveur démarré et configuré à la main, en local comme en CI.

## Conséquences

On utilise la bibliothèque de base de Zonky et non son intégration Spring (`embedded-database-spring-test`), dont la compatibilité avec Spring Boot 4 n'était pas confirmée. Le branchement se fait dans `EmbeddedPostgresConfiguration`, qui déclare simplement un `DataSource`. La version des binaires est fixée par `embedded-postgres-binaries-bom` dans le `pom.xml` et doit suivre la version majeure de PostgreSQL utilisée en production.
