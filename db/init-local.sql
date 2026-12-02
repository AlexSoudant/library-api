-- Prépare le PostgreSQL local de développement. À exécuter UNE fois, connecté en tant que
-- "postgres" (par exemple dans DBeaver), sur la base "postgres".
-- Le mot de passe ci-dessous est un mot de passe de développement, sans valeur ailleurs.
-- Les tables sont ensuite créées par Flyway au démarrage de l'application.

CREATE ROLE library WITH LOGIN PASSWORD 'library';

CREATE DATABASE library OWNER library;
