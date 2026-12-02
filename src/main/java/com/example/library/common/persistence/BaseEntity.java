package com.example.library.common.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import org.hibernate.Hibernate;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * Socle commun des entités : identifiant UUID, version pour le verrouillage optimiste et dates
 * d'audit.
 *
 * <p>{@code equals}/{@code hashCode} sont écrits à la main et reposent uniquement sur l'identifiant
 * : jamais de {@code @Data} ni de {@code @EqualsAndHashCode} Lombok sur une entité.
 */
@Getter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  /** {@code null} tant que l'entité n'est pas persistée : Spring Data s'en sert pour isNew(). */
  @Version private Long version;

  @CreatedDate
  @Column(nullable = false, updatable = false)
  private Instant createdAt;

  @LastModifiedDate
  @Column(nullable = false)
  private Instant updatedAt;

  @Override
  public final boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    // instanceof (et non getClass()) pour rester vrai face à un proxy Hibernate.
    if (!(other instanceof BaseEntity that) || !sameEntityType(that)) {
      return false;
    }
    return id != null && id.equals(that.getId());
  }

  /** Constant par classe : le hash ne change pas quand l'identifiant est attribué au persist. */
  @Override
  public final int hashCode() {
    return entityType().hashCode();
  }

  private boolean sameEntityType(BaseEntity that) {
    return entityType().equals(that.entityType());
  }

  private Class<?> entityType() {
    return Hibernate.getClassLazy(this);
  }
}
