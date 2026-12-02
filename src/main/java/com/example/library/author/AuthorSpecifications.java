package com.example.library.author;

import com.example.library.common.persistence.LikePatterns;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

final class AuthorSpecifications {

  private AuthorSpecifications() {}

  static Specification<Author> matching(AuthorFilter filter) {
    List<Specification<Author>> specifications = new ArrayList<>();
    if (StringUtils.hasText(filter.name())) {
      specifications.add(nameContains(filter.name().trim()));
    }
    return Specification.allOf(specifications);
  }

  private static Specification<Author> nameContains(String name) {
    String pattern = LikePatterns.containsIgnoringCase(name);
    return (root, query, cb) ->
        cb.or(
            cb.like(cb.lower(root.<String>get("firstName")), pattern, LikePatterns.ESCAPE),
            cb.like(cb.lower(root.<String>get("lastName")), pattern, LikePatterns.ESCAPE));
  }
}
