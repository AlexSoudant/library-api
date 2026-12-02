package com.example.library.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Active l'audit JPA (createdAt / updatedAt).
 *
 * <p>Volontairement séparé de la classe principale : une annotation posée sur
 * {@code @SpringBootApplication} serait aussi appliquée aux tests {@code @WebMvcTest}, qui n'ont
 * pas de contexte JPA.
 */
@Configuration(proxyBeanMethods = false)
@EnableJpaAuditing
public class JpaConfig {}
