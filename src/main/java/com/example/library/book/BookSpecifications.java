package com.example.library.book;

import com.example.library.common.persistence.LikePatterns;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

/** Chaque critère renseigné devient un prédicat ; les critères absents sont ignorés. */
final class BookSpecifications {

  private BookSpecifications() {}

  static Specification<Book> matching(BookFilter filter) {
    List<Specification<Book>> specifications = new ArrayList<>();
    if (StringUtils.hasText(filter.title())) {
      specifications.add(titleContains(filter.title().trim()));
    }
    if (filter.authorId() != null) {
      specifications.add(writtenBy(filter.authorId()));
    }
    if (filter.publishedFrom() != null) {
      specifications.add(publishedFrom(filter.publishedFrom()));
    }
    if (filter.publishedTo() != null) {
      specifications.add(publishedTo(filter.publishedTo()));
    }
    return Specification.allOf(specifications);
  }

  private static Specification<Book> titleContains(String title) {
    String pattern = LikePatterns.containsIgnoringCase(title);
    return (root, query, cb) ->
        cb.like(cb.lower(root.<String>get("title")), pattern, LikePatterns.ESCAPE);
  }

  private static Specification<Book> writtenBy(UUID authorId) {
    // author.id est lu sur la clé étrangère : pas de jointure nécessaire.
    return (root, query, cb) -> cb.equal(root.get("author").get("id"), authorId);
  }

  private static Specification<Book> publishedFrom(int year) {
    return (root, query, cb) -> cb.greaterThanOrEqualTo(root.<Integer>get("publicationYear"), year);
  }

  private static Specification<Book> publishedTo(int year) {
    return (root, query, cb) -> cb.lessThanOrEqualTo(root.<Integer>get("publicationYear"), year);
  }
}
