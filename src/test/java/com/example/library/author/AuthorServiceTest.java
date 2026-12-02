package com.example.library.author;

import static com.example.library.support.TestEntities.author;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.example.library.book.BookRepository;
import com.example.library.common.error.ResourceNotFoundException;
import com.example.library.common.error.VersionMismatchException;
import com.example.library.common.web.JsonMergePatcher;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthorServiceTest {

  @Mock private AuthorRepository authorRepository;
  @Mock private BookRepository bookRepository;
  @Mock private JsonMergePatcher mergePatcher;
  @InjectMocks private AuthorService authorService;

  private final Author herbert = author("Frank", "Herbert");

  @Test
  void deleteRefusesAnAuthorWhoStillHasBooks() {
    given(authorRepository.findById(herbert.getId())).willReturn(Optional.of(herbert));
    given(bookRepository.countByAuthorId(herbert.getId())).willReturn(2L);

    assertThatThrownBy(() -> authorService.delete(herbert.getId(), Optional.empty()))
        .isInstanceOf(AuthorHasBooksException.class)
        .hasMessageContaining("2 book(s)");
    verify(authorRepository, never()).delete(any(Author.class));
  }

  @Test
  void deleteRemovesAnAuthorWithoutBooks() {
    given(authorRepository.findById(herbert.getId())).willReturn(Optional.of(herbert));
    given(bookRepository.countByAuthorId(herbert.getId())).willReturn(0L);

    authorService.delete(herbert.getId(), Optional.of(0L));

    verify(authorRepository).delete(herbert);
  }

  @Test
  void deleteChecksTheVersionFirst() {
    given(authorRepository.findById(herbert.getId())).willReturn(Optional.of(herbert));

    assertThatThrownBy(() -> authorService.delete(herbert.getId(), Optional.of(7L)))
        .isInstanceOf(VersionMismatchException.class);
    verify(authorRepository, never()).delete(any(Author.class));
  }

  @Test
  void getFailsWhenTheAuthorDoesNotExist() {
    UUID id = UUID.randomUUID();
    given(authorRepository.findById(id)).willReturn(Optional.empty());

    assertThatThrownBy(() -> authorService.get(id)).isInstanceOf(ResourceNotFoundException.class);
  }
}
