package com.example.library.book;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface BookRepository extends JpaRepository<Book, UUID>, JpaSpecificationExecutor<Book> {

  /**
   * Charge l'auteur dans la même requête (jointure) : sans cela, afficher une page de 20 livres
   * coûterait 1 + 20 requêtes (problème N+1).
   */
  @Override
  @EntityGraph(attributePaths = "author")
  Page<Book> findAll(Specification<Book> specification, Pageable pageable);

  @EntityGraph(attributePaths = "author")
  Optional<Book> findWithAuthorById(UUID id);

  boolean existsByIsbn(String isbn);

  long countByAuthorId(UUID authorId);
}
