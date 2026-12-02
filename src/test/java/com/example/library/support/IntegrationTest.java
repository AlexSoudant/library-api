package com.example.library.support;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

/**
 * Test de bout en bout : application complète (filtres, contrôleurs, services, JPA, Flyway) sur
 * PostgreSQL embarqué, appelée via MockMvc.
 *
 * <p>Pas de rollback automatique : les tests vident les tables avant chaque cas, pour que les
 * flush, versions et contraintes se comportent exactement comme en production.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@SpringBootTest
@AutoConfigureMockMvc
@Import(EmbeddedPostgresConfiguration.class)
public @interface IntegrationTest {}
