package com.example.library.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.library.author.Author;
import com.example.library.support.RepositoryTest;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.time.LocalDate;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@RepositoryTest
class BookRepositoryTest {

  @Autowired private BookRepository bookRepository;
  @Autowired private EntityManager entityManager;
  @Autowired private EntityManagerFactory entityManagerFactory;

  private Author herbert;
  private Author tolkien;

  @BeforeEach
  void setUp() {
    herbert = persist(new Author("Frank", "Herbert", LocalDate.of(1920, 10, 8)));
    tolkien = persist(new Author("John Ronald Reuel", "Tolkien", LocalDate.of(1892, 1, 3)));
    persist(new Book("Dune", "9780441013593", 1965, herbert));
    persist(new Book("The Hobbit", "9780547928227", 1937, tolkien));
    persist(new Book("100% Tolkien_guide", "9780306406157", 2001, tolkien));
    entityManager.flush();
    entityManager.clear();
  }

  @Test
  void titleFilterIsCaseInsensitive() {
    assertThat(titlesMatching(new BookFilter("HOBBIT", null, null, null)))
        .containsExactly("The Hobbit");
  }

  @Test
  void likeWildcardsTypedByTheUserAreSearchedLiterally() {
    assertThat(titlesMatching(new BookFilter("%", null, null, null)))
        .containsExactly("100% Tolkien_guide");
    assertThat(titlesMatching(new BookFilter("h_bbit", null, null, null))).isEmpty();
  }

  @Test
  void filtersAreCombined() {
    assertThat(titlesMatching(new BookFilter(null, tolkien.getId(), 1900, 1950)))
        .containsExactly("The Hobbit");
  }

  @Test
  void noFilterReturnsEverything() {
    assertThat(titlesMatching(new BookFilter(null, null, null, null))).hasSize(3);
  }

  @Test
  void authorsAreFetchedWithTheBooksInASingleQuery() {
    Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
    statistics.clear();

    Page<Book> page =
        bookRepository.findAll(
            BookSpecifications.matching(new BookFilter(null, null, null, null)),
            PageRequest.of(0, 20, Sort.by("title")));
    page.forEach(book -> book.getAuthor().getLastName()); // aurait déclenché le N+1

    // 3 résultats sur une page de 20 : Spring Data se passe même de la requête COUNT.
    assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
  }

  @Test
  void auditingFillsTheTimestampsAndTheVersion() {
    Book saved =
        bookRepository.saveAndFlush(new Book("Children of Dune", "9780593098240", 1976, herbert));

    assertThat(saved.getId()).isNotNull();
    assertThat(saved.getVersion()).isZero();
    assertThat(saved.getCreatedAt()).isNotNull();
    assertThat(saved.getUpdatedAt()).isNotNull();
  }

  @Test
  void theDatabaseEnforcesIsbnUniqueness() {
    assertThatThrownBy(
            () -> bookRepository.saveAndFlush(new Book("Dune bis", "9780441013593", 1965, herbert)))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void countsTheBooksOfAnAuthor() {
    assertThat(bookRepository.countByAuthorId(tolkien.getId())).isEqualTo(2);
  }

  private List<String> titlesMatching(BookFilter filter) {
    return bookRepository
        .findAll(BookSpecifications.matching(filter), PageRequest.of(0, 20, Sort.by("title")))
        .map(Book::getTitle)
        .getContent();
  }

  private <T> T persist(T entity) {
    entityManager.persist(entity);
    return entity;
  }
}
