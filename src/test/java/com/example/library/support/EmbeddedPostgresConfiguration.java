package com.example.library.support;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import java.io.UncheckedIOException;
import javax.sql.DataSource;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Fournit aux tests un vrai PostgreSQL embarqué (binaires Zonky), sans Docker ni installation.
 *
 * <p>Le serveur est démarré une seule fois par JVM (champ statique) et partagé par tous les
 * contextes Spring de test ; il est arrêté à la fin de la JVM. Le {@link DataSource} déclaré ici
 * remplace celui configuré dans application.yml, puis Flyway y applique les migrations comme en
 * production.
 */
@TestConfiguration(proxyBeanMethods = false)
public class EmbeddedPostgresConfiguration {

  private static final EmbeddedPostgres POSTGRES = start();

  @Bean
  DataSource dataSource() {
    HikariConfig config = new HikariConfig();
    config.setDataSource(POSTGRES.getPostgresDatabase());
    config.setMaximumPoolSize(5);
    return new HikariDataSource(config);
  }

  private static EmbeddedPostgres start() {
    try {
      EmbeddedPostgres postgres = EmbeddedPostgres.builder().start();
      Runtime.getRuntime().addShutdownHook(new Thread(() -> close(postgres)));
      return postgres;
    } catch (IOException e) {
      throw new UncheckedIOException("Unable to start embedded PostgreSQL", e);
    }
  }

  private static void close(EmbeddedPostgres postgres) {
    try {
      postgres.close();
    } catch (IOException e) {
      // Arrêt de la JVM : rien de plus à faire.
    }
  }
}
