package com.example.library.support;

import com.example.library.common.config.JpaConfig;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

/**
 * Test de la couche persistance (repositories, requêtes, contraintes) sur PostgreSQL embarqué.
 *
 * <p>Chaque test s'exécute dans une transaction annulée à la fin (comportement de
 * {@code @DataJpaTest}). Les statistiques Hibernate sont activées pour compter les requêtes.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@DataJpaTest(
    properties = {
      "spring.jpa.properties.hibernate.generate_statistics=true",
      "logging.level.org.hibernate.engine.internal.StatisticalLoggingSessionEventListener=warn"
    })
// Sans cela, @DataJpaTest remplacerait notre DataSource par une base H2 en mémoire.
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({EmbeddedPostgresConfiguration.class, JpaConfig.class})
public @interface RepositoryTest {}
