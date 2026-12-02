package com.example.library.book;

import static com.example.library.support.TestEntities.author;
import static com.example.library.support.TestEntities.book;
import static com.example.library.support.TestEntities.withVersion;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.example.library.author.Author;
import com.example.library.author.AuthorRepository;
import com.example.library.common.error.ReferencedResourceNotFoundException;
import com.example.library.common.error.ResourceNotFoundException;
import com.example.library.common.error.VersionMismatchException;
import com.example.library.common.web.JsonMergePatcher;
import com.example.library.common.web.Versioned;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

  @Mock private BookRepository bookRepository;
  @Mock private AuthorRepository authorRepository;
  @Mock private JsonMergePatcher mergePatcher;
  @InjectMocks private BookService bookService;

  private final Author herbert = author("Frank", "Herbert");

  @Test
  void createRejectsADuplicateIsbn() {
    given(bookRepository.existsByIsbn("9780441013593")).willReturn(true);

    assertThatThrownBy(() -> bookService.create(request("9780441013593", herbert.getId())))
        .isInstanceOf(IsbnAlreadyExistsException.class)
        .hasMessageContaining("9780441013593");
    verify(bookRepository, never()).saveAndFlush(any());
  }

  @Test
  void createRejectsAnUnknownAuthor() {
    UUID unknownAuthor = UUID.randomUUID();
    given(authorRepository.findById(unknownAuthor)).willReturn(Optional.empty());

    assertThatThrownBy(() -> bookService.create(request("9780441013593", unknownAuthor)))
        .isInstanceOf(ReferencedResourceNotFoundException.class);
    verify(bookRepository, never()).saveAndFlush(any());
  }

  @Test
  void createReturnsTheBookWithItsVersion() {
    given(authorRepository.findById(herbert.getId())).willReturn(Optional.of(herbert));
    given(bookRepository.saveAndFlush(any()))
        .willAnswer(call -> withVersion(book("Dune", "9780441013593", herbert), 0L));

    Versioned<BookResponse> created = bookService.create(request("9780441013593", herbert.getId()));

    assertThat(created.version()).isZero();
    assertThat(created.body().author().fullName()).isEqualTo("Frank Herbert");
  }

  @Test
  void getFailsWhenTheBookDoesNotExist() {
    UUID id = UUID.randomUUID();
    given(bookRepository.findWithAuthorById(id)).willReturn(Optional.empty());

    assertThatThrownBy(() -> bookService.get(id))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessageContaining(id.toString());
  }

  @Test
  void replaceRefusesAStaleVersionWithoutTouchingTheBook() {
    Book dune = withVersion(book("Dune", "9780441013593", herbert), 4L);
    given(bookRepository.findWithAuthorById(dune.getId())).willReturn(Optional.of(dune));

    BookRequest update = new BookRequest("Other", "9780441013593", 1965, herbert.getId());
    assertThatThrownBy(() -> bookService.replace(dune.getId(), update, Optional.of(3L)))
        .isInstanceOf(VersionMismatchException.class);
    assertThat(dune.getTitle()).isEqualTo("Dune");
  }

  @Test
  void replaceWithoutIfMatchAppliesTheChange() {
    Book dune = book("Dune", "9780441013593", herbert);
    given(bookRepository.findWithAuthorById(dune.getId())).willReturn(Optional.of(dune));

    BookRequest update =
        new BookRequest("Dune (new edition)", "9780441013593", 1990, herbert.getId());
    bookService.replace(dune.getId(), update, Optional.empty());

    assertThat(dune.getTitle()).isEqualTo("Dune (new edition)");
    assertThat(dune.getPublicationYear()).isEqualTo(1990);
    verify(bookRepository, never()).existsByIsbn(any()); // ISBN inchangé : pas de vérification
  }

  @Test
  void replaceRejectsAnIsbnAlreadyUsedByAnotherBook() {
    Book dune = book("Dune", "9780441013593", herbert);
    given(bookRepository.findWithAuthorById(dune.getId())).willReturn(Optional.of(dune));
    given(bookRepository.existsByIsbn("9780306406157")).willReturn(true);

    BookRequest update = new BookRequest("Dune", "9780306406157", 1965, herbert.getId());
    assertThatThrownBy(() -> bookService.replace(dune.getId(), update, Optional.empty()))
        .isInstanceOf(IsbnAlreadyExistsException.class);
  }

  private static BookRequest request(String isbn, UUID authorId) {
    return new BookRequest("Dune", isbn, 1965, authorId);
  }
}
